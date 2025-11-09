package com.clouduploader.sharepoint;

import com.clouduploader.core.AbstractStorageUploader;
import com.clouduploader.core.StorageException;
import com.clouduploader.core.UploadResult;
import com.microsoft.graph.models.DriveItem;
import com.microsoft.graph.models.DriveItemUploadableProperties;
import com.microsoft.graph.models.UploadSession;
import com.microsoft.graph.requests.GraphServiceClient;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

import okhttp3.Request;

/**
 * SharePoint implementation of the StorageUploader interface using Microsoft Graph API.
 */
public class SharePointStorageUploader extends AbstractStorageUploader {
    private final GraphServiceClient<Request> graphClient;
    private final String siteId;
    private final String driveId;
    private final String parentFolderId;

    private SharePointStorageUploader(Builder builder) {
        this.graphClient = Objects.requireNonNull(builder.graphClient, "Graph client cannot be null");
        this.siteId = Objects.requireNonNull(builder.siteId, "Site ID cannot be null");
        this.driveId = Objects.requireNonNull(builder.driveId, "Drive ID cannot be null");
        this.parentFolderId = builder.parentFolderId; // Can be null for root folder
    }

    @Override
    public CompletableFuture<UploadResult> upload(Path source, String destination, Map<String, String> metadata) {
        validateParameters(source, destination);
        return CompletableFuture.supplyAsync(() -> {
            try {
                String normalizedDestination = normalizeDestinationPath(destination);
                String contentType = getContentType(source);
                long fileSize = Files.size(source);

                DriveItem uploadedItem = uploadFile(Files.newInputStream(source), normalizedDestination, contentType, fileSize);
                return createUploadResult(normalizedDestination, fileSize, contentType, uploadedItem);
            } catch (IOException e) {
                throw new StorageException("Failed to upload file to SharePoint", e);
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
                byte[] content = inputStream.readAllBytes();
                String contentType = "application/octet-stream";

                DriveItem uploadedItem = uploadFile(
                    new ByteArrayInputStream(content),
                    normalizedDestination,
                    contentType,
                    content.length
                );

                return createUploadResult(normalizedDestination, content.length, contentType, uploadedItem);
            } catch (IOException e) {
                throw new StorageException("Failed to upload stream to SharePoint", e);
            }
        });
    }

    @Override
    public boolean isReady() {
        try {
            graphClient.sites(siteId).drives(driveId).buildRequest().get();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private DriveItem uploadFile(InputStream content, String destination, String contentType, long size) throws IOException {
        String fileName = getFileName(destination);
        String uploadPath = buildUploadPath(fileName);

        if (size <= 4 * 1024 * 1024) { // 4MB - Use simple upload for small files
            return uploadSmallFile(content, uploadPath, contentType);
        } else {
            return uploadLargeFile(content, uploadPath, contentType, size);
        }
    }

    private DriveItem uploadSmallFile(InputStream content, String uploadPath, String contentType) throws IOException {
        return graphClient.sites(siteId)
            .drives(driveId)
            .root()
            .itemWithPath(uploadPath)
            .content()
            .buildRequest()
            .put(content);
    }

    private DriveItem uploadLargeFile(InputStream content, String uploadPath, String contentType, long size) throws IOException {
        // Create upload session
        DriveItemUploadableProperties props = new DriveItemUploadableProperties();
        props.name = getFileName(uploadPath);
        props.description = "";
        props.fileSize = size;

        UploadSession uploadSession = graphClient.sites(siteId)
            .drives(driveId)
            .root()
            .itemWithPath(uploadPath)
            .createUploadSession(props)
            .buildRequest()
            .post();

        // Upload the file in chunks
        byte[] buffer = new byte[320 * 1024]; // 320KB chunks
        long uploaded = 0;
        int read;

        while ((read = content.read(buffer)) != -1) {
            byte[] chunk = read == buffer.length ? buffer : new byte[read];
            System.arraycopy(buffer, 0, chunk, 0, read);

            graphClient.sites(siteId)
                .drives(driveId)
                .items(uploadSession.uploadUrl)
                .createUploadSession()
                .buildRequest()
                .put(chunk);

            uploaded += read;
        }

        return graphClient.sites(siteId)
            .drives(driveId)
            .root()
            .itemWithPath(uploadPath)
            .buildRequest()
            .get();
    }

    private String buildUploadPath(String fileName) {
        if (parentFolderId == null || parentFolderId.trim().isEmpty()) {
            return fileName;
        }
        return String.format("%s/%s", parentFolderId, fileName);
    }

    private String getFileName(String destination) {
        int lastSlashIndex = destination.lastIndexOf('/');
        return lastSlashIndex >= 0 ? destination.substring(lastSlashIndex + 1) : destination;
    }

    private UploadResult createUploadResult(String destination, long size, String contentType, DriveItem item) {
        return UploadResult.builder()
                .destination(destination)
                .size(size)
                .contentType(contentType)
                .identifier(item.id)
                .build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private GraphServiceClient<Request> graphClient;
        private String siteId;
        private String driveId;
        private String parentFolderId;

        public Builder graphClient(GraphServiceClient<Request> graphClient) {
            this.graphClient = graphClient;
            return this;
        }

        public Builder siteId(String siteId) {
            this.siteId = siteId;
            return this;
        }

        public Builder driveId(String driveId) {
            this.driveId = driveId;
            return this;
        }

        public Builder parentFolder(String parentFolderId) {
            this.parentFolderId = parentFolderId;
            return this;
        }

        public SharePointStorageUploader build() {
            if (graphClient == null) {
                throw new IllegalArgumentException("Graph client must be provided");
            }
            if (siteId == null) {
                throw new IllegalArgumentException("Site ID must be provided");
            }
            if (driveId == null) {
                throw new IllegalArgumentException("Drive ID must be provided");
            }
            return new SharePointStorageUploader(this);
        }
    }
}