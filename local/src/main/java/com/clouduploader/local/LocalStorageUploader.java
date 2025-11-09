package com.clouduploader.local;

import com.clouduploader.core.AbstractStorageUploader;
import com.clouduploader.core.StorageException;
import com.clouduploader.core.UploadResult;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.nio.file.attribute.FileAttribute;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Implementation of StorageUploader for local file system storage.
 */
public class LocalStorageUploader extends AbstractStorageUploader {
    private final Path basePath;
    private final Set<PosixFilePermission> permissions;
    private final boolean createDirectories;

    private LocalStorageUploader(Builder builder) {
        this.basePath = builder.basePath;
        this.permissions = builder.permissions;
        this.createDirectories = builder.createDirectories;
    }

    @Override
    public boolean isReady() {
        return basePath != null && Files.exists(basePath);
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
                Path targetPath = basePath.resolve(destination);
                
                // Create parent directories if needed
                if (createDirectories) {
                    Files.createDirectories(targetPath.getParent());
                }

                // Copy from stream to file
                Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);

                // Set permissions if specified
                if (permissions != null) {
                    try {
                        Files.setPosixFilePermissions(targetPath, permissions);
                    } catch (UnsupportedOperationException e) {
                        // Ignore if POSIX permissions are not supported
                    }
                }

                return UploadResult.builder()
                    .destination(targetPath.toString())
                    .size(Files.size(targetPath))
                    .contentType("application/octet-stream")
                    .identifier(targetPath.toString())
                    .build();

            } catch (IOException e) {
                throw new StorageException("Failed to upload stream to local storage", e);
            }
        });
    }

    @Override
    public CompletableFuture<UploadResult> upload(Path source, String destination, Map<String, String> metadata) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                Path targetPath = basePath.resolve(destination);
                
                // Create parent directories if needed
                if (createDirectories) {
                    Files.createDirectories(targetPath.getParent());
                }

                // Copy the file with replace option
                FileAttribute<?>[] attrs = new FileAttribute<?>[0];
                if (permissions != null) {
                    attrs = new FileAttribute<?>[] {
                        PosixFilePermissions.asFileAttribute(permissions)
                    };
                }

                Files.copy(source, targetPath, StandardCopyOption.REPLACE_EXISTING);

                // Set permissions if specified
                if (permissions != null) {
                    try {
                        Files.setPosixFilePermissions(targetPath, permissions);
                    } catch (UnsupportedOperationException e) {
                        // Ignore if POSIX permissions are not supported
                    }
                }

                return UploadResult.builder()
                    .destination(targetPath.toString())
                    .size(Files.size(targetPath))
                    .contentType(Files.probeContentType(source))
                    .identifier(targetPath.toString())
                    .build();

            } catch (IOException e) {
                throw new StorageException("Failed to upload file to local storage", e);
            }
        });
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private Path basePath;
        private Set<PosixFilePermission> permissions;
        private boolean createDirectories = true;

        public Builder basePath(Path basePath) {
            this.basePath = basePath;
            return this;
        }

        public Builder basePath(String basePath) {
            this.basePath = Paths.get(basePath);
            return this;
        }

        public Builder permissions(Set<PosixFilePermission> permissions) {
            this.permissions = permissions;
            return this;
        }

        public Builder permissions(String perms) {
            this.permissions = PosixFilePermissions.fromString(perms);
            return this;
        }

        public Builder createDirectories(boolean createDirectories) {
            this.createDirectories = createDirectories;
            return this;
        }

        public LocalStorageUploader build() {
            if (basePath == null) {
                throw new IllegalArgumentException("basePath is required");
            }
            return new LocalStorageUploader(this);
        }
    }
}