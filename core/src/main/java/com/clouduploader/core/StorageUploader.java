package com.clouduploader.core;

import java.io.InputStream;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Main interface for cloud storage operations.
 * Implementations should provide specific cloud storage functionality.
 */
public interface StorageUploader {
    
    /**
     * Uploads a file to cloud storage.
     *
     * @param source the source file path to upload
     * @param destination the destination path in cloud storage
     * @param metadata optional metadata for the upload (can be null)
     * @return CompletableFuture containing the result of the upload operation
     * @throws StorageException if an error occurs during upload
     */
    CompletableFuture<UploadResult> upload(Path source, String destination, Map<String, String> metadata);

    /**
     * Uploads data from an input stream to cloud storage.
     *
     * @param inputStream the input stream containing the data to upload
     * @param destination the destination path in cloud storage
     * @param metadata optional metadata for the upload (can be null)
     * @return CompletableFuture containing the result of the upload operation
     * @throws StorageException if an error occurs during upload
     */
    CompletableFuture<UploadResult> upload(InputStream inputStream, String destination, Map<String, String> metadata);

    /**
     * Checks if the uploader is configured and ready to use.
     *
     * @return true if the uploader is properly configured and ready to use
     */
    boolean isReady();
}