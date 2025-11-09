package com.clouduploader.core;

/**
 * Exception thrown for storage-related errors.
 */
public class StorageException extends RuntimeException {
    
    public StorageException(String message) {
        super(message);
    }

    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}