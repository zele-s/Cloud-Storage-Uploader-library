package com.clouduploader.box;

import com.box.sdk.BoxAPIConnection;
import com.box.sdk.BoxFile;
import com.box.sdk.BoxFolder;
import com.box.sdk.BoxItem;
import com.clouduploader.core.AbstractStorageUploader;
import com.clouduploader.core.StorageException;
import com.clouduploader.core.UploadResult;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * Box implementation of the StorageUploader interface.
 */
public class BoxStorageUploader extends AbstractStorageUploader {
    private final BoxAPIConnection api;
    private final String folderId;

    private BoxStorageUploader(Builder builder) {
        this.api = Objects.requireNonNull(builder.api, "Box API connection cannot be null");
        this.folderId = builder.folderId != null ? builder.folderId : BoxFolder.getRootFolder(api).getID();
    }

    @Override
    public CompletableFuture<UploadResult> upload(Path source, String destination, Map<String, String> metadata) {
        validateParameters(source, destination);
        return CompletableFuture.supplyAsync(() -> {
            try {
                String normalizedDestination = normalizeDestinationPath(destination);
                String contentType = getContentType(source);
                long fileSize = Files.size(source);

                BoxFile.Info uploadedFile = uploadFile(Files.newInputStream(source), normalizedDestination, contentType);
                return createUploadResult(normalizedDestination, fileSize, contentType, uploadedFile);
            } catch (IOException e) {
                throw new StorageException("Failed to upload file to Box", e);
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

                BoxFile.Info uploadedFile = uploadFile(
                    new ByteArrayInputStream(content),
                    normalizedDestination,
                    contentType
                );

                return createUploadResult(normalizedDestination, content.length, contentType, uploadedFile);
            } catch (IOException e) {
                throw new StorageException("Failed to upload stream to Box", e);
            }
        });
    }

    @Override
    public boolean isReady() {
        try {
            BoxFolder.getRootFolder(api).getInfo();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private BoxFile.Info uploadFile(InputStream content, String destination, String contentType) {
        BoxFolder folder = new BoxFolder(api, folderId);
        String fileName = getFileName(destination);

        // Check if file already exists
        for (BoxItem.Info itemInfo : folder) {
            if (itemInfo instanceof BoxFile.Info && fileName.equals(itemInfo.getName())) {
                BoxFile existingFile = new BoxFile(api, itemInfo.getID());
                return existingFile.uploadNewVersion(content);
            }
        }

        return folder.uploadFile(content, fileName);
    }

    private String getFileName(String destination) {
        int lastSlashIndex = destination.lastIndexOf('/');
        return lastSlashIndex >= 0 ? destination.substring(lastSlashIndex + 1) : destination;
    }

    private UploadResult createUploadResult(String destination, long size, String contentType, BoxFile.Info fileInfo) {
        return UploadResult.builder()
                .destination(destination)
                .size(size)
                .contentType(contentType)
                .identifier(fileInfo.getID())
                .build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private BoxAPIConnection api;
        private String folderId;

        public Builder api(BoxAPIConnection api) {
            this.api = api;
            return this;
        }

        public Builder folderId(String folderId) {
            this.folderId = folderId;
            return this;
        }

        public BoxStorageUploader build() {
            if (api == null) {
                throw new IllegalArgumentException("Box API connection must be provided");
            }
            return new BoxStorageUploader(this);
        }
    }
}