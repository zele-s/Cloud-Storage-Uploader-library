package com.clouduploader.ftp;

import com.clouduploader.core.StorageException;
import com.clouduploader.core.UploadResult;
import org.apache.commons.net.ftp.FTPClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.invocation.InvocationOnMock;
import org.mockito.stubbing.Answer;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class FTPStorageUploaderTest {

    @Mock
    private FTPClient ftpClient;

    @TempDir
    Path tempDir;

    private static final String HOST = "ftp.example.com";
    private static final int PORT = 21;
    private static final String USERNAME = "user";
    private static final String PASSWORD = "password";
    
    private FTPStorageUploader uploader;

    @BeforeEach
    void setUp() throws IOException {
        MockitoAnnotations.openMocks(this);

        when(ftpClient.getReplyCode()).thenReturn(200);
        when(ftpClient.login(anyString(), anyString())).thenReturn(true);
        when(ftpClient.makeDirectory(anyString())).thenReturn(true);
        when(ftpClient.changeWorkingDirectory(anyString())).thenReturn(true);
        when(ftpClient.storeFile(anyString(), any(InputStream.class))).thenReturn(true);

        uploader = FTPStorageUploader.builder()
                .host(HOST)
                .port(PORT)
                .credentials(USERNAME, PASSWORD)
                .build();
    }

    @Test
    void builder_ShouldValidateParameters() {
        assertThrows(IllegalArgumentException.class, () ->
            FTPStorageUploader.builder().build());

        assertThrows(IllegalArgumentException.class, () ->
            FTPStorageUploader.builder()
                .host("")
                .build());

        assertThrows(IllegalArgumentException.class, () ->
            FTPStorageUploader.builder()
                .host(HOST)
                .port(0)
                .build());

        assertThrows(IllegalArgumentException.class, () ->
            FTPStorageUploader.builder()
                .host(HOST)
                .port(65536)
                .build());

        assertDoesNotThrow(() ->
            FTPStorageUploader.builder()
                .host(HOST)
                .port(PORT)
                .build());
    }

    @Test
    void upload_ShouldHandleFileUpload() throws IOException, ExecutionException, InterruptedException {
        // Create a test file
        Path testFile = tempDir.resolve("test.txt");
        Files.write(testFile, "test content".getBytes());

        CompletableFuture<UploadResult> future = uploader.upload(testFile, "test/file.txt", null);

        UploadResult result = future.get();
        assertNotNull(result);
        assertEquals("test/file.txt", result.getDestination());
        assertEquals("text/plain", result.getContentType());
        assertEquals(Files.size(testFile), result.getSize());
    }

    @Test
    void upload_ShouldHandleStreamUpload() throws ExecutionException, InterruptedException {
        String content = "test content";
        InputStream inputStream = new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));

        CompletableFuture<UploadResult> future = uploader.upload(inputStream, "test/stream.txt", null);

        UploadResult result = future.get();
        assertNotNull(result);
        assertEquals("test/stream.txt", result.getDestination());
        assertEquals(content.getBytes().length, result.getSize());
        assertEquals("application/octet-stream", result.getContentType());
    }

    @Test
    void upload_ShouldHandleBasePath() throws ExecutionException, InterruptedException {
        uploader = FTPStorageUploader.builder()
                .host(HOST)
                .port(PORT)
                .basePath("/base/path")
                .build();

        String content = "test content";
        InputStream inputStream = new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));

        CompletableFuture<UploadResult> future = uploader.upload(inputStream, "test.txt", null);

        UploadResult result = future.get();
        assertEquals("base/path/test.txt", result.getDestination());
    }

    @Test
    void upload_ShouldCreateDirectoryStructure() throws IOException {
        String content = "test content";
        InputStream inputStream = new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));

        assertDoesNotThrow(() ->
            uploader.upload(inputStream, "deep/nested/path/test.txt", null));

        verify(ftpClient, times(3)).makeDirectory(anyString());
    }

    @Test
    void upload_ShouldHandleUploadFailure() throws IOException {
        when(ftpClient.storeFile(anyString(), any(InputStream.class))).thenReturn(false);

        String content = "test content";
        InputStream inputStream = new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));

        assertThrows(StorageException.class, () ->
            uploader.upload(inputStream, "test.txt", null).get());
    }

    @Test
    void isReady_ShouldReturnCorrectState() {
        assertTrue(uploader.isReady());

        // Test with connection failure
        FTPStorageUploader failingUploader = FTPStorageUploader.builder()
                .host("invalid-host")
                .port(PORT)
                .build();
        assertFalse(failingUploader.isReady());
    }
}