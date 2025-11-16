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
     * Downloads a file from cloud storage to the local filesystem.
     *
     * @param source the source path in cloud storage
     * @param destination the local destination path to save the file
     * @return CompletableFuture containing the result of the download operation
     * @throws StorageException if an error occurs during download
     */
    CompletableFuture<DownloadResult> download(String source, Path destination);

    /**
     * Downloads a file from cloud storage as an InputStream.
     *
     * @param source the source path in cloud storage
     * @return CompletableFuture containing an InputStream with the file data
     * @throws StorageException if an error occurs during download
     */
    CompletableFuture<InputStream> downloadAsStream(String source);

    /**
     * Checks if a file exists in cloud storage.
     *
     * @param path the path in cloud storage to check
     * @return CompletableFuture containing true if the file exists, false otherwise
     */
    CompletableFuture<Boolean> exists(String path);

    /**
     * Deletes a file from cloud storage.
     *
     * @param path the path in cloud storage to delete
     * @return CompletableFuture containing true if the file was deleted, false if it didn't exist
     * @throws StorageException if an error occurs during deletion
     */
    CompletableFuture<Boolean> delete(String path);

    /**
     * Checks if the uploader is configured and ready to use.
     *
     * @return true if the uploader is properly configured and ready to use
     */
    boolean isReady();
}