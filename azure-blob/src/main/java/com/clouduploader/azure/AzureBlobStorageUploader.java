package com.clouduploader.azure;

import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.BlobServiceClientBuilder;
import com.azure.storage.blob.models.BlobHttpHeaders;
import com.azure.storage.blob.models.BlobProperties;
import com.clouduploader.core.AbstractStorageUploader;
import com.clouduploader.core.DownloadResult;
import com.clouduploader.core.StorageException;
import com.clouduploader.core.UploadResult;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * Azure Blob Storage implementation of the StorageUploader interface.
 */
public class AzureBlobStorageUploader extends AbstractStorageUploader {
    private final BlobServiceClient blobServiceClient;
    private final String containerName;

    private AzureBlobStorageUploader(Builder builder) {
        this.blobServiceClient = builder.blobServiceClient != null ? builder.blobServiceClient :
                new BlobServiceClientBuilder()
                        .connectionString(builder.connectionString)
                        .buildClient();
        this.containerName = Objects.requireNonNull(builder.containerName, "Container name cannot be null");
    }

    @Override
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
                    blobClient.setMetadata(sanitizeAzureMetadata(metadata));
                }

                BlobProperties properties = blobClient.getProperties();
                return createUploadResult(normalizedDestination, fileSize, contentType, properties);
            } catch (IOException e) {
                throw new StorageException("Failed to upload file to Azure Blob Storage", e);
            }
        });
    }

    @Override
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

                blobClient.upload(inputStream, true);
                blobClient.setHttpHeaders(headers);
                if (metadata != null && !metadata.isEmpty()) {
                    blobClient.setMetadata(sanitizeAzureMetadata(metadata));
                }

                BlobProperties properties = blobClient.getProperties();
                return createUploadResult(normalizedDestination, bytes.length, contentType, properties);
            } catch (IOException e) {
                throw new StorageException("Failed to upload stream to Azure Blob Storage", e);
            }
        });
    }

    @Override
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

    @Override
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

    @Override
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

    @Override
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

    @Override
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

    private UploadResult createUploadResult(String destination, long size, String contentType, BlobProperties properties) {
        String storageSignature = String.format("\"storage type\" : \"Azure\", \"Container\" : \"%s\"", containerName);
        return UploadResult.builder()
                .destination(destination)
                .size(size)
                .contentType(contentType)
                .identifier(properties.getETag())
                .storageSignature(storageSignature)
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
     * Sanitizes metadata keys to comply with Azure Blob Storage requirements.
     * Azure metadata keys must:
     * - Begin with a letter or underscore
     * - Contain only letters, digits, and underscores
     * - Be valid C# identifiers
     *
     * This method replaces hyphens with underscores and removes invalid characters.
     */
    private Map<String, String> sanitizeAzureMetadata(Map<String, String> metadata) {
        if (metadata == null || metadata.isEmpty()) {
            return metadata;
        }

        return metadata.entrySet().stream()
                .collect(Collectors.toMap(
                        entry -> sanitizeMetadataKey(entry.getKey()),
                        Map.Entry::getValue,
                        (v1, v2) -> v2, // In case of key collision, keep the second value
                        HashMap::new
                ));
    }

    /**
     * Sanitizes a single metadata key by:
     * 1. Replacing hyphens with underscores
     * 2. Removing any characters that aren't letters, digits, or underscores
     * 3. Ensuring it starts with a letter or underscore
     */
    private String sanitizeMetadataKey(String key) {
        if (key == null || key.isEmpty()) {
            return "metadata";
        }

        // Replace hyphens with underscores
        String sanitized = key.replace('-', '_');

        // Remove any characters that aren't letters, digits, or underscores
        sanitized = sanitized.replaceAll("[^a-zA-Z0-9_]", "");

        // Ensure it starts with a letter or underscore
        if (!sanitized.isEmpty() && Character.isDigit(sanitized.charAt(0))) {
            sanitized = "_" + sanitized;
        }

        // If empty after sanitization, use a default
        return sanitized.isEmpty() ? "metadata" : sanitized;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private BlobServiceClient blobServiceClient;
        private String connectionString;
        private String containerName;

        public Builder blobServiceClient(BlobServiceClient blobServiceClient) {
            this.blobServiceClient = blobServiceClient;
            return this;
        }

        public Builder connectionString(String connectionString) {
            this.connectionString = connectionString;
            return this;
        }

        public Builder container(String containerName) {
            this.containerName = containerName;
            return this;
        }

        public AzureBlobStorageUploader build() {
            if (blobServiceClient == null && (connectionString == null || connectionString.trim().isEmpty())) {
                throw new IllegalArgumentException("Either blobServiceClient or connectionString must be provided");
            }
            if (containerName == null || containerName.trim().isEmpty()) {
                throw new IllegalArgumentException("Container name must be provided");
            }
            return new AzureBlobStorageUploader(this);
        }
    }
}