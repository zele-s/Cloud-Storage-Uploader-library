package com.clouduploader.gcp;

import com.clouduploader.core.StorageException;
import com.clouduploader.core.UploadResult;
import com.google.cloud.storage.Blob;
import com.google.cloud.storage.BlobId;
import com.google.cloud.storage.BlobInfo;
import com.google.cloud.storage.Storage;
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
import static org.mockito.Mockito.*;

class GCPStorageUploaderTest {
    
    @Mock
    private Storage storage;
    
    @Mock
    private Blob blob;
    
    @TempDir
    Path tempDir;
    
    private GCPStorageUploader uploader;
    private static final String BUCKET_NAME = "test-bucket";
    private static final String PROJECT_ID = "test-project";
    
    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        
        when(storage.create(any(BlobInfo.class), any(byte[].class))).thenReturn(blob);
        when(blob.getEtag()).thenReturn("test-etag");
        
        uploader = GCPStorageUploader.builder()
                .storage(storage)
                .bucket(BUCKET_NAME)
                .build();
    }
    
    @Test
    void builder_ShouldRequireEitherStorageOrProjectId() {
        assertThrows(IllegalArgumentException.class, () -> 
            GCPStorageUploader.builder()
                .bucket(BUCKET_NAME)
                .build());
                
        assertDoesNotThrow(() -> 
            GCPStorageUploader.builder()
                .projectId(PROJECT_ID)
                .bucket(BUCKET_NAME)
                .build());
                
        assertDoesNotThrow(() -> 
            GCPStorageUploader.builder()
                .storage(storage)
                .bucket(BUCKET_NAME)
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
        
        verify(storage).create(any(BlobInfo.class), any(byte[].class));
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
        
        verify(storage).create(any(BlobInfo.class), any(byte[].class));
    }
    
    @Test
    void upload_ShouldThrowExceptionForInvalidInput() {
        assertThrows(IllegalArgumentException.class, () -> 
            uploader.upload((Path)null, "destination", null));
            
        assertThrows(IllegalArgumentException.class, () -> 
            uploader.upload((InputStream)null, "destination", null));
            
        assertThrows(IllegalArgumentException.class, () -> 
            uploader.upload(Path.of("test.txt"), null, null));
            
        assertThrows(IllegalArgumentException.class, () -> 
            uploader.upload(Path.of("test.txt"), "", null));
    }
    
    @Test
    void isReady_ShouldReturnCorrectState() {
        when(storage.get(BUCKET_NAME)).thenReturn(null);
        assertTrue(uploader.isReady());
        
        when(storage.get(BUCKET_NAME)).thenThrow(new RuntimeException());
        assertFalse(uploader.isReady());
    }
}