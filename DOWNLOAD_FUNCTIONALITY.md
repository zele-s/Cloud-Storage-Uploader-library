# 📥 Download Functionality - Complete Guide

## ✨ **What's New**

Your cloud storage uploader now supports **full CRUD operations**:

| Operation | Status | Description |
|-----------|--------|-------------|
| ✅ **Create** | Added | Upload files to cloud storage |
| ✅ **Read** | **NEW** | Download files from cloud storage |
| ✅ **Update** | Added | Re-upload with overwrite |
| ✅ **Delete** | **NEW** | Delete files from cloud storage |
| ✅ **Exists** | **NEW** | Check if files exist |

---

## 📋 **New APIs Added**

### 1. **Download to File**

Download a file from cloud storage to your local filesystem.

```java
CompletableFuture<DownloadResult> download(String source, Path destination)
```

**Parameters:**
- `source`: Path in cloud storage (e.g., `"uploads/file.txt"`)
- `destination`: Local file path where to save

**Returns:** `DownloadResult` containing:
- Source path
- Destination path
- File size
- Content type
- ETag/identifier

**Example:**
```java
CloudStorageUploader storage = CloudStorageUploader.builder()
    .connectionString(connectionString)
    .container(containerName)
    .build();

storage.download("uploads/document.pdf", Paths.get("downloaded.pdf"))
    .thenAccept(result -> {
        System.out.println("Downloaded: " + result.getSize() + " bytes");
        System.out.println("To: " + result.getDestination());
    })
    .join();
```

---

### 2. **Download as Stream**

Get an InputStream to read the file content without saving to disk.

```java
CompletableFuture<InputStream> downloadAsStream(String source)
```

**Parameters:**
- `source`: Path in cloud storage

**Returns:** `InputStream` with the file content

**Example:**
```java
storage.downloadAsStream("uploads/data.json")
    .thenAccept(inputStream -> {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(inputStream))) {
            String line;
            while ((line = reader.readLine()) != null) {
                System.out.println(line);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    })
    .join();
```

---

### 3. **Check if File Exists**

Verify if a file exists in cloud storage before downloading or deleting.

```java
CompletableFuture<Boolean> exists(String path)
```

**Parameters:**
- `path`: Path in cloud storage

**Returns:** `true` if file exists, `false` otherwise

**Example:**
```java
storage.exists("uploads/important-file.txt")
    .thenAccept(exists -> {
        if (exists) {
            System.out.println("File found!");
            // Proceed with download
        } else {
            System.out.println("File not found");
        }
    })
    .join();
```

---

### 4. **Delete File**

Remove a file from cloud storage.

```java
CompletableFuture<Boolean> delete(String path)
```

**Parameters:**
- `path`: Path in cloud storage to delete

**Returns:** `true` if deleted, `false` if file didn't exist

**Example:**
```java
storage.delete("uploads/old-file.txt")
    .thenAccept(deleted -> {
        if (deleted) {
            System.out.println("File deleted successfully");
        } else {
            System.out.println("File didn't exist");
        }
    })
    .join();
```

---

## 🎯 **Complete Workflow Examples**

### Example 1: Upload → Check → Download → Delete

```java
CloudStorageUploader storage = CloudStorageUploader.builder()
    .connectionString(System.getenv("AZURE_STORAGE_CONNECTION_STRING"))
    .container(System.getenv("AZURE_CONTAINER_NAME"))
    .build();

String remotePath = "uploads/document.pdf";
Path localFile = Paths.get("document.pdf");
Path downloadPath = Paths.get("downloaded-document.pdf");

// 1. Upload
storage.upload(localFile, remotePath, null)
    .thenAccept(uploadResult -> {
        System.out.println("✓ Uploaded: " + uploadResult.getSize() + " bytes");
        
        // 2. Check existence
        return storage.exists(remotePath);
    })
    .thenCompose(exists -> {
        System.out.println("✓ File exists: " + exists);
        
        // 3. Download
        return storage.download(remotePath, downloadPath);
    })
    .thenAccept(downloadResult -> {
        System.out.println("✓ Downloaded to: " + downloadResult.getDestination());
        
        // 4. Delete
        return storage.delete(remotePath);
    })
    .thenAccept(deleted -> {
        System.out.println("✓ Deleted: " + deleted);
    })
    .exceptionally(error -> {
        System.err.println("✗ Error: " + error.getMessage());
        return null;
    })
    .join();
```

