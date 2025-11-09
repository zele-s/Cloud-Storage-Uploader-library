package com.clouduploader.googledrive;

import com.clouduploader.core.AbstractStorageUploader;
import com.clouduploader.core.StorageException;
import com.clouduploader.core.UploadResult;
import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.http.AbstractInputStreamContent;
import com.google.api.client.http.FileContent;
import com.google.api.client.http.InputStreamContent;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.model.File;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * Google Drive implementation of the StorageUploader interface.
 */
public class GoogleDriveUploader extends AbstractStorageUploader {
    private final Drive driveService;
    private final String parentFolderId;

    private GoogleDriveUploader(Builder builder) {
        this.driveService = Objects.requireNonNull(builder.driveService, "Drive service cannot be null");
        this.parentFolderId = builder.parentFolderId; // Can be null for root folder
    }

    @Override
    public CompletableFuture<UploadResult> upload(Path source, String destination, Map<String, String> metadata) {
        validateParameters(source, destination);
        return CompletableFuture.supplyAsync(() -> {
            try {
                String normalizedDestination = normalizeDestinationPath(destination);
                String contentType = getContentType(source);
                long fileSize = Files.size(source);

                File fileMetadata = createFileMetadata(normalizedDestination, metadata);
                FileContent mediaContent = new FileContent(contentType, source.toFile());

                File file = driveService.files().create(fileMetadata, mediaContent)
                        .setFields("id, name, size, mimeType")
                        .execute();

                return createUploadResult(normalizedDestination, fileSize, contentType, file);
            } catch (IOException e) {
                throw new StorageException("Failed to upload file to Google Drive", e);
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
                String contentType = "application/octet-stream";
                byte[] content = inputStream.readAllBytes();

                File fileMetadata = createFileMetadata(normalizedDestination, metadata);
                AbstractInputStreamContent mediaContent = new InputStreamContent(
                        contentType, 
                        new ByteArrayInputStream(content)
                );

                File file = driveService.files().create(fileMetadata, mediaContent)
                        .setFields("id, name, size, mimeType")
                        .execute();

                return createUploadResult(normalizedDestination, content.length, contentType, file);
            } catch (IOException e) {
                throw new StorageException("Failed to upload stream to Google Drive", e);
            }
        });
    }

    @Override
    public boolean isReady() {
        try {
            driveService.about().get().setFields("user").execute();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private File createFileMetadata(String destination, Map<String, String> metadata) {
        File fileMetadata = new File();
        fileMetadata.setName(getFileName(destination));
        
        if (parentFolderId != null && !parentFolderId.trim().isEmpty()) {
            fileMetadata.setParents(Collections.singletonList(parentFolderId));
        }

        // Add custom properties if metadata is provided
        if (metadata != null && !metadata.isEmpty()) {
            fileMetadata.setProperties(metadata);
        }

        return fileMetadata;
    }

    private String getFileName(String destination) {
        int lastSlashIndex = destination.lastIndexOf('/');
        return lastSlashIndex >= 0 ? destination.substring(lastSlashIndex + 1) : destination;
    }

    private UploadResult createUploadResult(String destination, long size, String contentType, File file) {
        return UploadResult.builder()
                .destination(destination)
                .size(size)
                .contentType(contentType)
                .identifier(file.getId())
                .build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Drive driveService;
        private String parentFolderId;

        public Builder driveService(Drive driveService) {
            this.driveService = driveService;
            return this;
        }

        public Builder parentFolder(String parentFolderId) {
            this.parentFolderId = parentFolderId;
            return this;
        }

        public GoogleDriveUploader build() {
            if (driveService == null) {
                throw new IllegalArgumentException("Drive service must be provided");
            }
            return new GoogleDriveUploader(this);
        }
    }
}