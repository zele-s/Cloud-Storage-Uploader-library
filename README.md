# Cloud Storage Uploader

A modular Java library for uploading files to various storage services with a unified interface. The library provides a consistent API across different storage providers while allowing selective dependency inclusion and provider-agnostic configuration.

## Features

- Unified interface for all storage providers
- Provider-agnostic configuration system
- ServiceLoader-based provider discovery
- Local file system support
- Kubernetes volume mount support
- Asynchronous operations using CompletableFuture
- Support for both file and stream-based uploads
- Automatic content type detection
- Custom metadata support
- Modular architecture for selective dependency inclusion
- Comprehensive test coverage
- Error handling and retry support

## Supported Storage Providers

- Local File System
- Kubernetes Volume Mounts
- AWS S3
- Azure Blob Storage
- Google Cloud Storage
- Google Drive
- Dropbox
- Box
- SharePoint
- FTP

## Requirements

- Java 17 or higher
- Maven 3.x or higher

## Architecture

The library uses a modular architecture with provider-agnostic configuration:

- Core Module:
  - `StorageUploader`: Main interface for upload operations
  - `StorageConfig`: Unified configuration management
  - `StorageFactory`: Provider discovery and instantiation
  - `StorageProvider`: Provider implementation interface

- Provider Modules:
  - Each provider is in a separate module
  - Providers are discovered using Java's ServiceLoader
  - Dependencies are isolated per provider
  - No provider-specific code in core or example modules

## Getting Started

### Prerequisites

- Java 17 or higher
- Maven 3.6 or higher

### Installation

Add the core dependency to your project's `pom.xml`:

```xml
<dependency>
    <groupId>com.clouduploader</groupId>
    <artifactId>core</artifactId>
    <version>1.0.0</version>
</dependency>
```

Then add only the provider modules you need:

```xml
<!-- Local Storage -->
<dependency>
    <groupId>com.clouduploader</groupId>
    <artifactId>local</artifactId>
    <version>1.0.0</version>
</dependency>

<!-- AWS S3 -->
<dependency>
    <groupId>com.clouduploader</groupId>
    <artifactId>aws-s3</artifactId>
    <version>1.0.0</version>
</dependency>

<!-- Add other providers as needed -->
```

## Basic Usage

```java
// Create provider-agnostic configuration
StorageConfig config = StorageConfig.forType("local")
    .withProperty("basePath", "/path/to/storage")
    .withProperty("createDirectories", "true");

// Create uploader using factory
StorageUploader uploader = StorageFactory.createUploader(config);

// Upload a file
Path sourcePath = Paths.get("path/to/file.txt");
Map<String, String> metadata = Map.of(
    "uploaded-by", "example-app",
    "timestamp", String.valueOf(System.currentTimeMillis())
);

// Perform upload
CompletableFuture<UploadResult> future = uploader.upload(sourcePath, "destination.txt", metadata);

// Handle the result
future.thenAccept(result -> {
    System.out.println("File uploaded successfully");
    System.out.println("Destination: " + result.getDestination());
    System.out.println("Size: " + result.getSize());
    System.out.println("Content Type: " + result.getContentType());
    System.out.println("Identifier: " + result.getIdentifier());
}).exceptionally(throwable -> {
    System.err.println("Upload failed: " + throwable.getMessage());
    return null;
});

## Provider Configuration

All providers are configured using the `StorageConfig` class, eliminating the need for provider-specific code in your application.

### Local File System

```java
// Basic local storage
StorageConfig config = StorageConfig.forType("local")
    .withProperty("basePath", "/path/to/storage")
    .withProperty("createDirectories", "true");

// With custom permissions (POSIX systems)
StorageConfig config = StorageConfig.forType("local")
    .withProperty("basePath", "/path/to/storage")
    .withProperty("permissions", "rw-r--r--")
    .withProperty("createDirectories", "true");

StorageUploader uploader = StorageFactory.createUploader(config);
```

### Kubernetes Volume Mount

```java
StorageConfig config = StorageConfig.forType("mount")
    .withProperty("basePath", "/mnt/data")
    .withProperty("subPath", "uploads");

StorageUploader uploader = StorageFactory.createUploader(config);
```

### AWS S3

```java
StorageConfig config = StorageConfig.forType("s3")
    .withProperty("bucket", "my-bucket")
    .withProperty("region", "us-east-1");

StorageUploader uploader = StorageFactory.createUploader(config);
```

### Azure Blob Storage

```java
StorageConfig config = StorageConfig.forType("azure")
    .withProperty("connectionString", "your-connection-string")
    .withProperty("container", "my-container");

StorageUploader uploader = StorageFactory.createUploader(config);
```

### Google Cloud Storage

The Google Cloud Storage implementation uses the Google Cloud Storage client library.

```java
import com.clouduploader.gcp.GCPStorageUploader;
import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageOptions;

// Create GCP client
Storage storage = StorageOptions.getDefaultInstance().getService();

// Create uploader
StorageUploader uploader = GCPStorageUploader.builder()
    .storage(storage)
    .bucket("my-bucket")
    .build();
