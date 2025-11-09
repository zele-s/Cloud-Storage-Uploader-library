package com.clouduploader.ftp;

import com.clouduploader.core.AbstractStorageUploader;
import com.clouduploader.core.StorageException;
import com.clouduploader.core.UploadResult;
import org.apache.commons.net.ftp.FTP;
import org.apache.commons.net.ftp.FTPClient;
import org.apache.commons.net.ftp.FTPReply;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * FTP implementation of the StorageUploader interface.
 */
public class FTPStorageUploader extends AbstractStorageUploader {
    private final String host;
    private final int port;
    private final String username;
    private final String password;
    private final String basePath;
    private final boolean useBinary;
    private final boolean usePassive;

    private FTPStorageUploader(Builder builder) {
        this.host = Objects.requireNonNull(builder.host, "Host cannot be null");
        this.port = builder.port;
        this.username = builder.username;
        this.password = builder.password;
        this.basePath = builder.basePath != null ? normalizeDestinationPath(builder.basePath) : "";
        this.useBinary = builder.useBinary;
        this.usePassive = builder.usePassive;
    }

    @Override
    public CompletableFuture<UploadResult> upload(Path source, String destination, Map<String, String> metadata) {
        validateParameters(source, destination);
        return CompletableFuture.supplyAsync(() -> {
            FTPClient ftpClient = null;
            try {
                ftpClient = createAndConnectClient();
                String normalizedDestination = constructDestinationPath(destination);
                String contentType = getContentType(source);
                long fileSize = Files.size(source);

                createDirectoryStructure(ftpClient, normalizedDestination);

                try (InputStream inputStream = Files.newInputStream(source)) {
                    if (!ftpClient.storeFile(normalizedDestination, inputStream)) {
                        throw new StorageException("Failed to upload file to FTP server: " + ftpClient.getReplyString());
                    }
                }

                return createUploadResult(normalizedDestination, fileSize, contentType);
            } catch (IOException e) {
                throw new StorageException("Failed to upload file to FTP server", e);
            } finally {
                if (ftpClient != null && ftpClient.isConnected()) {
                    try {
                        ftpClient.disconnect();
                    } catch (IOException e) {
                        // Ignore disconnect errors
                    }
                }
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
            FTPClient ftpClient = null;
            try {
                ftpClient = createAndConnectClient();
                String normalizedDestination = constructDestinationPath(destination);
                createDirectoryStructure(ftpClient, normalizedDestination);

                byte[] bytes = inputStream.readAllBytes();
                try (InputStream byteStream = new ByteArrayInputStream(bytes)) {
                    if (!ftpClient.storeFile(normalizedDestination, byteStream)) {
                        throw new StorageException("Failed to upload stream to FTP server: " + ftpClient.getReplyString());
                    }
                }

                return createUploadResult(normalizedDestination, bytes.length, "application/octet-stream");
            } catch (IOException e) {
                throw new StorageException("Failed to upload stream to FTP server", e);
            } finally {
                if (ftpClient != null && ftpClient.isConnected()) {
                    try {
                        ftpClient.disconnect();
                    } catch (IOException e) {
                        // Ignore disconnect errors
                    }
                }
            }
        });
    }

    @Override
    public boolean isReady() {
        FTPClient ftpClient = null;
        try {
            ftpClient = new FTPClient();
            ftpClient.connect(host, port);
            int reply = ftpClient.getReplyCode();
            return FTPReply.isPositiveCompletion(reply);
        } catch (IOException e) {
            return false;
        } finally {
            if (ftpClient != null && ftpClient.isConnected()) {
                try {
                    ftpClient.disconnect();
                } catch (IOException e) {
                    // Ignore disconnect errors
                }
            }
        }
    }

    private FTPClient createAndConnectClient() throws IOException {
        FTPClient ftpClient = new FTPClient();
        ftpClient.connect(host, port);

        int reply = ftpClient.getReplyCode();
        if (!FTPReply.isPositiveCompletion(reply)) {
            throw new StorageException("Failed to connect to FTP server: " + ftpClient.getReplyString());
        }

        if (username != null && password != null) {
            if (!ftpClient.login(username, password)) {
                throw new StorageException("Failed to login to FTP server: " + ftpClient.getReplyString());
            }
        }

        if (usePassive) {
            ftpClient.enterLocalPassiveMode();
        }

        if (useBinary) {
            ftpClient.setFileType(FTP.BINARY_FILE_TYPE);
        }

        return ftpClient;
    }

    private void createDirectoryStructure(FTPClient ftpClient, String filePath) throws IOException {
        String[] directories = filePath.split("/");
        if (directories.length <= 1) return;

        String path = "";
        for (int i = 0; i < directories.length - 1; i++) {
            path += "/" + directories[i];
            try {
                ftpClient.makeDirectory(path);
            } catch (IOException e) {
                // Ignore directory exists error
                if (!ftpClient.changeWorkingDirectory(path)) {
                    throw e;
                }
            }
        }
    }

    private String constructDestinationPath(String destination) {
        String normalizedDestination = normalizeDestinationPath(destination);
        return basePath.isEmpty() ? normalizedDestination : basePath + "/" + normalizedDestination;
    }

    private UploadResult createUploadResult(String destination, long size, String contentType) {
        return UploadResult.builder()
                .destination(destination)
                .size(size)
                .contentType(contentType)
                .identifier(destination) // FTP doesn't have a concept of ETag, using path as identifier
                .build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String host;
        private int port = 21;
        private String username;
        private String password;
        private String basePath;
        private boolean useBinary = true;
        private boolean usePassive = true;

        public Builder host(String host) {
            this.host = host;
            return this;
        }

        public Builder port(int port) {
            this.port = port;
            return this;
        }

        public Builder credentials(String username, String password) {
            this.username = username;
            this.password = password;
            return this;
        }

        public Builder basePath(String basePath) {
            this.basePath = basePath;
            return this;
        }

        public Builder useBinary(boolean useBinary) {
            this.useBinary = useBinary;
            return this;
        }

        public Builder usePassive(boolean usePassive) {
            this.usePassive = usePassive;
            return this;
        }

        public FTPStorageUploader build() {
            if (host == null || host.trim().isEmpty()) {
                throw new IllegalArgumentException("Host must be provided");
            }
            if (port <= 0 || port > 65535) {
                throw new IllegalArgumentException("Port must be between 1 and 65535");
            }
            return new FTPStorageUploader(this);
        }
    }
}