package com.clouduploader.core;

/**
 * Represents the result of an upload operation.
 */
public class UploadResult {
    private final String destination;
    private final String identifier;
    private final long size;
    private final String contentType;
    private final String storageSignature;

    private UploadResult(Builder builder) {
        this.destination = builder.destination;
        this.identifier = builder.identifier;
        this.size = builder.size;
        this.contentType = builder.contentType;
        this.storageSignature = builder.storageSignature;
    }

    public String getDestination() {
        return destination;
    }

    public String getIdentifier() {
        return identifier;
    }

    public long getSize() {
        return size;
    }

    public String getContentType() {
        return contentType;
    }

    public String getStorageSignature() {
        return storageSignature;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String destination;
        private String identifier;
        private long size;
        private String contentType;
        private String storageSignature;

        public Builder destination(String destination) {
            this.destination = destination;
            return this;
        }

        public Builder identifier(String identifier) {
            this.identifier = identifier;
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

        public Builder storageSignature(String storageSignature) {
            this.storageSignature = storageSignature;
            return this;
        }

        public UploadResult build() {
            return new UploadResult(this);
        }
    }
}