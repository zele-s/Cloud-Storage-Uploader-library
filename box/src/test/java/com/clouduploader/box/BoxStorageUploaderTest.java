package com.clouduploader.box;

import com.box.sdk.*;
import com.clouduploader.core.StorageException;
import com.clouduploader.core.UploadResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BoxStorageUploaderTest {

    @Mock
    private BoxAPIConnection api;

    @Mock
    private BoxFolder rootFolder;

    @Mock
    private BoxFolder.Info rootFolderInfo;

    private BoxStorageUploader uploader;
    private final String folderId = "test-folder-id";

    @BeforeEach
    void setUp() {
        // Setup mock behavior
        when(rootFolder.getInfo()).thenReturn(rootFolderInfo);
        when(rootFolderInfo.getID()).thenReturn(folderId);
        
        // Create uploader instance
        uploader = BoxStorageUploader.builder()
                .api(api)
                .folderId(folderId)
                .build();

        // Mock static method
        mockStatic(BoxFolder.class);
        when(BoxFolder.getRootFolder(any())).thenReturn(rootFolder);
    }

    @Test
    void constructorShouldThrowExceptionWhenApiIsNull() {
        assertThrows(NullPointerException.class, () ->
                BoxStorageUploader.builder()
                        .build()
        );
    }

    @Test
    void uploadPathShouldCompleteSuccessfully() throws IOException, ExecutionException, InterruptedException {
        // Prepare test file
        Path tempFile = Files.createTempFile("test", ".txt");
        Files.write(tempFile, "test content".getBytes());

        // Mock responses
        BoxFile.Info fileInfo = mock(BoxFile.Info.class);
        when(fileInfo.getID()).thenReturn("test-file-id");
        when(fileInfo.getName()).thenReturn("test.txt");
        when(fileInfo.getSize()).thenReturn(100L);

        // Mock folder behavior
        BoxFolder folder = mock(BoxFolder.class);
        when(folder.uploadFile(any(InputStream.class), anyString())).thenReturn(fileInfo);
        mockFolderIteration(folder, false);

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
        BoxFile.Info fileInfo = mock(BoxFile.Info.class);
        when(fileInfo.getID()).thenReturn("test-file-id");
        when(fileInfo.getName()).thenReturn("test.txt");
        when(fileInfo.getSize()).thenReturn(100L);

        // Mock folder behavior
        BoxFolder folder = mock(BoxFolder.class);
        when(folder.uploadFile(any(InputStream.class), anyString())).thenReturn(fileInfo);
        mockFolderIteration(folder, false);

        // Execute upload
        CompletableFuture<UploadResult> future = uploader.upload(inputStream, "test.txt", metadata);
        UploadResult result = future.get();

        // Verify result
        assertNotNull(result);
        assertEquals("test.txt", result.getDestination());
        assertEquals("test-file-id", result.getIdentifier());
    }

    @Test
    void uploadShouldHandleFileOverwrite() throws IOException, ExecutionException, InterruptedException {
        // Prepare test data
        String content = "test content";
        InputStream inputStream = new ByteArrayInputStream(content.getBytes());

        // Mock existing file info
        BoxFile.Info existingFileInfo = mock(BoxFile.Info.class);
        when(existingFileInfo.getID()).thenReturn("existing-file-id");
        when(existingFileInfo.getName()).thenReturn("test.txt");

        // Mock new version info
        BoxFile.Info newVersionInfo = mock(BoxFile.Info.class);
        when(newVersionInfo.getID()).thenReturn("test-file-id");
        when(newVersionInfo.getName()).thenReturn("test.txt");
        when(newVersionInfo.getSize()).thenReturn(100L);

        // Mock file and folder behavior
        BoxFile existingFile = mock(BoxFile.class);
        when(existingFile.uploadNewVersion(any(InputStream.class))).thenReturn(newVersionInfo);
        
        BoxFolder folder = mock(BoxFolder.class);
        mockFolderIteration(folder, true, existingFileInfo);

        // Execute upload
        CompletableFuture<UploadResult> future = uploader.upload(inputStream, "test.txt", null);
        UploadResult result = future.get();

        // Verify result
        assertNotNull(result);
        assertEquals("test.txt", result.getDestination());
        assertEquals("test-file-id", result.getIdentifier());
    }

    @Test
    void uploadShouldHandleErrors() throws IOException {
        // Prepare test file
        Path tempFile = Files.createTempFile("test", ".txt");
        Files.write(tempFile, "test content".getBytes());

        // Mock error
        BoxFolder folder = mock(BoxFolder.class);
        when(folder.uploadFile(any(InputStream.class), anyString()))
            .thenThrow(new BoxAPIException("Upload failed"));
        mockFolderIteration(folder, false);

        // Execute and verify
        CompletableFuture<UploadResult> future = uploader.upload(tempFile, "test.txt", null);
        StorageException exception = assertThrows(StorageException.class, future::get);
        assertTrue(exception.getMessage().contains("Failed to upload"));

        // Clean up
        Files.deleteIfExists(tempFile);
    }

    @Test
    void isReadyShouldReturnTrueWhenServiceIsAvailable() {
        when(rootFolder.getInfo()).thenReturn(mock(BoxFolder.Info.class));
        assertTrue(uploader.isReady());
    }

    @Test
    void isReadyShouldReturnFalseWhenServiceIsUnavailable() {
        when(rootFolder.getInfo()).thenThrow(new BoxAPIException("Service unavailable"));
        assertFalse(uploader.isReady());
    }

    private void mockFolderIteration(BoxFolder folder, boolean hasExistingFile, BoxFile.Info... existingFiles) {
        @SuppressWarnings("unchecked")
        Iterator<BoxItem.Info> iterator = mock(Iterator.class);
        when(iterator.hasNext()).thenReturn(hasExistingFile);
        if (hasExistingFile && existingFiles.length > 0) {
            when(iterator.next()).thenReturn(existingFiles[0]);
        }

        when(folder.iterator()).thenReturn(iterator);
    }
}