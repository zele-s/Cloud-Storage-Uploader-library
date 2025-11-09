package com.clouduploader.aws;

import com.clouduploader.core.StorageException;
import com.clouduploader.core.UploadResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;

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

class S3StorageUploaderTest {
    
    @Mock
    private S3Client s3Client;
    
    @TempDir
    Path tempDir;
    
    private S3StorageUploader uploader;
    private static final String BUCKET_NAME = "test-bucket";
    
    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        
        PutObjectResponse mockResponse = PutObjectResponse.builder()
                .eTag("test-etag")
                .build();
                
        when(s3Client.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenReturn(mockResponse);
                
        uploader = S3StorageUploader.builder()
                .s3Client(s3Client)
                .bucket(BUCKET_NAME)
                .build();
    }
    
    @Test
    void builder_ShouldRequireEitherClientOrRegion() {
        assertThrows(IllegalArgumentException.class, () -> 
            S3StorageUploader.builder().bucket(BUCKET_NAME).build());
            
        assertDoesNotThrow(() -> 
            S3StorageUploader.builder()
                .region(Region.US_EAST_1)
                .bucket(BUCKET_NAME)
                .build());
                
        assertDoesNotThrow(() -> 
            S3StorageUploader.builder()
                .s3Client(s3Client)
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
        
        verify(s3Client).putObject(any(PutObjectRequest.class), any(RequestBody.class));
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
        
        verify(s3Client).putObject(any(PutObjectRequest.class), any(RequestBody.class));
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
        assertTrue(uploader.isReady());
        
        // Test with invalid bucket
        S3StorageUploader invalidUploader = S3StorageUploader.builder()
                .s3Client(s3Client)
                .bucket("   ")
                .build();
        assertFalse(invalidUploader.isReady());
    }
}