```

### Google Drive

The Google Drive implementation uses the Google Drive API v3.

```java
import com.clouduploader.googledrive.GoogleDriveUploader;
import com.google.api.services.drive.Drive;

// Create Google Drive client
Drive driveService = // configure using Google Drive API

// Create uploader
StorageUploader uploader = GoogleDriveUploader.builder()
    .driveService(driveService)
    .parentFolder("optional-folder-id") // Optional
    .build();
```

### Dropbox

The Dropbox implementation uses the Dropbox Core SDK.

```java
import com.clouduploader.dropbox.DropboxStorageUploader;
import com.dropbox.core.v2.DbxClientV2;

// Create Dropbox client
DbxClientV2 client = // configure using Dropbox SDK

// Create uploader
StorageUploader uploader = DropboxStorageUploader.builder()
    .client(client)
    .basePath("/optional/base/path") // Optional
    .build();
```

### Box

The Box implementation uses the Box Java SDK.

```java
import com.clouduploader.box.BoxStorageUploader;
import com.box.sdk.BoxAPIConnection;

// Create Box client
BoxAPIConnection api = new BoxAPIConnection("your-access-token");

// Create uploader
StorageUploader uploader = BoxStorageUploader.builder()
    .api(api)
    .folderId("optional-folder-id") // Optional
    .build();
```

### SharePoint

The SharePoint implementation uses the Microsoft Graph API.

```java
import com.clouduploader.sharepoint.SharePointStorageUploader;
import com.microsoft.graph.requests.GraphServiceClient;

// Create Graph client
GraphServiceClient graphClient = // configure using Microsoft Graph SDK

// Create uploader
StorageUploader uploader = SharePointStorageUploader.builder()
    .graphClient(graphClient)
    .siteId("your-site-id")
    .driveId("your-drive-id")
    .parentFolder("optional-folder-id") // Optional
    .build();
```

### FTP

The FTP implementation uses Apache Commons Net.

```java
import com.clouduploader.ftp.FTPStorageUploader;

// Create uploader
StorageUploader uploader = FTPStorageUploader.builder()
    .host("ftp.example.com")
    .port(21) // Optional, default is 21
    .username("username")
    .password("password")
    .basePath("/optional/base/path") // Optional
    .build();
```

## Kubernetes Deployment

The library can be easily deployed in Kubernetes using ConfigMaps for configuration:

```yaml
apiVersion: v1
kind: ConfigMap
metadata:
  name: storage-config
data:
  # Local storage configuration
  STORAGE_TYPE: "local"
  STORAGE_PATH: "/data/storage"
  STORAGE_PERMISSIONS: "rw-r--r--"
  STORAGE_CREATE_DIRS: "true"

  # Or mounted volume configuration
  # STORAGE_TYPE: "mount"
  # MOUNT_PATH: "/mnt/data"
  # MOUNT_SUBPATH: "uploads"

  # Or cloud provider configuration
  # STORAGE_TYPE: "s3"
  # AWS_BUCKET_NAME: "my-bucket"
  # AWS_REGION: "us-east-1"
```

Example deployment:

```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: my-app
spec:
  template:
    spec:
      containers:
      - name: my-app
        envFrom:
        - configMapRef:
            name: storage-config
        volumeMounts:
        - name: storage-volume
          mountPath: /data/storage
      volumes:
      - name: storage-volume
        persistentVolumeClaim:
          claimName: storage-pvc
```

## Advanced Usage

### Custom Metadata

```java
Map<String, String> metadata = new HashMap<>();
metadata.put("contentLanguage", "en-US");
metadata.put("classification", "confidential");
metadata.put("uploaded-by", "my-app");
metadata.put("timestamp", String.valueOf(System.currentTimeMillis()));

StorageConfig config = StorageConfig.forType("local")
    .withProperty("basePath", "/data/storage");
StorageUploader uploader = StorageFactory.createUploader(config);

uploader.upload(sourcePath, "destination/file.txt", metadata)
    .thenAccept(result -> System.out.println("Uploaded with metadata"));
```

### Stream Upload

```java
InputStream inputStream = // your input stream
StorageConfig config = StorageConfig.forType("mount")
    .withProperty("basePath", "/mnt/data");
StorageUploader uploader = StorageFactory.createUploader(config);

uploader.upload(inputStream, "destination/file.txt")
    .thenAccept(result -> System.out.println("Stream uploaded"));
```

### Error Handling

```java
StorageConfig config = StorageConfig.forType("local")
    .withProperty("basePath", "/data/storage");
StorageUploader uploader = StorageFactory.createUploader(config);

uploader.upload(sourcePath, "destination/file.txt")
    .thenAccept(result -> {
        System.out.println("Upload successful");
    })
    .exceptionally(throwable -> {
        if (throwable.getCause() instanceof StorageException) {
            StorageException se = (StorageException) throwable.getCause();
            System.err.println("Storage error: " + se.getMessage());
        } else {
            System.err.println("Unexpected error: " + throwable.getMessage());
        }
        return null;
    });
```

## Building from Source

```bash
mvn clean install
```

## Running Tests

```bash
mvn test
```

## Contributing

Contributions are welcome! Please feel free to submit a Pull Request.

## License

This project is licensed under the MIT License - see the LICENSE file for details.