package com.clouduploader.core;

import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.BlobServiceClientBuilder;
import com.azure.storage.blob.models.BlobHttpHeaders;
import com.azure.storage.blob.models.BlobProperties;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * Main entry point for cloud storage uploads using Azure Blob Storage.
 * Applications only need to include the core JAR to use this functionality.
 */
public class CloudStorageUploader {
    private final BlobServiceClient blobServiceClient;
    private final String containerName;

    private CloudStorageUploader(Builder builder) {
        this.blobServiceClient = builder.blobServiceClient != null ? builder.blobServiceClient :
                new BlobServiceClientBuilder()
                        .connectionString(builder.connectionString)
                        .buildClient();
        this.containerName = Objects.requireNonNull(builder.containerName, "Container name cannot be null");
    }

    /**
     * Upload a file from the local filesystem to Azure Blob Storage.
     *
     * @param source      Path to the source file
     * @param destination Destination path in blob storage
     * @param metadata    Optional metadata to attach to the blob
     * @return CompletableFuture with upload result
     */
    public CompletableFuture<UploadResult> upload(Path source, String destination, Map<String, String> metadata) {
        validateParameters(source, destination);
        return CompletableFuture.supplyAsync(() -> {
            try {
                String normalizedDestination = normalizeDestinationPath(destination);
                String contentType = getContentType(source);
                long fileSize = Files.size(source);

                BlobClient blobClient = getBlobClient(normalizedDestination);
                BlobHttpHeaders headers = new BlobHttpHeaders().setContentType(contentType);

                blobClient.uploadFromFile(source.toString(), true);
                blobClient.setHttpHeaders(headers);
                if (metadata != null && !metadata.isEmpty()) {
                    blobClient.setMetadata(metadata);
                }

                BlobProperties properties = blobClient.getProperties();
                return createUploadResult(normalizedDestination, fileSize, contentType, properties);
            } catch (IOException e) {
                throw new StorageException("Failed to upload file to Azure Blob Storage", e);
            }
        });
    }

    /**
     * Upload data from an InputStream to Azure Blob Storage.
     *
     * @param inputStream Source input stream
     * @param destination Destination path in blob storage
     * @param metadata    Optional metadata to attach to the blob
     * @return CompletableFuture with upload result
     */
    public CompletableFuture<UploadResult> upload(InputStream inputStream, String destination, Map<String, String> metadata) {
        if (inputStream == null) {
            throw new IllegalArgumentException("InputStream cannot be null");
        }
        if (destination == null || destination.trim().isEmpty()) {
            throw new IllegalArgumentException("Destination cannot be null or empty");
        }

        return CompletableFuture.supplyAsync(() -> {
            try {
                String normalizedDestination = normalizeDestinationPath(destination);
                byte[] bytes = inputStream.readAllBytes();
                String contentType = "application/octet-stream";

                BlobClient blobClient = getBlobClient(normalizedDestination);
                BlobHttpHeaders headers = new BlobHttpHeaders().setContentType(contentType);

                blobClient.upload(inputStream, bytes.length, true);
                blobClient.setHttpHeaders(headers);
                if (metadata != null && !metadata.isEmpty()) {
                    blobClient.setMetadata(metadata);
                }

                BlobProperties properties = blobClient.getProperties();
                return createUploadResult(normalizedDestination, bytes.length, contentType, properties);
            } catch (IOException e) {
                throw new StorageException("Failed to upload stream to Azure Blob Storage", e);
            }
        });
    }

    /**
     * Download a file from Azure Blob Storage to the local filesystem.
     *
     * @param source      Path in blob storage
     * @param destination Local destination path
     * @return CompletableFuture with download result
     */
    public CompletableFuture<DownloadResult> download(String source, Path destination) {
        if (source == null || source.trim().isEmpty()) {
            throw new IllegalArgumentException("Source path cannot be null or empty");
        }
        if (destination == null) {
            throw new IllegalArgumentException("Destination path cannot be null");
        }

        return CompletableFuture.supplyAsync(() -> {
            try {
                String normalizedSource = normalizeDestinationPath(source);
                BlobClient blobClient = getBlobClient(normalizedSource);

                if (!blobClient.exists()) {
                    throw new StorageException("File not found in cloud storage: " + source);
                }

                // Create parent directories if needed
                Path parent = destination.getParent();
                if (parent != null) {
                    Files.createDirectories(parent);
                }

                // Download the file
                blobClient.downloadToFile(destination.toString(), true);

                BlobProperties properties = blobClient.getProperties();
                return createDownloadResult(normalizedSource, destination, properties);
            } catch (IOException e) {
                throw new StorageException("Failed to download file from Azure Blob Storage", e);
            }
        });
    }

    /**
     * Download a file from Azure Blob Storage as an InputStream.
     *
     * @param source Path in blob storage
     * @return CompletableFuture with InputStream
     */
    public CompletableFuture<InputStream> downloadAsStream(String source) {
        if (source == null || source.trim().isEmpty()) {
            throw new IllegalArgumentException("Source path cannot be null or empty");
        }

        return CompletableFuture.supplyAsync(() -> {
            String normalizedSource = normalizeDestinationPath(source);
            BlobClient blobClient = getBlobClient(normalizedSource);

            if (!blobClient.exists()) {
                throw new StorageException("File not found in cloud storage: " + source);
            }

            return blobClient.openInputStream();
        });
    }

