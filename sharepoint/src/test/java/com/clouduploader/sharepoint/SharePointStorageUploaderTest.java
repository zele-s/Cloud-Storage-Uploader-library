package com.clouduploader.sharepoint;

import com.clouduploader.core.StorageException;
import com.clouduploader.core.UploadResult;
import com.microsoft.graph.models.DriveItem;
import com.microsoft.graph.requests.GraphServiceClient;
import com.microsoft.graph.requests.SiteCollectionRequestBuilder;
import com.microsoft.graph.requests.SiteRequestBuilder;
import com.microsoft.graph.requests.DriveRequestBuilder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import okhttp3.Request;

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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SharePointStorageUploaderTest {

    @Mock
    private GraphServiceClient<Request> graphClient;

    @Mock
    private SiteCollectionRequestBuilder sitesRequestBuilder;

    @Mock
    private SiteRequestBuilder siteRequestBuilder;

    @Mock
    private DriveRequestBuilder driveRequestBuilder;

    private SharePointStorageUploader uploader;
    private final String siteId = "test-site-id";
    private final String driveId = "test-drive-id";
    private final String parentFolderId = "test-folder-id";

    @BeforeEach
    void setUp() {
        uploader = SharePointStorageUploader.builder()
                .graphClient(graphClient)
                .siteId(siteId)
                .driveId(driveId)
                .parentFolder(parentFolderId)
                .build();

        // Setup common mocks
        when(graphClient.sites(siteId)).thenReturn(sitesRequestBuilder);
        when(sitesRequestBuilder.drives(driveId)).thenReturn(driveRequestBuilder);
    }

    @Test
    void constructorShouldThrowExceptionWhenGraphClientIsNull() {
        assertThrows(NullPointerException.class, () ->
                SharePointStorageUploader.builder()
                        .siteId(siteId)
                        .driveId(driveId)
                        .build()
        );
    }

    @Test
    void constructorShouldThrowExceptionWhenSiteIdIsNull() {
        assertThrows(NullPointerException.class, () ->
                SharePointStorageUploader.builder()
                        .graphClient(graphClient)
                        .driveId(driveId)
                        .build()
        );
    }

    @Test
    void constructorShouldThrowExceptionWhenDriveIdIsNull() {
        assertThrows(NullPointerException.class, () ->
                SharePointStorageUploader.builder()
                        .graphClient(graphClient)
                        .siteId(siteId)
                        .build()
        );
    }

    @Test
    void uploadPathShouldCompleteSuccessfully() throws IOException, ExecutionException, InterruptedException {
        // Prepare test file
        Path tempFile = Files.createTempFile("test", ".txt");
        Files.write(tempFile, "test content".getBytes());

        // Mock responses
        DriveItem responseItem = new DriveItem();
        responseItem.id = "test-file-id";
        responseItem.name = "test.txt";
        responseItem.size = 100L;

        // Mock the upload request chain
        mockUploadRequestChain(responseItem);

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
        DriveItem responseItem = new DriveItem();
        responseItem.id = "test-file-id";
        responseItem.name = "test.txt";
        responseItem.size = 100L;

        // Mock the upload request chain
        mockUploadRequestChain(responseItem);

        // Execute upload
        CompletableFuture<UploadResult> future = uploader.upload(inputStream, "test.txt", metadata);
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
        when(driveRequestBuilder.buildRequest()).thenThrow(new RuntimeException("Upload failed"));

        // Execute and verify
        CompletableFuture<UploadResult> future = uploader.upload(tempFile, "test.txt", null);
        StorageException exception = assertThrows(StorageException.class, future::get);
        assertTrue(exception.getMessage().contains("Failed to upload"));

        // Clean up
        Files.deleteIfExists(tempFile);
    }

    @Test
    void isReadyShouldReturnTrueWhenServiceIsAvailable() {
        when(driveRequestBuilder.buildRequest()).thenReturn(mock());
        assertTrue(uploader.isReady());
    }

    @Test
    void isReadyShouldReturnFalseWhenServiceIsUnavailable() {
        when(driveRequestBuilder.buildRequest()).thenThrow(new RuntimeException("Service unavailable"));
        assertFalse(uploader.isReady());
    }

    private void mockUploadRequestChain(DriveItem responseItem) {
        // Mock the content upload request chain
        when(driveRequestBuilder.root()).thenReturn(mock());
        when(driveRequestBuilder.root().itemWithPath(any())).thenReturn(mock());
        when(driveRequestBuilder.root().itemWithPath(any()).content()).thenReturn(mock());
        when(driveRequestBuilder.root().itemWithPath(any()).content().buildRequest()).thenReturn(mock());
        when(driveRequestBuilder.root().itemWithPath(any()).content().buildRequest().put(any(InputStream.class)))
            .thenReturn(responseItem);
    }
}