package com.clouduploader.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MimeTypeUtilTest {
    
    @Test
    void getMimeType_ShouldReturnCorrectMimeType() {
        assertEquals("text/plain", MimeTypeUtil.getMimeType("txt"));
        assertEquals("image/jpeg", MimeTypeUtil.getMimeType("jpg"));
        assertEquals("application/json", MimeTypeUtil.getMimeType("json"));
        assertEquals("application/vnd.openxmlformats-officedocument.wordprocessingml.document", 
                    MimeTypeUtil.getMimeType("docx"));
    }

    @Test
    void getMimeType_ShouldHandleNullAndEmptyInput() {
        assertEquals("application/octet-stream", MimeTypeUtil.getMimeType(null));
        assertEquals("application/octet-stream", MimeTypeUtil.getMimeType(""));
        assertEquals("application/octet-stream", MimeTypeUtil.getMimeType("   "));
    }

    @Test
    void getMimeType_ShouldHandleUnknownExtensions() {
        assertEquals("application/octet-stream", MimeTypeUtil.getMimeType("unknown"));
        assertEquals("application/octet-stream", MimeTypeUtil.getMimeType("xyz"));
    }

    @Test
    void getMimeType_ShouldBeCaseInsensitive() {
        assertEquals("text/plain", MimeTypeUtil.getMimeType("TXT"));
        assertEquals("text/plain", MimeTypeUtil.getMimeType("txt"));
        assertEquals("image/jpeg", MimeTypeUtil.getMimeType("JPG"));
        assertEquals("image/jpeg", MimeTypeUtil.getMimeType("jpg"));
    }
}