    /**
     * Check if a file exists in Azure Blob Storage.
     *
     * @param path Path in blob storage
     * @return CompletableFuture with true if exists, false otherwise
     */
public CompletableFuture<Boolean> exists(String path) {
        if (path == null || path.trim().isEmpty()) {
            return CompletableFuture.completedFuture(false);
        }

        return CompletableFuture.supplyAsync(() -> {
            String normalizedPath = normalizeDestinationPath(path);
            BlobClient blobClient = getBlobClient(normalizedPath);
            return blobClient.exists();
        });
    }

    /**
     * Delete a file from Azure Blob Storage.
     *
     * @param path Path in blob storage
     * @return CompletableFuture with true if deleted, false if didn't exist
     */
    public CompletableFuture<Boolean> delete(String path) {
        if (path == null || path.trim().isEmpty()) {
            throw new IllegalArgumentException("Path cannot be null or empty");
        }

        return CompletableFuture.supplyAsync(() -> {
            String normalizedPath = normalizeDestinationPath(path);
            BlobClient blobClient = getBlobClient(normalizedPath);
            
            if (!blobClient.exists()) {
                return false;
            }

            blobClient.delete();
            return true;
        });
    }

    /**
     * Check if the uploader is properly configured and ready to upload.
     *
     * @return true if ready, false otherwise
     */
    public boolean isReady() {
        return blobServiceClient != null && containerName != null && !containerName.trim().isEmpty();
    }

    private BlobClient getBlobClient(String blobName) {
        BlobContainerClient containerClient = blobServiceClient.getBlobContainerClient(containerName);
        if (!containerClient.exists()) {
            containerClient.create();
        }
        return containerClient.getBlobClient(blobName);
    }

    private void validateParameters(Path source, String destination) {
        if (source == null) {
            throw new IllegalArgumentException("Source path cannot be null");
        }
        if (!Files.exists(source)) {
            throw new IllegalArgumentException("Source file does not exist: " + source);
        }
        if (!Files.isRegularFile(source)) {
            throw new IllegalArgumentException("Source path is not a regular file: " + source);
        }
        if (destination == null || destination.trim().isEmpty()) {
            throw new IllegalArgumentException("Destination cannot be null or empty");
        }
    }

    private String normalizeDestinationPath(String destination) {
        String normalized = destination.trim();
        // Remove leading slash for Azure Blob Storage
        if (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }
        // Replace backslashes with forward slashes
        normalized = normalized.replace("\\", "/");
        return normalized;
    }

    private String getContentType(Path path) {
        try {
            String contentType = Files.probeContentType(path);
            if (contentType != null) {
                return contentType;
            }
        } catch (IOException ignored) {
            // Fall through to extension-based detection
        }
        
        // Fallback to extension-based detection
        String fileName = path.getFileName().toString();
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex > 0 && dotIndex < fileName.length() - 1) {
            String extension = fileName.substring(dotIndex + 1).toLowerCase();
            return MimeTypeUtil.getMimeType(extension);
        }
        
        return "application/octet-stream";
    }

    private UploadResult createUploadResult(String destination, long size, String contentType, BlobProperties properties) {
        return UploadResult.builder()
                .destination(destination)
                .size(size)
                .contentType(contentType)
                .identifier(properties.getETag())
                .build();
    }

    private DownloadResult createDownloadResult(String source, Path destination, BlobProperties properties) {
        try {
            long size = Files.exists(destination) ? Files.size(destination) : properties.getBlobSize();
            return DownloadResult.builder()
                    .source(source)
                    .destination(destination)
                    .size(size)
                    .contentType(properties.getContentType())
                    .identifier(properties.getETag())
                    .build();
        } catch (IOException e) {
            throw new StorageException("Failed to create download result", e);
        }
    }

    /**
     * Create a new builder for CloudStorageUploader.
     *
     * @return A new builder instance
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Builder for CloudStorageUploader.
     */
    public static class Builder {
        private BlobServiceClient blobServiceClient;
        private String connectionString;
        private String containerName;

        /**
         * Set the Azure Blob Service Client directly.
         *
         * @param blobServiceClient Configured BlobServiceClient
         * @return This builder
         */
        public Builder blobServiceClient(BlobServiceClient blobServiceClient) {
            this.blobServiceClient = blobServiceClient;
            return this;
        }

        /**
         * Set the Azure Storage connection string.
         *
         * @param connectionString Azure Storage connection string
         * @return This builder
         */
        public Builder connectionString(String connectionString) {
            this.connectionString = connectionString;
            return this;
        }

        /**
         * Set the Azure Blob container name.
         *
         * @param containerName Container name
         * @return This builder
         */
        public Builder container(String containerName) {
            this.containerName = containerName;
            return this;
        }

        /**
         * Build the CloudStorageUploader instance.
         *
         * @return Configured CloudStorageUploader
         * @throws IllegalArgumentException if required parameters are missing
         */
        public CloudStorageUploader build() {
            if (blobServiceClient == null && (connectionString == null || connectionString.trim().isEmpty())) {
                throw new IllegalArgumentException("Either blobServiceClient or connectionString must be provided");
            }
            if (containerName == null || containerName.trim().isEmpty()) {
                throw new IllegalArgumentException("Container name must be provided");
            }
            return new CloudStorageUploader(this);
        }
    }
}

