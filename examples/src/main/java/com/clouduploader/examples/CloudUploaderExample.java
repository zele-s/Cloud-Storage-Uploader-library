package com.clouduploader.examples;

import com.clouduploader.core.CloudStorageUploader;
import com.clouduploader.core.StorageException;
import com.clouduploader.core.UploadResult;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

/**
 * Example demonstrating how to use the Cloud Storage Uploader library.
 * 
 * Usage: java CloudUploaderExample <file-path>
 * 
 * Required environment variables:
 * - AZURE_STORAGE_CONNECTION_STRING: Azure Storage connection string
 * - AZURE_CONTAINER_NAME: Azure Blob container name
 */
public class CloudUploaderExample {

    public static void main(String[] args) {
        if (args.length < 1) {
            printUsage();
            return;
        }

        Path filePath = Paths.get(args[0]);

        try {
            // Get configuration from environment variables
            String connectionString = System.getenv("AZURE_STORAGE_CONNECTION_STRING");
            String containerName = System.getenv("AZURE_CONTAINER_NAME");

            // Validate configuration
            if (connectionString == null || connectionString.isEmpty()) {
                System.err.println("Error: AZURE_STORAGE_CONNECTION_STRING environment variable is not set");
                printUsage();
                return;
            }
            
            if (containerName == null || containerName.isEmpty()) {
                System.err.println("Error: AZURE_CONTAINER_NAME environment variable is not set");
                printUsage();
                return;
            }

            // Create the uploader - only need the core JAR!
            CloudStorageUploader uploader = CloudStorageUploader.builder()
                .connectionString(connectionString)
                .container(containerName)
                .build();

            // Verify uploader is ready
            if (!uploader.isReady()) {
                System.err.println("Error: Cloud Storage uploader is not properly configured");
                return;
            }

            System.out.println("Uploading file: " + filePath.getFileName());
            System.out.println("To container: " + containerName);

            // Add custom metadata
            Map<String, String> metadata = new HashMap<>();
            metadata.put("source", "cloud-uploader-example");
            metadata.put("uploaded-by", "java-app");
            metadata.put("filename", filePath.getFileName().toString());

            // Upload the file asynchronously
            uploader.upload(filePath, "uploads/" + filePath.getFileName(), metadata)
                .thenAccept(result -> {
                    System.out.println("\n✓ Upload successful!");
                    System.out.println("  Destination: " + result.getDestination());
                    System.out.println("  Size: " + formatFileSize(result.getSize()));
                    System.out.println("  Content Type: " + result.getContentType());
                    System.out.println("  ETag: " + result.getIdentifier());
                }).exceptionally(throwable -> {
                    System.err.println("\n✗ Upload failed: " + throwable.getMessage());
                    throwable.printStackTrace();
                    return null;
                }).join(); // Wait for completion

        } catch (StorageException e) {
            System.err.println("Storage error: " + e.getMessage());
            e.printStackTrace();
        } catch (Exception e) {
            System.err.println("Unexpected error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static String formatFileSize(long size) {
        if (size < 1024) {
            return size + " bytes";
        } else if (size < 1024 * 1024) {
            return String.format("%.2f KB", size / 1024.0);
        } else if (size < 1024 * 1024 * 1024) {
            return String.format("%.2f MB", size / (1024.0 * 1024));
        } else {
            return String.format("%.2f GB", size / (1024.0 * 1024 * 1024));
        }
    }

    private static void printUsage() {
        System.out.println("\n================================================");
        System.out.println("  Cloud Storage Uploader - Azure Example");
        System.out.println("================================================\n");
        System.out.println("Usage:");
        System.out.println("  java -jar examples-1.0.0-jar-with-dependencies.jar <file-path>\n");
        System.out.println("Required environment variables:");
        System.out.println("  AZURE_STORAGE_CONNECTION_STRING");
        System.out.println("    Azure Storage account connection string");
        System.out.println("    Format: DefaultEndpointsProtocol=https;AccountName=...;AccountKey=...;\n");
        System.out.println("  AZURE_CONTAINER_NAME");
        System.out.println("    Azure Blob Storage container name\n");
        System.out.println("Example:");
        System.out.println("  Windows (PowerShell):");
        System.out.println("    $env:AZURE_STORAGE_CONNECTION_STRING=\"DefaultEndpointsProtocol=https;...\"");
        System.out.println("    $env:AZURE_CONTAINER_NAME=\"my-container\"");
        System.out.println("    java -jar examples-1.0.0-jar-with-dependencies.jar C:\\path\\to\\file.txt\n");
        System.out.println("  Linux/Mac:");
        System.out.println("    export AZURE_STORAGE_CONNECTION_STRING=\"DefaultEndpointsProtocol=https;...\"");
        System.out.println("    export AZURE_CONTAINER_NAME=\"my-container\"");
        System.out.println("    java -jar examples-1.0.0-jar-with-dependencies.jar /path/to/file.txt\n");
    }
}
