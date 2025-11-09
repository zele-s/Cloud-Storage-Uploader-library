package com.clouduploader.local;

import com.clouduploader.core.StorageConfig;
import com.clouduploader.core.StorageProvider;
import com.clouduploader.core.StorageUploader;

import java.nio.file.Paths;
import java.nio.file.attribute.PosixFilePermissions;

/**
 * Provider implementation for local file system storage.
 */
public class LocalStorageProvider implements StorageProvider {
    public static final String TYPE = "local";
    
    @Override
    public boolean supports(String type) {
        return TYPE.equals(type);
    }

    @Override
    public StorageUploader createUploader(StorageConfig config) {
        String basePath = config.getProperty("basePath");
        if (basePath == null) {
            throw new IllegalArgumentException("basePath is required for local storage");
        }

        LocalStorageUploader.Builder builder = LocalStorageUploader.builder()
            .basePath(basePath)
            .createDirectories(Boolean.parseBoolean(
                config.getProperty("createDirectories", "true")
            ));

        // Set permissions if provided
        String permissions = config.getProperty("permissions");
        if (permissions != null) {
            try {
                builder.permissions(PosixFilePermissions.fromString(permissions));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Invalid permissions format: " + permissions);
            }
        }

        return builder.build();
    }
}