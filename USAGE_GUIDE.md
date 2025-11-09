# Step-by-Step Guide: Using Cloud Storage Uploader Library

This guide will walk you through using the Cloud Storage Uploader library from start to finish.

---

## Table of Contents

1. [Prerequisites](#step-1-prerequisites)
2. [Building the Library](#step-2-building-the-library)
3. [Adding to Your Project](#step-3-adding-to-your-project)
4. [Getting Azure Credentials](#step-4-getting-azure-credentials)
5. [Basic Usage](#step-5-basic-usage)
6. [Advanced Usage](#step-6-advanced-usage)
7. [Running the Example](#step-7-running-the-example)

---

## Step 1: Prerequisites

Before you start, make sure you have:

### Required Software
- ✅ **Java 17 or higher** - [Download](https://adoptium.net/)
- ✅ **Maven 3.x or higher** - [Download](https://maven.apache.org/download.cgi)
- ✅ **Azure Storage Account** - [Create one](https://portal.azure.com)

### Verify Installation

```bash
# Check Java version
java -version
# Should show: openjdk version "17.0.x" or higher

# Check Maven version
mvn -version
# Should show: Apache Maven 3.x.x or higher
```

---

## Step 2: Building the Library

### 2.1. Clone or Navigate to the Project

```bash
cd E:\cursorAi\Sarvesh_Task\fileupload
```

### 2.2. Build the Library

```bash
# Build everything (recommended)
mvn clean install -DskipTests
```

**What happens:**
- ✅ Compiles all Java code
- ✅ Creates JAR files
- ✅ Installs to local Maven repository (`~/.m2/repository`)

**Output locations:**
- Core library: `core/target/core-1.0.0.jar`
- Example app: `examples/target/examples-1.0.0-jar-with-dependencies.jar`

### 2.3. Verify Build Success

You should see:
```
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
[INFO] Total time:  XX.XXX s
```

---

## Step 3: Adding to Your Project

### Option A: Using in Another Maven Project

**3.1. Add dependency to your project's `pom.xml`:**

```xml
<dependencies>
    <!-- Cloud Storage Uploader - Only one JAR needed! -->
    <dependency>
        <groupId>com.clouduploader</groupId>
        <artifactId>core</artifactId>
        <version>1.0.0</version>
    </dependency>
</dependencies>
```

**3.2. That's it!** The core JAR includes everything, including Azure Blob Storage SDK.

### Option B: Using JAR File Directly

**3.1. Copy the JAR to your project:**

```bash
# Copy from build directory
cp core/target/core-1.0.0.jar /path/to/your/project/lib/
```

**3.2. Add to classpath when running:**

```bash
java -cp "core-1.0.0.jar:your-app.jar" com.yourcompany.YourApp
```

---

## Step 4: Getting Azure Credentials

### 4.1. Log into Azure Portal

Go to: https://portal.azure.com

### 4.2. Create or Navigate to Storage Account

1. Search for "Storage accounts" in the top search bar
2. Click on your storage account (or create a new one)

### 4.3. Get Connection String

1. In the left menu, click **"Access keys"** (under Security + networking)
2. Click **"Show"** next to key1
3. Copy the **"Connection string"** value

It looks like:
```
DefaultEndpointsProtocol=https;AccountName=mystorageaccount;AccountKey=abc123...;EndpointSuffix=core.windows.net
```

### 4.4. Create a Container (Optional)

1. In the left menu, click **"Containers"** (under Data storage)
2. Click **"+ Container"** at the top
3. Enter a name (e.g., "uploads")
4. Click **"Create"**

**Note:** The library can auto-create containers, but it's good practice to create them manually.

---

## Step 5: Basic Usage

### 5.1. Create a Simple Java Application

**File: `MyUploader.java`**

```java
import com.clouduploader.core.CloudStorageUploader;
import com.clouduploader.core.UploadResult;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

public class MyUploader {
    public static void main(String[] args) {
        // Step 1: Set your credentials (replace with your actual values)
        String connectionString = "DefaultEndpointsProtocol=https;AccountName=...";
        String containerName = "uploads";
        
        // Step 2: Create the uploader
        CloudStorageUploader uploader = CloudStorageUploader.builder()
            .connectionString(connectionString)
            .container(containerName)
            .build();
        
        // Step 3: Check if uploader is ready
        if (!uploader.isReady()) {
            System.err.println("Uploader is not configured properly!");
            return;
        }
        
        // Step 4: Upload a file
        try {
            // Optional: Add metadata
            Map<String, String> metadata = new HashMap<>();
            metadata.put("author", "John Doe");
            metadata.put("department", "IT");
            
            // Upload and wait for result
            UploadResult result = uploader.upload(
                Paths.get("test.txt"),           // Local file path
                "documents/test.txt",            // Destination in Azure
                metadata                         // Metadata (can be null)
            ).get(); // .get() waits for upload to complete
            
            // Step 5: Check result
            System.out.println("✓ Upload successful!");
            System.out.println("Destination: " + result.getDestination());
            System.out.println("Size: " + result.getSize() + " bytes");
            System.out.println("Content-Type: " + result.getContentType());
            
        } catch (Exception e) {
            System.err.println("✗ Upload failed: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
```

### 5.2. Compile and Run

```bash
# Compile (assuming core JAR is in lib folder)
javac -cp "lib/core-1.0.0.jar" MyUploader.java

# Run
java -cp "lib/core-1.0.0.jar:." MyUploader
```

---

## Step 6: Advanced Usage

### 6.1. Using Environment Variables (Recommended for Production)

**Set environment variables:**

```bash
# Windows (PowerShell)
$env:AZURE_STORAGE_CONNECTION_STRING="DefaultEndpointsProtocol=https;..."
$env:AZURE_CONTAINER_NAME="uploads"

# Linux/Mac
export AZURE_STORAGE_CONNECTION_STRING="DefaultEndpointsProtocol=https;..."
export AZURE_CONTAINER_NAME="uploads"
```

**Use in code:**

```java
CloudStorageUploader uploader = CloudStorageUploader.builder()
    .connectionString(System.getenv("AZURE_STORAGE_CONNECTION_STRING"))
    .container(System.getenv("AZURE_CONTAINER_NAME"))
    .build();
```

### 6.2. Async Upload (Non-Blocking)

```java
// Upload without blocking
uploader.upload(Paths.get("large-file.zip"), "files/large-file.zip", null)
    .thenAccept(result -> {
        // This runs when upload completes
        System.out.println("Upload finished: " + result.getDestination());
    })
    .exceptionally(error -> {
        // This runs if upload fails
        System.err.println("Upload failed: " + error.getMessage());
        return null;
    });

// Your code continues running while file uploads in background
System.out.println("Upload started in background...");
```

### 6.3. Upload from InputStream

```java
import java.io.FileInputStream;
import java.io.InputStream;

try (InputStream stream = new FileInputStream("data.json")) {
    UploadResult result = uploader.upload(
        stream,
        "api-data/response.json",
        Map.of("source", "api", "timestamp", "2024-01-01")
    ).get();
    
    System.out.println("Stream uploaded: " + result.getIdentifier());
}
```

### 6.4. Upload Multiple Files

```java
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;

// Get all files in a directory
List<Path> files = Files.list(Paths.get("./documents"))
    .filter(Files::isRegularFile)
    .toList();

// Upload all files asynchronously
List<CompletableFuture<UploadResult>> uploads = files.stream()
    .map(file -> uploader.upload(
        file,
        "backup/" + file.getFileName(),
        null
    ))
    .toList();

// Wait for all uploads to complete
CompletableFuture.allOf(uploads.toArray(new CompletableFuture[0]))
    .thenRun(() -> System.out.println("All files uploaded!"))
    .join();
```

### 6.5. Error Handling

```java
import com.clouduploader.core.StorageException;
import java.util.concurrent.ExecutionException;

try {
    UploadResult result = uploader.upload(path, destination, metadata).get();
    System.out.println("Success!");
    
} catch (ExecutionException e) {
    // Check if it's a storage-specific error
    if (e.getCause() instanceof StorageException) {
        StorageException se = (StorageException) e.getCause();
        System.err.println("Storage error: " + se.getMessage());
        // Handle storage-specific issues (auth, network, etc.)
    } else {
        System.err.println("Unexpected error: " + e.getMessage());
    }
    
} catch (InterruptedException e) {
    System.err.println("Upload was interrupted");
    Thread.currentThread().interrupt();
}
```

---

## Step 7: Running the Example

### 7.1. Set Environment Variables

```bash
# Windows (PowerShell)
$env:AZURE_STORAGE_CONNECTION_STRING="your_connection_string"
$env:AZURE_CONTAINER_NAME="your_container"

# Linux/Mac
export AZURE_STORAGE_CONNECTION_STRING="your_connection_string"
export AZURE_CONTAINER_NAME="your_container"
```

### 7.2. Create a Test File

```bash
# Windows
echo "Hello, Azure!" > test.txt

# Linux/Mac
echo "Hello, Azure!" > test.txt
```

### 7.3. Run the Example

```bash
# Navigate to examples directory
cd examples

# Run the example
java -jar target/examples-1.0.0-jar-with-dependencies.jar test.txt
```

### 7.4. Expected Output

```
Uploading file: test.txt
To container: your_container

✓ Upload successful!
  Destination: uploads/test.txt
  Size: 14 bytes
  Content Type: text/plain
  ETag: "0x8DC123456789ABC"
```

### 7.5. Verify in Azure Portal

1. Go to https://portal.azure.com
2. Navigate to your Storage Account
3. Click **"Containers"**
4. Click on your container name
5. You should see `uploads/test.txt` listed!

---

## Common Use Cases

### Use Case 1: Simple File Backup

```java
// Backup a file daily
CloudStorageUploader uploader = CloudStorageUploader.builder()
    .connectionString(System.getenv("AZURE_STORAGE_CONNECTION_STRING"))
    .container("backups")
    .build();

String date = LocalDate.now().toString();
uploader.upload(
    Paths.get("database.backup"),
    "daily-backups/" + date + "/database.backup",
    Map.of("backup-date", date, "type", "full")
).get();
```

### Use Case 2: User File Upload (Web App)

```java
// Handle user-uploaded file from a web form
@PostMapping("/upload")
public ResponseEntity<String> handleFileUpload(@RequestParam("file") MultipartFile file) {
    try {
        // Save temporarily
        Path tempFile = Files.createTempFile("upload-", file.getOriginalFilename());
        file.transferTo(tempFile.toFile());
        
        // Upload to Azure
        UploadResult result = uploader.upload(
            tempFile,
            "user-uploads/" + UUID.randomUUID() + "/" + file.getOriginalFilename(),
            Map.of("original-name", file.getOriginalFilename(), 
                   "uploader", getCurrentUser())
        ).get();
        
        // Clean up temp file
        Files.delete(tempFile);
        
        return ResponseEntity.ok("File uploaded: " + result.getIdentifier());
        
    } catch (Exception e) {
        return ResponseEntity.status(500).body("Upload failed: " + e.getMessage());
    }
}
```

### Use Case 3: Log File Archival

```java
// Archive old log files
Files.list(Paths.get("/var/log/myapp"))
    .filter(path -> path.toString().endsWith(".log.gz"))
    .filter(path -> isOlderThan7Days(path))
    .forEach(logFile -> {
        uploader.upload(
            logFile,
            "logs/" + LocalDate.now().getYear() + "/" + logFile.getFileName(),
            Map.of("archived-date", Instant.now().toString())
        ).thenAccept(result -> {
            // Delete local file after successful upload
            Files.delete(logFile);
            System.out.println("Archived: " + logFile.getFileName());
        });
    });
```

---

## Troubleshooting

### Problem: "BUILD FAILURE - Compilation error"

**Solution:** Make sure you have Java 17 or higher:
```bash
java -version
```

### Problem: "Connection string is invalid"

**Solution:** Check your connection string format. It should start with:
```
DefaultEndpointsProtocol=https;AccountName=...
```

### Problem: "Container not found"

**Solution:** The library auto-creates containers, but check:
1. Your connection string has write permissions
2. Container name is lowercase and valid (no special characters)

### Problem: "ClassNotFoundException: com.clouduploader.core.CloudStorageUploader"

**Solution:** Make sure the JAR is in your classpath:
```bash
java -cp "core-1.0.0.jar:your-app.jar" YourMainClass
```

### Problem: Upload succeeds but file not visible in portal

**Solution:** 
1. Wait a few seconds and refresh
2. Check you're looking at the correct container
3. Check the destination path you specified

---

## Quick Reference Card

### Minimum Code to Upload

```java
import com.clouduploader.core.CloudStorageUploader;
import java.nio.file.Paths;

CloudStorageUploader uploader = CloudStorageUploader.builder()
    .connectionString("YOUR_CONNECTION_STRING")
    .container("YOUR_CONTAINER")
    .build();

uploader.upload(Paths.get("file.txt"), "file.txt", null).get();
```

### Key Methods

| Method | Description |
|--------|-------------|
| `.builder()` | Start building an uploader |
| `.connectionString(String)` | Set Azure connection string |
| `.container(String)` | Set container name |
| `.build()` | Create the uploader |
| `.upload(Path, String, Map)` | Upload a file |
| `.upload(InputStream, String, Map)` | Upload from stream |
| `.isReady()` | Check if configured |
| `.get()` | Wait for async operation |

### Environment Variables

| Variable | Purpose |
|----------|---------|
| `AZURE_STORAGE_CONNECTION_STRING` | Azure Storage connection string |
| `AZURE_CONTAINER_NAME` | Container name |

---

## Next Steps

1. ✅ **Try the basic example** (Step 7)
2. ✅ **Integrate into your project** (Step 3)
3. ✅ **Explore advanced features** (Step 6)
4. ✅ **Read the API documentation** in `README.md`

---

## Support

- 📖 **Documentation**: See `README.md` in project root
- 💻 **Source Code**: Browse the `core/src/main/java/` directory
- 🐛 **Issues**: Create an issue on GitHub
- 📧 **Questions**: Check existing issues first

---

**Congratulations! You now know how to use the Cloud Storage Uploader library!** 🎉

