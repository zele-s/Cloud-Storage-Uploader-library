package com.clouduploader.dropbox;

import com.clouduploader.core.StorageException;
import com.clouduploader.core.UploadResult;
import com.dropbox.core.DbxException;
import com.dropbox.core.v2.DbxClientV2;
import com.dropbox.core.v2.files.FileMetadata;
import com.dropbox.core.v2.files.UploadBuilder;
import com.dropbox.core.v2.files.WriteMode;
import com.dropbox.core.v2.users.FullAccount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DropboxStorageUploaderTest {

    @Mock
    private DbxClientV2 client;

    @Mock
    private DbxClientV2.Files files;

    @Mock
    private UploadBuilder uploadBuilder;

    @Mock
    private DbxClientV2.Users users;

    private DropboxStorageUploader uploader;
    private final String basePath = "/test/path";

    @BeforeEach
    void setUp() {
        uploader = DropboxStorageUploader.builder()
                .client(client)
                .basePath(basePath)
                .build();

        // Setup common mocks
        when(client.files()).thenReturn(files);
        when(client.users()).thenReturn(users);
    }

    @Test
    void constructorShouldThrowExceptionWhenClientIsNull() {
        assertThrows(NullPointerException.class, () ->
                DropboxStorageUploader.builder()
                        .build()
        );
    }

    @Test
    void uploadPathShouldCompleteSuccessfully() throws IOException, DbxException, ExecutionException, InterruptedException {
        // Prepare test file
        Path tempFile = Files.createTempFile("test", ".txt");
        Files.write(tempFile, "test content".getBytes());

        // Mock responses
        FileMetadata metadata = new FileMetadata("test.txt", "id:test", new Date(), new Date(), "rev:test", 100L);

        // Mock upload chain
        mockUploadChain(metadata);

        // Execute upload
        CompletableFuture<UploadResult> future = uploader.upload(tempFile, "test.txt", null);
        UploadResult result = future.get();

        // Verify result
        assertNotNull(result);
        assertEquals("test.txt", result.getDestination());
        assertEquals("id:test", result.getIdentifier());
        assertEquals(100L, result.getSize());

        // Clean up
        Files.deleteIfExists(tempFile);
    }

    @Test
    void uploadInputStreamShouldCompleteSuccessfully() throws IOException, DbxException, ExecutionException, InterruptedException {
        // Prepare test data
        String content = "test content";
        InputStream inputStream = new ByteArrayInputStream(content.getBytes());
        Map<String, String> metadata = new HashMap<>();
        metadata.put("key", "value");

        // Mock responses
        FileMetadata fileMetadata = new FileMetadata("test.txt", "id:test", new Date(), new Date(), "rev:test", 100L);

        // Mock upload chain
        mockUploadChain(fileMetadata);

        // Execute upload
        CompletableFuture<UploadResult> future = uploader.upload(inputStream, "test.txt", metadata);
        UploadResult result = future.get();

        // Verify result
        assertNotNull(result);
        assertEquals("test.txt", result.getDestination());
        assertEquals("id:test", result.getIdentifier());
    }

    @Test
    void uploadShouldHandleErrors() throws IOException, DbxException {
        // Prepare test file
        Path tempFile = Files.createTempFile("test", ".txt");
        Files.write(tempFile, "test content".getBytes());

        // Mock error
        when(files.uploadBuilder(anyString())).thenThrow(new DbxException("Upload failed"));

        // Execute and verify
        CompletableFuture<UploadResult> future = uploader.upload(tempFile, "test.txt", null);
        StorageException exception = assertThrows(StorageException.class, future::get);
        assertTrue(exception.getMessage().contains("Failed to upload"));

        // Clean up
        Files.deleteIfExists(tempFile);
    }

    @Test
    void isReadyShouldReturnTrueWhenServiceIsAvailable() throws DbxException {
        when(users.getCurrentAccount()).thenReturn(mock(FullAccount.class));
        assertTrue(uploader.isReady());
    }

    @Test
    void isReadyShouldReturnFalseWhenServiceIsUnavailable() throws DbxException {
        when(users.getCurrentAccount()).thenThrow(new DbxException("Service unavailable"));
        assertFalse(uploader.isReady());
    }

    private void mockUploadChain(FileMetadata metadata) throws DbxException, IOException {
        when(files.uploadBuilder(anyString())).thenReturn(uploadBuilder);
        when(uploadBuilder.withMode(any(WriteMode.class))).thenReturn(uploadBuilder);
        when(uploadBuilder.withMute(anyBoolean())).thenReturn(uploadBuilder);
        when(uploadBuilder.withContentType(anyString())).thenReturn(uploadBuilder);
        when(uploadBuilder.uploadAndFinish(any(InputStream.class))).thenReturn(metadata);
    }
}