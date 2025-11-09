package com.clouduploader.core;

import java.util.ServiceLoader;

/**
 * Factory class for creating storage uploaders.
 * Uses Java's ServiceLoader mechanism to discover and create provider instances.
 */
public class StorageFactory {
    /**
     * Create a storage uploader for the given configuration.
     *
     * @param config The storage configuration
     * @return A configured StorageUploader instance
     * @throws IllegalArgumentException if no provider is found for the given type
     */
    public static StorageUploader createUploader(StorageConfig config) {
        ServiceLoader<StorageProvider> providers = ServiceLoader.load(StorageProvider.class);
        
        for (StorageProvider provider : providers) {
            if (provider.supports(config.getType())) {
                return provider.createUploader(config);
            }
        }
        
        throw new IllegalArgumentException("No provider found for type: " + config.getType());
    }
}