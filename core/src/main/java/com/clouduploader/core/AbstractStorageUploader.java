package com.clouduploader.core;

import org.apache.commons.io.FilenameUtils;
import java.nio.file.Path;
import java.util.Map;

/**
 * Abstract base class for storage uploaders providing common functionality.
 */
public abstract class AbstractStorageUploader implements StorageUploader {
    
    protected String normalizeDestinationPath(String destination) {
        return destination.replace("\\", "/").replaceAll("^/+", "").replaceAll("/+$", "");
    }

    protected String getContentType(Path source) {
        String extension = FilenameUtils.getExtension(source.toString()).toLowerCase();
        return MimeTypeUtil.getMimeType(extension);
    }

    protected void validateParameters(Path source, String destination) {
        if (source == null) {
            throw new IllegalArgumentException("Source path cannot be null");
        }
        if (destination == null || destination.trim().isEmpty()) {
            throw new IllegalArgumentException("Destination path cannot be null or empty");
        }
    }

    protected Map<String, String> sanitizeMetadata(Map<String, String> metadata) {
        return metadata != null ? Map.copyOf(metadata) : Map.of();
    }
}