# Cloud Storage Uploader - Azure Blob Storage

A simple, easy-to-use Java library for uploading files to Azure Blob Storage. **Just add one JAR** to your project and start uploading!

## Key Features

- **Single JAR dependency** - Only need the core JAR, Azure Blob Storage is included
- **Simple API** - Easy-to-use builder pattern
- **Asynchronous operations** - Built on CompletableFuture for non-blocking uploads
- **File and Stream support** - Upload from filesystem or InputStream
- **Automatic content type detection** - Smart MIME type detection
- **Custom metadata** - Attach custom metadata to uploaded files
- **Auto-create containers** - Automatically creates container if it doesn't exist
- **🔐 File Encryption** - Built-in AES-256 encryption with CRC32 integrity verification

## Requirements

- Java 17 or higher
- Maven 3.x or higher (for building)
- Azure Storage Account

## Quick Start

### 1. Add Dependency

Add only the core dependency to your `pom.xml`:

```xml
<dependency>
    <groupId>com.clouduploader</groupId>
    <artifactId>core</artifactId>
    <version>1.0.0</version>
</dependency>
```

That's it! Azure Blob Storage support is included in the core JAR.

### 2. Use in Your Code

```java
import com.clouduploader.core.CloudStorageUploader;
import com.clouduploader.core.UploadResult;
import java.nio.file.Paths;
import java.util.Map;

// Create uploader with your Azure credentials
CloudStorageUploader uploader = CloudStorageUploader.builder()
    .connectionString("YOUR_AZURE_CONNECTION_STRING")
    .container("your-container-name")
    .build();

// Upload a file
UploadResult result = uploader.upload(
    Paths.get("myfile.txt"),
    "destination/myfile.txt",
    Map.of("category", "documents")
).get();

System.out.println("Uploaded: " + result.getDestination());
```

## Building the Library

```bash
# Build all modules
mvn clean install

# Skip tests
mvn clean install -DskipTests

# Build without tests or compilation
mvn clean install -Dmaven.test.skip=true
```

After building, you'll find:
- `core/target/core-1.0.0.jar` - The main library JAR (includes Azure Blob Storage)
- `examples/target/examples-1.0.0-jar-with-dependencies.jar` - Runnable example

## File Encryption (New!)

The library now includes a powerful encryption module for securing your files before upload:

```java
import com.clouduploader.core.*;
import java.io.File;

// Encrypt a file before uploading
FileEncryptor encryptor = new FileEncryptor();
File original = new File("confidential.pdf");
File encrypted = new File("confidential.pdf.enc");

EncryptionResult encResult = encryptor.encryptFile(original, encrypted);

// Upload the encrypted file
uploader.upload(Paths.get(encrypted.getAbsolutePath()), 
                "secure/confidential.pdf.enc", 
                Map.of()).get();

// Save encryption key and CRC for later decryption
byte[] key = encResult.getSymmetricKey();
long crc = encResult.getOriginalCrc();

// Later: Download and decrypt
File downloaded = new File("downloaded.enc");
uploader.downloadFile("secure/confidential.pdf.enc", downloaded.getAbsolutePath());

File decrypted = new File("restored.pdf");
DecryptionResult decResult = encryptor.decryptFile(downloaded, decrypted, key, crc);

if (decResult.isCrcVerified()) {
    System.out.println("✅ File decrypted and verified!");
}
```

**Encryption Features:**
- AES-256 symmetric encryption
- CRC32 integrity verification
- Secure key generation
- Support for large files with streaming I/O

📖 **See detailed documentation:**
- [Quick Start Guide](QUICK_START_ENCRYPTION.md) - 5-minute introduction
- [Full Documentation](ENCRYPTION_MODULE.md) - Complete reference
- [Feature Summary](ENCRYPTION_FEATURE_SUMMARY.md) - Implementation details

## Usage Examples

### Basic File Upload

