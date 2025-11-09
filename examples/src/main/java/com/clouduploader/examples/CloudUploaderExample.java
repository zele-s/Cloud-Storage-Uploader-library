package com.clouduploader.examples;

import com.clouduploader.core.StorageConfig;
import com.clouduploader.core.StorageException;
import com.clouduploader.core.StorageFactory;
import com.clouduploader.core.StorageUploader;
import com.clouduploader.core.UploadResult;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

/**
 * Example demonstrating how to use the Cloud Storage Uploader library with Azure Blob Storage.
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
            // Load configuration from environment
            Map<String, String> configMap = loadConfigFromEnv();

            // Create storage configuration using ServiceLoader approach
            StorageConfig config = StorageConfig.forType("azure")
                .withProperties(configMap);

            // Create uploader using the factory (ServiceLoader will find the Azure provider)
            StorageUploader uploader = StorageFactory.createUploader(config);

            if (!uploader.isReady()) {
                System.err.println("Azure Blob Storage uploader is not properly configured");
                System.err.println("Please ensure AZURE_STORAGE_CONNECTION_STRING and AZURE_CONTAINER_NAME are set");
                return;
            }

            System.out.println("Uploading file: " + filePath.getFileName());

            // Add custom metadata
            Map<String, String> metadata = new HashMap<>();
            metadata.put("source", "cloud-uploader-example");
            metadata.put("uploaded-by", "java-app");

            // Upload the file asynchronously
            uploader.upload(filePath, "uploads/" + filePath.getFileName(), metadata)
                .thenAccept(result -> {
                    System.out.println("\n✓ Upload successful!");
                    System.out.println("Destination: " + result.getDestination());
                    System.out.println("Size: " + result.getSize() + " bytes");
                    System.out.println("Content Type: " + result.getContentType());
                    System.out.println("Identifier: " + result.getIdentifier());
                }).exceptionally(throwable -> {
                    System.err.println("✗ Upload failed: " + throwable.getMessage());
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

    private static Map<String, String> loadConfigFromEnv() {
        Map<String, String> config = new HashMap<>();
        
        String connectionString = System.getenv("AZURE_STORAGE_CONNECTION_STRING");
        String containerName = System.getenv("AZURE_CONTAINER_NAME");
        
        if (connectionString == null || connectionString.isEmpty()) {
            System.err.println("Warning: AZURE_STORAGE_CONNECTION_STRING is not set");
        }
        
        if (containerName == null || containerName.isEmpty()) {
            System.err.println("Warning: AZURE_CONTAINER_NAME is not set");
        }
        
        config.put("connectionString", connectionString);
        config.put("container", containerName);
        
        return config;
    }

    private static void printUsage() {
        System.out.println("Cloud Storage Uploader - Azure Blob Storage Example");
        System.out.println("====================================================");
        System.out.println("\nUsage: java CloudUploaderExample <file-path>");
        System.out.println("\nRequired environment variables:");
        System.out.println("  AZURE_STORAGE_CONNECTION_STRING - Azure Storage account connection string");
        System.out.println("  AZURE_CONTAINER_NAME - Azure Blob Storage container name");
        System.out.println("\nExample:");
        System.out.println("  export AZURE_STORAGE_CONNECTION_STRING=\"DefaultEndpointsProtocol=https;...\"");
        System.out.println("  export AZURE_CONTAINER_NAME=\"my-container\"");
        System.out.println("  java -jar examples-1.0.0-jar-with-dependencies.jar /path/to/file.txt");
    }
}
