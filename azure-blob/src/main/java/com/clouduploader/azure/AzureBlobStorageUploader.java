package com.clouduploader.azure;

import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.BlobServiceClientBuilder;
import com.azure.storage.blob.models.BlobHttpHeaders;
import com.azure.storage.blob.models.BlobProperties;
import com.clouduploader.core.AbstractStorageUploader;
import com.clouduploader.core.StorageException;
import com.clouduploader.core.UploadResult;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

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
                    blobClient.setMetadata(metadata);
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
                    blobClient.setMetadata(metadata);
                }

                BlobProperties properties = blobClient.getProperties();
                return createUploadResult(normalizedDestination, bytes.length, contentType, properties);
            } catch (IOException e) {
                throw new StorageException("Failed to upload stream to Azure Blob Storage", e);
            }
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
        return UploadResult.builder()
                .destination(destination)
                .size(size)
                .contentType(contentType)
                .identifier(properties.getETag())
                .build();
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