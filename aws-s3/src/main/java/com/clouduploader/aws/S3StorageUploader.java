package com.clouduploader.aws;

import com.clouduploader.core.AbstractStorageUploader;
import com.clouduploader.core.StorageException;
import com.clouduploader.core.UploadResult;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * AWS S3 implementation of the StorageUploader interface.
 */
public class S3StorageUploader extends AbstractStorageUploader {
    private final S3Client s3Client;
    private final String bucketName;

    private S3StorageUploader(Builder builder) {
        this.s3Client = builder.s3Client != null ? builder.s3Client :
                S3Client.builder()
                        .region(builder.region)
                        .build();
        this.bucketName = Objects.requireNonNull(builder.bucketName, "Bucket name cannot be null");
    }

    @Override
    public CompletableFuture<UploadResult> upload(Path source, String destination, Map<String, String> metadata) {
        validateParameters(source, destination);
        return CompletableFuture.supplyAsync(() -> {
            try {
                String normalizedDestination = normalizeDestinationPath(destination);
                String contentType = getContentType(source);
                long fileSize = Files.size(source);

                PutObjectRequest request = createPutObjectRequest(normalizedDestination, contentType, sanitizeMetadata(metadata));
                PutObjectResponse response = s3Client.putObject(request, RequestBody.fromFile(source));

                return createUploadResult(normalizedDestination, fileSize, contentType, response);
            } catch (IOException e) {
                throw new StorageException("Failed to upload file to S3", e);
            }
        });
    }

    @Override
    public CompletableFuture<UploadResult> upload(InputStream inputStream, String destination, Map<String, String> metadata) {
        if (inputStream == null) {
            throw new IllegalArgumentException("InputStream cannot be null");
        }
        if (destination == null || destination.trim().isEmpty()) {
            throw new IllegalArgumentException("Destination cannot be null or empty");
        }

        return CompletableFuture.supplyAsync(() -> {
            try {
                String normalizedDestination = normalizeDestinationPath(destination);
                byte[] bytes = inputStream.readAllBytes();
                String contentType = "application/octet-stream";

                PutObjectRequest request = createPutObjectRequest(normalizedDestination, contentType, sanitizeMetadata(metadata));
                PutObjectResponse response = s3Client.putObject(request, RequestBody.fromBytes(bytes));

                return createUploadResult(normalizedDestination, bytes.length, contentType, response);
            } catch (IOException e) {
                throw new StorageException("Failed to upload stream to S3", e);
            }
        });
    }

    @Override
    public boolean isReady() {
        return s3Client != null && bucketName != null && !bucketName.trim().isEmpty();
    }

    private PutObjectRequest createPutObjectRequest(String destination, String contentType, Map<String, String> metadata) {
        return PutObjectRequest.builder()
                .bucket(bucketName)
                .key(destination)
                .contentType(contentType)
                .metadata(metadata)
                .build();
    }

    private UploadResult createUploadResult(String destination, long size, String contentType, PutObjectResponse response) {
        return UploadResult.builder()
                .destination(destination)
                .size(size)
                .contentType(contentType)
                .identifier(response.eTag())
                .build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private S3Client s3Client;
        private Region region;
        private String bucketName;

        public Builder s3Client(S3Client s3Client) {
            this.s3Client = s3Client;
            return this;
        }

        public Builder region(Region region) {
            this.region = region;
            return this;
        }

        public Builder bucket(String bucketName) {
            this.bucketName = bucketName;
            return this;
        }

        public S3StorageUploader build() {
            if (s3Client == null && region == null) {
                throw new IllegalArgumentException("Either s3Client or region must be provided");
            }
            if (bucketName == null || bucketName.trim().isEmpty()) {
                throw new IllegalArgumentException("Bucket name must be provided");
            }
            return new S3StorageUploader(this);
        }
    }
}