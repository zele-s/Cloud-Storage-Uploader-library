package com.clouduploader.core;

import java.util.HashMap;
import java.util.Map;

/**
 * Configuration class for storage providers.
 * This class holds all configuration needed for a storage provider.
 */
public class StorageConfig {
    private final String type;
    private final Map<String, String> properties;

    private StorageConfig(String type) {
        this.type = type;
        this.properties = new HashMap<>();
    }

    /**
     * Create a new configuration for a specific storage type.
     *
     * @param type The storage type (e.g., "local", "s3", "azure", etc.)
     * @return A new StorageConfig instance
     */
    public static StorageConfig forType(String type) {
        return new StorageConfig(type);
    }

    /**
     * Add a configuration property.
     *
     * @param key The property key
     * @param value The property value
     * @return This StorageConfig instance for chaining
     */
    public StorageConfig withProperty(String key, String value) {
        properties.put(key, value);
        return this;
    }

    /**
     * Add multiple configuration properties.
     *
     * @param properties Map of properties to add
     * @return This StorageConfig instance for chaining
     */
    public StorageConfig withProperties(Map<String, String> properties) {
        this.properties.putAll(properties);
        return this;
    }

    /**
     * Get the storage type.
     *
     * @return The storage type
     */
    public String getType() {
        return type;
    }

    /**
     * Get a configuration property.
     *
     * @param key The property key
     * @return The property value or null if not found
     */
    public String getProperty(String key) {
        return properties.get(key);
    }

    /**
     * Get a configuration property with a default value.
     *
     * @param key The property key
     * @param defaultValue The default value if the property is not found
     * @return The property value or the default value if not found
     */
    public String getProperty(String key, String defaultValue) {
        return properties.getOrDefault(key, defaultValue);
    }

    /**
     * Get all properties.
     *
     * @return Unmodifiable map of all properties
     */
    public Map<String, String> getProperties() {
        return Map.copyOf(properties);
    }
}