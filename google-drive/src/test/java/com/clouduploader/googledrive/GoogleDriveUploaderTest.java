package com.clouduploader.googledrive;

import com.clouduploader.core.StorageException;
import com.clouduploader.core.UploadResult;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.model.File;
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
class GoogleDriveUploaderTest {

    @Mock
    private Drive driveService;

    @Mock
    private Drive.Files driveFiles;

    @Mock
    private Drive.Files.Create createRequest;

    @Mock
    private Drive.About driveAbout;

    @Mock
    private Drive.About.Get aboutGetRequest;

    private GoogleDriveUploader uploader;
    private final String parentFolderId = "test-folder-id";

    @BeforeEach
    void setUp() {
        uploader = GoogleDriveUploader.builder()
                .driveService(driveService)
                .parentFolder(parentFolderId)
                .build();

        // Setup common mocks
        when(driveService.files()).thenReturn(driveFiles);
        when(driveService.about()).thenReturn(driveAbout);
    }

    @Test
    void constructorShouldThrowExceptionWhenDriveServiceIsNull() {
        assertThrows(NullPointerException.class, () ->
                GoogleDriveUploader.builder()
                        .driveService(null)
                        .build()
        );
    }

    @Test
    void uploadPathShouldCompleteSuccessfully() throws IOException, ExecutionException, InterruptedException {
        // Prepare test file
        Path tempFile = Files.createTempFile("test", ".txt");
        Files.write(tempFile, "test content".getBytes());

        // Mock responses
        File responseFile = new File()
                .setId("test-file-id")
                .setName("test.txt")
                .setSize(100L)
                .setMimeType("text/plain");

        when(driveFiles.create(any(File.class), any())).thenReturn(createRequest);
        when(createRequest.setFields(anyString())).thenReturn(createRequest);
        when(createRequest.execute()).thenReturn(responseFile);

        // Execute upload
        CompletableFuture<UploadResult> future = uploader.upload(tempFile, "test.txt", null);
        UploadResult result = future.get();

        // Verify result
        assertNotNull(result);
        assertEquals("test.txt", result.getDestination());
        assertEquals("test-file-id", result.getIdentifier());

        // Clean up
        Files.deleteIfExists(tempFile);
    }

    @Test
    void uploadInputStreamShouldCompleteSuccessfully() throws IOException, ExecutionException, InterruptedException {
        // Prepare test data
        String content = "test content";
        InputStream inputStream = new ByteArrayInputStream(content.getBytes());
        Map<String, String> metadata = new HashMap<>();
        metadata.put("key", "value");

        // Mock responses
        File responseFile = new File()
                .setId("test-file-id")
                .setName("test.txt")
                .setSize(100L)
                .setMimeType("application/octet-stream");

        when(driveFiles.create(any(File.class), any())).thenReturn(createRequest);
        when(createRequest.setFields(anyString())).thenReturn(createRequest);
        when(createRequest.execute()).thenReturn(responseFile);

        // Execute upload
        CompletableFuture<UploadResult> future = uploader.upload(inputStream, "test.txt", metadata);
        UploadResult result = future.get();

        // Verify result
        assertNotNull(result);
        assertEquals("test.txt", result.getDestination());
        assertEquals("test-file-id", result.getIdentifier());
        assertEquals("application/octet-stream", result.getContentType());
    }

    @Test
    void uploadShouldHandleErrors() throws IOException {
        // Prepare test file
        Path tempFile = Files.createTempFile("test", ".txt");
        Files.write(tempFile, "test content".getBytes());

        // Mock error
        when(driveFiles.create(any(File.class), any())).thenReturn(createRequest);
        when(createRequest.setFields(anyString())).thenReturn(createRequest);
        when(createRequest.execute()).thenThrow(new IOException("Upload failed"));

        // Execute and verify
        CompletableFuture<UploadResult> future = uploader.upload(tempFile, "test.txt", null);
        StorageException exception = assertThrows(StorageException.class, future::get);
        assertTrue(exception.getMessage().contains("Failed to upload"));

        // Clean up
        Files.deleteIfExists(tempFile);
    }

    @Test
    void isReadyShouldReturnTrueWhenServiceIsAvailable() throws IOException {
        when(driveAbout.get()).thenReturn(aboutGetRequest);
        when(aboutGetRequest.setFields(anyString())).thenReturn(aboutGetRequest);
        when(aboutGetRequest.execute()).thenReturn(new com.google.api.services.drive.model.About());

        assertTrue(uploader.isReady());
    }

    @Test
    void isReadyShouldReturnFalseWhenServiceIsUnavailable() throws IOException {
        when(driveAbout.get()).thenReturn(aboutGetRequest);
        when(aboutGetRequest.setFields(anyString())).thenReturn(aboutGetRequest);
        when(aboutGetRequest.execute()).thenThrow(new IOException("Service unavailable"));

        assertFalse(uploader.isReady());
    }
}