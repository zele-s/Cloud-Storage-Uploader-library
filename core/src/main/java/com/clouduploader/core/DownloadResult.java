package com.clouduploader.core;

import java.nio.file.Path;

/**
 * Represents the result of a download operation.
 */
public class DownloadResult {
    private final String source;
    private final Path destination;
    private final long size;
    private final String contentType;
    private final String identifier;

    private DownloadResult(Builder builder) {
        this.source = builder.source;
        this.destination = builder.destination;
        this.size = builder.size;
        this.contentType = builder.contentType;
        this.identifier = builder.identifier;
    }

    /**
     * Get the source path in cloud storage.
     *
     * @return The source path
     */
    public String getSource() {
        return source;
    }

    /**
     * Get the local destination path where the file was downloaded.
     *
     * @return The destination path
     */
    public Path getDestination() {
        return destination;
    }

    /**
     * Get the size of the downloaded file in bytes.
     *
     * @return The file size
     */
    public long getSize() {
        return size;
    }

    /**
     * Get the content type of the downloaded file.
     *
     * @return The content type
     */
    public String getContentType() {
        return contentType;
    }

    /**
     * Get the unique identifier (e.g., ETag) of the downloaded file.
     *
     * @return The identifier
     */
    public String getIdentifier() {
        return identifier;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String source;
        private Path destination;
        private long size;
        private String contentType;
        private String identifier;

        public Builder source(String source) {
            this.source = source;
            return this;
        }

        public Builder destination(Path destination) {
            this.destination = destination;
            return this;
        }

        public Builder size(long size) {
            this.size = size;
            return this;
        }

        public Builder contentType(String contentType) {
            this.contentType = contentType;
            return this;
        }

        public Builder identifier(String identifier) {
            this.identifier = identifier;
            return this;
        }

        public DownloadResult build() {
            return new DownloadResult(this);
        }
    }
}

