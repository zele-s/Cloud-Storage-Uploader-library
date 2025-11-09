package com.clouduploader.core;

/**
 * Interface for storage provider implementations.
 * Each storage type (local, s3, azure, etc.) must implement this interface.
 */
public interface StorageProvider {
    /**
     * Check if this provider supports the given storage type.
     *
     * @param type The storage type to check
     * @return true if this provider supports the given type
     */
    boolean supports(String type);

    /**
     * Create a storage uploader instance with the given configuration.
     *
     * @param config The storage configuration
     * @return A configured StorageUploader instance
     * @throws IllegalArgumentException if the configuration is invalid
     */
    StorageUploader createUploader(StorageConfig config);
}