```java
import com.clouduploader.core.CloudStorageUploader;
import java.nio.file.Paths;
import java.util.Map;

CloudStorageUploader uploader = CloudStorageUploader.builder()
    .connectionString(System.getenv("AZURE_STORAGE_CONNECTION_STRING"))
    .container("my-container")
    .build();

// Synchronous upload (blocks until complete)
uploader.upload(
    Paths.get("document.pdf"),
    "documents/document.pdf",
    Map.of("author", "John Doe", "department", "Sales")
).get();
```

### Async Upload with Callbacks

```java
uploader.upload(path, "uploads/file.txt", metadata)
    .thenAccept(result -> {
        System.out.println("Success! Size: " + result.getSize() + " bytes");
        System.out.println("ETag: " + result.getIdentifier());
    })
    .exceptionally(error -> {
        System.err.println("Upload failed: " + error.getMessage());
        return null;
    });
```

### Stream Upload

```java
try (InputStream stream = new FileInputStream("data.json")) {
    uploader.upload(
        stream,
        "api-data/response.json",
        Map.of("timestamp", String.valueOf(System.currentTimeMillis()))
    ).get();
}
```

### Using Environment Variables

```java
CloudStorageUploader uploader = CloudStorageUploader.builder()
    .connectionString(System.getenv("AZURE_STORAGE_CONNECTION_STRING"))
    .container(System.getenv("AZURE_CONTAINER_NAME"))
    .build();

if (!uploader.isReady()) {
    System.err.println("Uploader not configured properly");
    return;
}
```

## Configuration

### Azure Storage Connection String

Get your connection string from Azure Portal:
1. Go to https://portal.azure.com
2. Navigate to your Storage Account
3. Go to "Access keys" under Security + networking
4. Copy the connection string

Format:
```
DefaultEndpointsProtocol=https;AccountName=YOUR_ACCOUNT;AccountKey=YOUR_KEY;EndpointSuffix=core.windows.net
```

### Environment Variables

Set these before running your application:

**Windows (PowerShell):**
```powershell
$env:AZURE_STORAGE_CONNECTION_STRING="DefaultEndpointsProtocol=https;..."
$env:AZURE_CONTAINER_NAME="my-container"
```

**Linux/Mac:**
```bash
export AZURE_STORAGE_CONNECTION_STRING="DefaultEndpointsProtocol=https;..."
export AZURE_CONTAINER_NAME="my-container"
```

## Running the Example

```bash
# Set environment variables (see above)

# Build and run
cd examples
mvn clean package
java -jar target/examples-1.0.0-jar-with-dependencies.jar /path/to/your/file.txt
```

## API Reference

### CloudStorageUploader

Main class for file uploads.

#### Builder Methods

```java
CloudStorageUploader.builder()
    .connectionString(String)  // Azure Storage connection string (required)
    .container(String)         // Container name (required)
    .build()                   // Build the uploader
```

#### Upload Methods

```java
// Upload from file
CompletableFuture<UploadResult> upload(
    Path sourcePath,
    String destination,
    Map<String, String> metadata
)

// Upload from stream
CompletableFuture<UploadResult> upload(
    InputStream inputStream,
    String destination,
    Map<String, String> metadata
)

// Check if ready
boolean isReady()
```

### UploadResult

Result object returned after successful upload.

```java
String getDestination()    // Destination path in blob storage
String getIdentifier()     // ETag of the uploaded blob
long getSize()            // File size in bytes
String getContentType()   // MIME content type
```

## Project Structure

