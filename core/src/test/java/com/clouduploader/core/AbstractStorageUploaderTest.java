package com.clouduploader.core;

import org.junit.jupiter.api.Test;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AbstractStorageUploaderTest {
    private static class TestStorageUploader extends AbstractStorageUploader {
        @Override
        public java.util.concurrent.CompletableFuture<UploadResult> upload(Path source, String destination, Map<String, String> metadata) {
            return null;
        }

        @Override
        public java.util.concurrent.CompletableFuture<UploadResult> upload(java.io.InputStream inputStream, String destination, Map<String, String> metadata) {
            return null;
        }

        @Override
        public java.util.concurrent.CompletableFuture<DownloadResult> download(String source, Path destination) {
            return null;
        }

        @Override
        public java.util.concurrent.CompletableFuture<java.io.InputStream> downloadAsStream(String source) {
            return null;
        }

        @Override
        public java.util.concurrent.CompletableFuture<Boolean> exists(String path) {
            return java.util.concurrent.CompletableFuture.completedFuture(false);
        }

        @Override
        public java.util.concurrent.CompletableFuture<Boolean> delete(String path) {
            return java.util.concurrent.CompletableFuture.completedFuture(false);
        }

        @Override
        public boolean isReady() {
            return true;
        }
    }

    private final TestStorageUploader uploader = new TestStorageUploader();

    @Test
    void normalizeDestinationPath_ShouldHandleVariousPathFormats() {
        assertEquals("path/to/file", uploader.normalizeDestinationPath("/path/to/file/"));
        assertEquals("path/to/file", uploader.normalizeDestinationPath("\\path\\to\\file\\"));
        assertEquals("single", uploader.normalizeDestinationPath("/single/"));
    }

    @Test
    void getContentType_ShouldReturnCorrectMimeType() {
        assertEquals("text/plain", uploader.getContentType(Paths.get("test.txt")));
        assertEquals("application/json", uploader.getContentType(Paths.get("data.json")));
        assertEquals("application/octet-stream", uploader.getContentType(Paths.get("unknown.xyz")));
    }

    @Test
    void validateParameters_ShouldThrowExceptionForInvalidInput() {
        assertThrows(IllegalArgumentException.class, () -> 
            uploader.validateParameters(null, "destination"));
        assertThrows(IllegalArgumentException.class, () -> 
            uploader.validateParameters(Paths.get("test.txt"), null));
        assertThrows(IllegalArgumentException.class, () -> 
            uploader.validateParameters(Paths.get("test.txt"), "  "));
    }

    @Test
    void sanitizeMetadata_ShouldHandleNullAndValidInput() {
        assertTrue(uploader.sanitizeMetadata(null).isEmpty());
        
        Map<String, String> metadata = new HashMap<>();
        metadata.put("key1", "value1");
        metadata.put("key2", "value2");
        
        Map<String, String> sanitized = uploader.sanitizeMetadata(metadata);
        assertEquals(2, sanitized.size());
        assertEquals("value1", sanitized.get("key1"));
        assertEquals("value2", sanitized.get("key2"));
        
        // Verify immutability
        assertThrows(UnsupportedOperationException.class, () -> 
            sanitized.put("key3", "value3"));
    }
}