package com.clouduploader.dropbox;

import com.clouduploader.core.AbstractStorageUploader;
import com.clouduploader.core.StorageException;
import com.clouduploader.core.UploadResult;
import com.dropbox.core.DbxException;
import com.dropbox.core.v2.DbxClientV2;
import com.dropbox.core.v2.files.FileMetadata;
import com.dropbox.core.v2.files.UploadBuilder;
import com.dropbox.core.v2.files.WriteMode;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * Dropbox implementation of the StorageUploader interface.
 */
public class DropboxStorageUploader extends AbstractStorageUploader {
    private final DbxClientV2 client;
    private final String basePath;

    private DropboxStorageUploader(Builder builder) {
        this.client = Objects.requireNonNull(builder.client, "Dropbox client cannot be null");
        this.basePath = builder.basePath != null ? normalizeBasePath(builder.basePath) : "";
    }

    @Override
    public CompletableFuture<UploadResult> upload(Path source, String destination, Map<String, String> metadata) {
        validateParameters(source, destination);
        return CompletableFuture.supplyAsync(() -> {
            try {
                String normalizedDestination = normalizeDestinationPath(destination);
                String contentType = getContentType(source);
                long fileSize = Files.size(source);

                FileMetadata uploadedFile = uploadFile(Files.newInputStream(source), normalizedDestination, contentType);
                return createUploadResult(normalizedDestination, fileSize, contentType, uploadedFile);
            } catch (IOException | DbxException e) {
                throw new StorageException("Failed to upload file to Dropbox", e);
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

                FileMetadata uploadedFile = uploadFile(
                    new ByteArrayInputStream(content),
                    normalizedDestination,
                    contentType
                );

                return createUploadResult(normalizedDestination, content.length, contentType, uploadedFile);
            } catch (IOException | DbxException e) {
                throw new StorageException("Failed to upload stream to Dropbox", e);
            }
        });
    }

    @Override
    public boolean isReady() {
        try {
            client.users().getCurrentAccount();
            return true;
        } catch (DbxException e) {
            return false;
        }
    }

    private FileMetadata uploadFile(InputStream content, String destination, String contentType) throws DbxException, IOException {
        String fullPath = buildFullPath(destination);
        UploadBuilder uploadBuilder = client.files()
            .uploadBuilder(fullPath)
            .withMode(WriteMode.OVERWRITE)
            .withMute(true);

        // Note: Dropbox SDK doesn't support content type in upload API
        return uploadBuilder.uploadAndFinish(content);
    }

    private String buildFullPath(String destination) {
        if (basePath.isEmpty()) {
            return "/" + destination;
        }
        return basePath + "/" + destination;
    }

    private String normalizeBasePath(String path) {
        String normalized = path.trim();
        if (!normalized.startsWith("/")) {
            normalized = "/" + normalized;
        }
        if (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }

    private UploadResult createUploadResult(String destination, long size, String contentType, FileMetadata metadata) {
        return UploadResult.builder()
                .destination(destination)
                .size(size)
                .contentType(contentType)
                .identifier(metadata.getId())
                .build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private DbxClientV2 client;
        private String basePath;

        public Builder client(DbxClientV2 client) {
            this.client = client;
            return this;
        }

        public Builder basePath(String basePath) {
            this.basePath = basePath;
            return this;
        }

        public DropboxStorageUploader build() {
            if (client == null) {
                throw new IllegalArgumentException("Dropbox client must be provided");
            }
            return new DropboxStorageUploader(this);
        }
    }
}