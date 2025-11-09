package com.clouduploader.gcp;

import com.clouduploader.core.AbstractStorageUploader;
import com.clouduploader.core.StorageException;
import com.clouduploader.core.UploadResult;
import com.google.cloud.storage.Blob;
import com.google.cloud.storage.BlobId;
import com.google.cloud.storage.BlobInfo;
import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageOptions;

import java.io.IOException;
import java.io.InputStream;
import java.nio.channels.Channels;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * Google Cloud Storage implementation of the StorageUploader interface.
 */
public class GCPStorageUploader extends AbstractStorageUploader {
    private final Storage storage;
    private final String bucketName;

    private GCPStorageUploader(Builder builder) {
        this.storage = builder.storage != null ? builder.storage :
                StorageOptions.newBuilder()
                        .setProjectId(builder.projectId)
                        .build()
                        .getService();
        this.bucketName = Objects.requireNonNull(builder.bucketName, "Bucket name cannot be null");
    }

    @Override
    public CompletableFuture<UploadResult> upload(Path source, String destination, Map<String, String> metadata) {
        validateParameters(source, destination);
        return CompletableFuture.supplyAsync(() -> {
            try {
                String normalizedDestination = normalizeDestinationPath(destination);
                String contentType = getContentType(source);
                long fileSize = Files.size(source);

                BlobId blobId = BlobId.of(bucketName, normalizedDestination);
                BlobInfo blobInfo = createBlobInfo(blobId, contentType, sanitizeMetadata(metadata));

                Blob blob = storage.create(blobInfo, Files.readAllBytes(source));
                return createUploadResult(normalizedDestination, fileSize, contentType, blob);
            } catch (IOException e) {
                throw new StorageException("Failed to upload file to Google Cloud Storage", e);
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
                byte[] content = inputStream.readAllBytes();
                String contentType = "application/octet-stream";

                BlobId blobId = BlobId.of(bucketName, normalizedDestination);
                BlobInfo blobInfo = createBlobInfo(blobId, contentType, sanitizeMetadata(metadata));

                Blob blob = storage.create(blobInfo, content);
                return createUploadResult(normalizedDestination, content.length, contentType, blob);
            } catch (IOException e) {
                throw new StorageException("Failed to upload stream to Google Cloud Storage", e);
            }
        });
    }

    @Override
    public boolean isReady() {
        try {
            storage.get(bucketName);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private BlobInfo createBlobInfo(BlobId blobId, String contentType, Map<String, String> metadata) {
        return BlobInfo.newBuilder(blobId)
                .setContentType(contentType)
                .setMetadata(metadata)
                .build();
    }

    private UploadResult createUploadResult(String destination, long size, String contentType, Blob blob) {
        return UploadResult.builder()
                .destination(destination)
                .size(size)
                .contentType(contentType)
                .identifier(blob.getEtag())
                .build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Storage storage;
        private String projectId;
        private String bucketName;

        public Builder storage(Storage storage) {
            this.storage = storage;
            return this;
        }

        public Builder projectId(String projectId) {
            this.projectId = projectId;
            return this;
        }

        public Builder bucket(String bucketName) {
            this.bucketName = bucketName;
            return this;
        }

        public GCPStorageUploader build() {
            if (storage == null && (projectId == null || projectId.trim().isEmpty())) {
                throw new IllegalArgumentException("Either storage or projectId must be provided");
            }
            if (bucketName == null || bucketName.trim().isEmpty()) {
                throw new IllegalArgumentException("Bucket name must be provided");
            }
            return new GCPStorageUploader(this);
        }
    }
}