```
cloud-storage-uploader/
├── core/                              # Core library (includes Azure Blob Storage & Encryption)
│   ├── src/main/java/
│   │   └── com/clouduploader/core/
│   │       ├── CloudStorageUploader.java    # Main API
│   │       ├── FileEncryptor.java           # 🔐 Encryption API
│   │       ├── EncryptionResult.java        # 🔐 Encryption result
│   │       ├── DecryptionResult.java        # 🔐 Decryption result
│   │       ├── EncryptionException.java     # 🔐 Encryption errors
│   │       ├── UploadResult.java
│   │       ├── StorageException.java
│   │       └── MimeTypeUtil.java
│   └── pom.xml
├── examples/                          # Usage examples
│   ├── src/main/java/
│   │   └── com/clouduploader/examples/
│   │       ├── CloudUploaderExample.java
│   │       └── FileEncryptionExample.java   # 🔐 Encryption examples
│   └── pom.xml
├── pom.xml                            # Parent POM
├── README.md
├── ENCRYPTION_MODULE.md               # 🔐 Encryption documentation
├── ENCRYPTION_FEATURE_SUMMARY.md      # 🔐 Implementation summary
└── QUICK_START_ENCRYPTION.md          # 🔐 Quick start guide
```

## Error Handling

The library throws `StorageException` for storage-related errors:

```java
try {
    uploader.upload(path, destination, metadata).get();
} catch (ExecutionException e) {
    if (e.getCause() instanceof StorageException) {
        StorageException se = (StorageException) e.getCause();
        System.err.println("Storage error: " + se.getMessage());
    }
}
```

For async operations:

```java
uploader.upload(path, destination, metadata)
    .exceptionally(error -> {
        if (error.getCause() instanceof StorageException) {
            // Handle storage-specific error
        }
        return null;
    });
```

## Content Type Detection

The library automatically detects content types using:
1. Java's `Files.probeContentType()` (system-based detection)
2. Extension-based fallback for common file types
3. Default to `application/octet-stream` if unknown

Supported extensions include: txt, pdf, jpg, png, gif, mp4, zip, json, xml, and many more.

## Container Management

- Containers are automatically created if they don't exist
- Uses the container name specified in the builder
- All uploads go to the same container

## Testing

```bash
# Run all tests
mvn test

# Run tests for core module only
mvn test -pl core

# Run specific test
mvn test -Dtest=CloudStorageUploaderTest
```

## Deployment

To deploy in your application:

1. Build the library: `mvn clean install`
2. The JAR will be in your local Maven repository (~/.m2/repository)
3. Add the dependency to your application's pom.xml
4. Use the `CloudStorageUploader` class

For production deployment, consider:
- Publishing to a private Maven repository
- Using dependency management in parent POM
- Setting appropriate timeout values for large files

## Architecture

**Simple and Straightforward:**
- **Core Module** - Contains everything you need including Azure Blob Storage implementation
- **Examples Module** - Demonstrates usage patterns

**Benefits:**
- ✅ Only one JAR to include
- ✅ No complex ServiceLoader or plugin architecture
- ✅ Simple, direct API
- ✅ Easy to understand and debug

## Branches

- **main**: Complete library with all storage providers
- **only-azure**: This branch - Simplified Azure-only version with single JAR

## Version History

- **1.0.0** - Initial release with integrated Azure Blob Storage support

## FAQ

**Q: Do I need to include azure-blob-storage SDK separately?**  
A: No, it's included in the core JAR.

**Q: Can I upload large files?**  
A: Yes, the library supports files of any size supported by Azure Blob Storage.

**Q: Is it thread-safe?**  
A: Yes, `CloudStorageUploader` instances are thread-safe and can be reused.

**Q: Can I use this in Spring Boot?**  
A: Yes! Create a `@Bean` with your configuration and inject it where needed.

**Q: How secure is the encryption?**  
A: The library uses AES-256 (industry standard) with CBC mode and secure random IVs. However, you must manage encryption keys securely.

**Q: Where should I store encryption keys?**  
A: Never store keys in plain text. Use a Key Management Service (KMS), Hardware Security Module (HSM), or secure vault in production.

## License

This project is provided as-is for educational and commercial use.

## Support

For issues and questions:
- Create an issue on GitHub
- Check existing issues for solutions
- Review the examples in the `examples/` directory

## Contributing

Contributions are welcome! Please:
1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Submit a pull request

## Repository

GitHub: https://github.com/zele-s/Cloud-Storage-Uploader-library
