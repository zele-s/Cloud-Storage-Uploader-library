package com.clouduploader.azure;

import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.models.BlobHttpHeaders;
import com.azure.storage.blob.models.BlobProperties;
import com.clouduploader.core.UploadResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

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
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.*;

class AzureBlobStorageUploaderTest {
    
    @Mock
    private BlobServiceClient blobServiceClient;
    
    @Mock
    private BlobContainerClient containerClient;
    
    @Mock
    private BlobClient blobClient;
    
    @Mock
    private BlobProperties blobProperties;
    
    @TempDir
    Path tempDir;
    
    private AzureBlobStorageUploader uploader;
    private static final String CONTAINER_NAME = "test-container";
    
    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        
        when(blobServiceClient.getBlobContainerClient(CONTAINER_NAME)).thenReturn(containerClient);
        when(containerClient.exists()).thenReturn(true);
        when(containerClient.getBlobClient(any())).thenReturn(blobClient);
        when(blobClient.getProperties()).thenReturn(blobProperties);
        when(blobProperties.getETag()).thenReturn("test-etag");
        
        uploader = AzureBlobStorageUploader.builder()
                .blobServiceClient(blobServiceClient)
                .container(CONTAINER_NAME)
                .build();
    }
    
    @Test
    void builder_ShouldRequireEitherClientOrConnectionString() {
        assertThrows(IllegalArgumentException.class, () -> 
            AzureBlobStorageUploader.builder()
                .container(CONTAINER_NAME)
                .build());
                
        assertDoesNotThrow(() -> 
            AzureBlobStorageUploader.builder()
                .connectionString("test-connection-string")
                .container(CONTAINER_NAME)
                .build());
                
        assertDoesNotThrow(() -> 
            AzureBlobStorageUploader.builder()
                .blobServiceClient(blobServiceClient)
                .container(CONTAINER_NAME)
                .build());
    }
    
    @Test
    void upload_ShouldHandleFileUpload() throws IOException, ExecutionException, InterruptedException {
        // Create a test file
        Path testFile = tempDir.resolve("test.txt");
        Files.write(testFile, "test content".getBytes());
        
        Map<String, String> metadata = Map.of("key1", "value1");
        CompletableFuture<UploadResult> future = uploader.upload(testFile, "test/file.txt", metadata);
        
        UploadResult result = future.get();
        assertNotNull(result);
        assertEquals("test/file.txt", result.getDestination());
        assertEquals("text/plain", result.getContentType());
        assertEquals("test-etag", result.getIdentifier());
        
        verify(blobClient).uploadFromFile(eq(testFile.toString()), eq(true));
        verify(blobClient).setHttpHeaders(any(BlobHttpHeaders.class));
        verify(blobClient).setMetadata(eq(metadata));
    }
    
    @Test
    void upload_ShouldHandleStreamUpload() throws ExecutionException, InterruptedException {
        String content = "test content";
        InputStream inputStream = new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
        
        CompletableFuture<UploadResult> future = uploader.upload(inputStream, "test/stream.txt", null);
        
        UploadResult result = future.get();
        assertNotNull(result);
        assertEquals("test/stream.txt", result.getDestination());
        
        verify(blobClient).upload(any(InputStream.class), anyBoolean());
        verify(blobClient).setHttpHeaders(any(BlobHttpHeaders.class));
    }
    
    @Test
    void upload_ShouldCreateContainerIfNotExists() {
        when(containerClient.exists()).thenReturn(false);
        
        assertDoesNotThrow(() -> uploader.upload(
            new ByteArrayInputStream("test".getBytes()),
            "test.txt",
            null
        ));
        
        verify(containerClient).create();
    }
    
    @Test
    void isReady_ShouldReturnCorrectState() {
        assertTrue(uploader.isReady());
        
        // Test with invalid container
        AzureBlobStorageUploader invalidUploader = AzureBlobStorageUploader.builder()
                .blobServiceClient(blobServiceClient)
                .container("   ")
                .build();
        assertFalse(invalidUploader.isReady());
    }
}