---

### Example 2: Batch Download

```java
List<String> filesToDownload = List.of(
    "uploads/file1.txt",
    "uploads/file2.pdf",
    "uploads/file3.jpg"
);

List<CompletableFuture<DownloadResult>> futures = filesToDownload.stream()
    .map(remotePath -> {
        String fileName = Paths.get(remotePath).getFileName().toString();
        return storage.download(remotePath, Paths.get("downloads/" + fileName));
    })
    .toList();

// Wait for all downloads to complete
CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]))
    .thenRun(() -> {
        System.out.println("All files downloaded!");
        futures.forEach(future -> {
            DownloadResult result = future.join();
            System.out.println("  - " + result.getDestination());
        });
    })
    .join();
```

---

### Example 3: Safe Download with Existence Check

```java
public CompletableFuture<Path> safeDownload(String remotePath, Path localPath) {
    return storage.exists(remotePath)
        .thenCompose(exists -> {
            if (!exists) {
                throw new StorageException("File not found: " + remotePath);
            }
            return storage.download(remotePath, localPath);
        })
        .thenApply(DownloadResult::getDestination);
}

// Usage
safeDownload("uploads/report.pdf", Paths.get("report.pdf"))
    .thenAccept(path -> System.out.println("Downloaded to: " + path))
    .exceptionally(error -> {
        System.err.println("Download failed: " + error.getMessage());
        return null;
    })
    .join();
```

---

## 🚀 **Using the Example Programs**

### 1. **Simple Download Example**

```bash
# Download a single file
java -cp examples/target/examples-1.0.0-jar-with-dependencies.jar \
  com.clouduploader.examples.CloudDownloaderExample \
  uploads/file.txt downloaded-file.txt
```

**Output:**
```
Checking if file exists: uploads/file.txt
✓ File exists, starting download...
From: uploads/file.txt
To: downloaded-file.txt

✓ Download successful!
  Source: uploads/file.txt
  Destination: downloaded-file.txt
  Size: 1.25 KB
  Content Type: text/plain
  ETag: "0x8DC..."
```

---

### 2. **Full Storage Manager (All Operations)**

```bash
# Upload a file
java -cp examples/target/examples-1.0.0-jar-with-dependencies.jar \
  com.clouduploader.examples.CloudStorageManagerExample \
  upload test.txt uploads/test.txt

# Check if exists
java -cp examples/target/examples-1.0.0-jar-with-dependencies.jar \
  com.clouduploader.examples.CloudStorageManagerExample \
  exists uploads/test.txt

# Download the file
java -cp examples/target/examples-1.0.0-jar-with-dependencies.jar \
  com.clouduploader.examples.CloudStorageManagerExample \
  download uploads/test.txt downloaded-test.txt

# Delete the file
java -cp examples/target/examples-1.0.0-jar-with-dependencies.jar \
  com.clouduploader.examples.CloudStorageManagerExample \
  delete uploads/test.txt
```

---

## 📊 **DownloadResult Class**

The `DownloadResult` class provides information about the downloaded file:

```java
public class DownloadResult {
    private final String source;        // Source path in cloud storage
    private final Path destination;     // Local destination path
    private final long size;            // File size in bytes
    private final String contentType;   // MIME type
    private final String identifier;    // ETag or unique ID
    
    // Getters
    public String getSource() { ... }
    public Path getDestination() { ... }
    public long getSize() { ... }
    public String getContentType() { ... }
    public String getIdentifier() { ... }
}
```

---

## 🏗️ **Architecture Changes**

### Interface: `StorageUploader`

