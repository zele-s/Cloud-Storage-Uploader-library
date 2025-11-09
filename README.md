# Cloud Storage Uploader - Azure Blob Storage

A modular Java library for uploading files to Azure Blob Storage with a clean, extensible architecture. This branch focuses exclusively on Azure Blob Storage support.

## Features

- Unified interface for storage operations
- ServiceLoader-based provider architecture
- Asynchronous operations using CompletableFuture
- Support for both file and stream-based uploads
- Automatic content type detection
- Custom metadata support
- Comprehensive test coverage
- Error handling and retry support

## Supported Storage Provider

- **Azure Blob Storage** - Full support for Azure Blob Storage with connection string authentication

## Requirements

- Java 17 or higher
- Maven 3.x or higher
- Azure Storage Account

## Architecture

The library uses a modular architecture:

- **Core Module**: Defines interfaces and base classes
  - `StorageUploader`: Main interface for upload operations
  - `StorageConfig`: Unified configuration management
  - `StorageFactory`: Provider discovery using ServiceLoader
  - `StorageProvider`: Provider implementation interface

- **Azure Blob Module**: Azure Blob Storage implementation
  - Discovered automatically via ServiceLoader
  - Supports connection string authentication
  - Full async support with CompletableFuture

- **Examples Module**: Sample usage demonstrating the library

## Getting Started

### Building the Library

```bash
# Build all modules
mvn clean install

# Skip tests
mvn clean install -DskipTests
```

### Using in Your Project

Add the dependencies to your `pom.xml`:

```xml
<dependencies>
    <!-- Core library -->
    <dependency>
        <groupId>com.clouduploader</groupId>
        <artifactId>core</artifactId>
        <version>1.0.0</version>
    </dependency>
    
    <!-- Azure Blob Storage provider -->
    <dependency>
        <groupId>com.clouduploader</groupId>
        <artifactId>azure-blob</artifactId>
        <version>1.0.0</version>
    </dependency>
</dependencies>
```

## Usage Example

### Basic Upload

```java
import com.clouduploader.core.*;
import java.nio.file.Paths;
import java.util.Map;

// Create configuration
StorageConfig config = StorageConfig.forType("azure")
    .withProperty("connectionString", "YOUR_AZURE_CONNECTION_STRING")
    .withProperty("container", "your-container-name");

// Create uploader via ServiceLoader
StorageUploader uploader = StorageFactory.createUploader(config);

// Upload file
UploadResult result = uploader.upload(
    Paths.get("myfile.txt"),
    "destination/myfile.txt",
    Map.of("category", "documents")
).get();

System.out.println("Uploaded: " + result.getDestination());
```

### Configuration from Environment Variables

```java
import com.clouduploader.core.*;
import java.util.Map;

StorageConfig config = StorageConfig.forType("azure")
    .withProperty("connectionString", System.getenv("AZURE_STORAGE_CONNECTION_STRING"))
    .withProperty("container", System.getenv("AZURE_CONTAINER_NAME"));

StorageUploader uploader = StorageFactory.createUploader(config);
```

## Azure Blob Storage Configuration

### Required Properties

- `connectionString`: Azure Storage connection string
- `container`: Blob container name

### Connection String Format

```
DefaultEndpointsProtocol=https;AccountName=your_account;AccountKey=your_key;EndpointSuffix=core.windows.net
```

### Finding Your Connection String

1. Go to Azure Portal (https://portal.azure.com)
2. Navigate to your Storage Account
3. Go to "Access keys" under Security + networking
4. Copy the connection string from key1 or key2

## Running the Example

Set environment variables:

```bash
# Windows (PowerShell)
$env:AZURE_STORAGE_CONNECTION_STRING="your_connection_string"
$env:AZURE_CONTAINER_NAME="your_container"

# Linux/Mac
export AZURE_STORAGE_CONNECTION_STRING="your_connection_string"
export AZURE_CONTAINER_NAME="your_container"
```

Run the example:

```bash
cd examples
mvn clean package
java -jar target/examples-1.0.0-jar-with-dependencies.jar /path/to/your/file.txt
```

## Project Structure

```
cloud-storage-uploader/
├── core/                           # Core interfaces and utilities
│   └── src/main/java/
│       └── com/clouduploader/core/
│           ├── StorageUploader.java
│           ├── StorageConfig.java
│           ├── StorageFactory.java
│           ├── StorageProvider.java
│           └── ...
├── azure-blob/                     # Azure Blob Storage implementation
│   └── src/main/java/
│       └── com/clouduploader/azure/
│           ├── AzureBlobStorageUploader.java
│           └── AzureBlobStorageProvider.java
└── examples/                       # Usage examples
    └── src/main/java/
        └── com/clouduploader/examples/
            └── CloudUploaderExample.java
```

## API Reference

### StorageUploader Interface

```java
public interface StorageUploader {
    // Upload from file path
    CompletableFuture<UploadResult> upload(
        Path sourcePath,
        String destination,
        Map<String, String> metadata
    );
    
    // Upload from input stream
    CompletableFuture<UploadResult> upload(
        InputStream inputStream,
        String destination,
        Map<String, String> metadata
    );
    
    // Check if uploader is ready
    boolean isReady();
}
```

### StorageConfig

```java
StorageConfig config = StorageConfig.forType("azure")
    .withProperty("key", "value")
    .withProperties(Map.of("key1", "value1", "key2", "value2"));
```

### UploadResult

```java
public class UploadResult {
    String getDestination();    // File destination path
    String getIdentifier();     // Provider-specific identifier (e.g., blob URL)
    long getSize();            // File size in bytes
    String getContentType();   // MIME content type
}
```

## Error Handling

```java
uploader.upload(path, destination, metadata)
    .thenAccept(result -> {
        System.out.println("Success: " + result.getDestination());
    })
    .exceptionally(error -> {
        if (error.getCause() instanceof StorageException) {
            System.err.println("Storage error: " + error.getMessage());
        }
        return null;
    });
```

## Testing

```bash
# Run all tests
mvn test

# Run tests for specific module
mvn test -pl azure-blob
```

## License

This project is provided as-is for educational and commercial use.

## Contributing

Contributions are welcome! Please feel free to submit pull requests.

## Support

For issues and questions, please create an issue on GitHub.

## Branches

- **main**: Complete library with all storage providers
- **only-azure**: This branch - Azure Blob Storage only

## Version History

- 1.0.0: Initial release with Azure Blob Storage support