```java
public interface StorageUploader {
    // Existing methods
    CompletableFuture<UploadResult> upload(Path source, String destination, Map<String, String> metadata);
    CompletableFuture<UploadResult> upload(InputStream inputStream, String destination, Map<String, String> metadata);
    
    // NEW: Download methods
    CompletableFuture<DownloadResult> download(String source, Path destination);
    CompletableFuture<InputStream> downloadAsStream(String source);
    
    // NEW: Utility methods
    CompletableFuture<Boolean> exists(String path);
    CompletableFuture<Boolean> delete(String path);
    
    boolean isReady();
}
```

### Implementations

Both `CloudStorageUploader` (core) and `AzureBlobStorageUploader` (azure-blob module) now implement all these methods.

---

## 🔄 **Complete API Reference**

| Method | Purpose | Returns | Async? |
|--------|---------|---------|--------|
| `upload(Path, String, Map)` | Upload file from filesystem | `UploadResult` | ✅ Yes |
| `upload(InputStream, String, Map)` | Upload from stream | `UploadResult` | ✅ Yes |
| `download(String, Path)` | Download to filesystem | `DownloadResult` | ✅ Yes |
| `downloadAsStream(String)` | Download as stream | `InputStream` | ✅ Yes |
| `exists(String)` | Check file existence | `Boolean` | ✅ Yes |
| `delete(String)` | Delete file | `Boolean` | ✅ Yes |
| `isReady()` | Check if configured | `boolean` | ❌ No |

---

## 💡 **Best Practices**

### 1. **Always Check Existence Before Download**

```java
storage.exists(remotePath)
    .thenCompose(exists -> {
        if (!exists) {
            throw new StorageException("File not found");
        }
        return storage.download(remotePath, localPath);
    });
```

### 2. **Handle Errors Gracefully**

```java
storage.download(remotePath, localPath)
    .thenAccept(result -> {
        // Success
    })
    .exceptionally(error -> {
        if (error.getCause() instanceof StorageException) {
            System.err.println("Storage error: " + error.getMessage());
        }
        return null;
    });
```

### 3. **Create Parent Directories**

The download method automatically creates parent directories if needed:

```java
// This will create "downloads" directory if it doesn't exist
storage.download("file.txt", Paths.get("downloads/subfolder/file.txt"));
```

### 4. **Use Streams for Large Files**

For large files or when you don't need to save to disk:

```java
storage.downloadAsStream("large-file.zip")
    .thenAccept(inputStream -> {
        // Process stream without saving to disk
        processLargeFile(inputStream);
    });
```

---

## 🎉 **Summary**

### What Was Added

✅ **DownloadResult class** - Result object for downloads  
✅ **download()** method - Download files to filesystem  
✅ **downloadAsStream()** method - Get file as InputStream  
✅ **exists()** method - Check file existence  
✅ **delete()** method - Delete files from storage  
✅ **Two example programs** - CloudDownloaderExample & CloudStorageManagerExample  
✅ **Full test coverage** - Updated tests for new methods  

### Files Modified

- `core/src/main/java/com/clouduploader/core/StorageUploader.java` - Added download methods
- `core/src/main/java/com/clouduploader/core/DownloadResult.java` - **NEW FILE**
- `core/src/main/java/com/clouduploader/core/CloudStorageUploader.java` - Implemented download methods
- `azure-blob/src/main/java/com/clouduploader/azure/AzureBlobStorageUploader.java` - Implemented download methods
- `examples/.../CloudDownloaderExample.java` - **NEW FILE**
- `examples/.../CloudStorageManagerExample.java` - **NEW FILE**

---

## 📚 **Quick Reference**

### Upload
```java
storage.upload(Paths.get("file.txt"), "uploads/file.txt", metadata);
```

### Download
```java
storage.download("uploads/file.txt", Paths.get("file.txt"));
```

### Check Existence
```java
storage.exists("uploads/file.txt").thenAccept(exists -> ...);
```

### Delete
```java
storage.delete("uploads/file.txt").thenAccept(deleted -> ...);
```

---

Your cloud storage library is now **feature-complete** with full CRUD operations! 🚀

