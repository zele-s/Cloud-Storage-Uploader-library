package com.clouduploader.examples;

import com.clouduploader.core.CloudStorageUploader;
import com.clouduploader.core.DownloadResult;
import com.clouduploader.core.StorageException;
import com.clouduploader.core.UploadResult;
import io.github.cdimascio.dotenv.Dotenv;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

/**
 * Comprehensive example demonstrating all cloud storage operations:
 * - Upload
 * - Download
 * - Check existence
 * - Delete
 * 
 * Usage: java CloudStorageManagerExample <command> [args...]
 * 
 * Commands:
 *   upload <local-file> <remote-path>     Upload a file
 *   download <remote-path> <local-file>   Download a file
 *   exists <remote-path>                  Check if a file exists
 *   delete <remote-path>                  Delete a file
 */
public class CloudStorageManagerExample {

    public static void main(String[] args) {
        // Load environment variables
        Dotenv dotenv = Dotenv.configure()
            .directory("./")
            .ignoreIfMissing()
            .load();
        
        if (args.length < 1) {
            printUsage();
            return;
        }

        String command = args[0].toLowerCase();

        try {
            // Get configuration
            String connectionString = dotenv.get("AZURE_STORAGE_CONNECTION_STRING");
            String containerName = dotenv.get("AZURE_CONTAINER_NAME");

            if (connectionString == null || connectionString.isEmpty()) {
                System.err.println("Error: AZURE_STORAGE_CONNECTION_STRING not set");
                return;
            }
            
            if (containerName == null || containerName.isEmpty()) {
                System.err.println("Error: AZURE_CONTAINER_NAME not set");
                return;
            }

            // Create uploader
            CloudStorageUploader storage = CloudStorageUploader.builder()
                .connectionString(connectionString)
                .container(containerName)
                .build();

            if (!storage.isReady()) {
                System.err.println("Error: Cloud storage not properly configured");
                return;
            }

            // Execute command
            switch (command) {
                case "upload" -> handleUpload(storage, args);
                case "download" -> handleDownload(storage, args);
                case "exists" -> handleExists(storage, args);
                case "delete" -> handleDelete(storage, args);
                default -> {
                    System.err.println("Unknown command: " + command);
                    printUsage();
                }
            }

        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void handleUpload(CloudStorageUploader storage, String[] args) {
        if (args.length < 3) {
            System.err.println("Usage: upload <local-file> <remote-path>");
            return;
        }

        Path localFile = Paths.get(args[1]);
        String remotePath = args[2];

        System.out.println("📤 Uploading...");
        System.out.println("  From: " + localFile);
        System.out.println("  To: " + remotePath);

        Map<String, String> metadata = new HashMap<>();
        metadata.put("uploaded_by", "storage_manager");
        metadata.put("timestamp", String.valueOf(System.currentTimeMillis()));

        storage.upload(localFile, remotePath, metadata)
            .thenAccept(result -> {
                System.out.println("\n✓ Upload successful!");
                System.out.println("  Destination: " + result.getDestination());
                System.out.println("  Size: " + formatFileSize(result.getSize()));
                System.out.println("  Content Type: " + result.getContentType());
                System.out.println("  ETag: " + result.getIdentifier());
            })
            .exceptionally(throwable -> {
                System.err.println("\n✗ Upload failed: " + throwable.getMessage());
                return null;
            })
            .join();
    }

    private static void handleDownload(CloudStorageUploader storage, String[] args) {
        if (args.length < 3) {
            System.err.println("Usage: download <remote-path> <local-file>");
            return;
        }

        String remotePath = args[1];
        Path localFile = Paths.get(args[2]);

        System.out.println("📥 Downloading...");
        System.out.println("  From: " + remotePath);
        System.out.println("  To: " + localFile);

        storage.download(remotePath, localFile)
            .thenAccept(result -> {
                System.out.println("\n✓ Download successful!");
                System.out.println("  Source: " + result.getSource());
                System.out.println("  Destination: " + result.getDestination());
                System.out.println("  Size: " + formatFileSize(result.getSize()));
                System.out.println("  Content Type: " + result.getContentType());
            })
            .exceptionally(throwable -> {
                System.err.println("\n✗ Download failed: " + throwable.getMessage());
                return null;
            })
            .join();
    }

    private static void handleExists(CloudStorageUploader storage, String[] args) {
        if (args.length < 2) {
            System.err.println("Usage: exists <remote-path>");
            return;
        }

        String remotePath = args[1];

        System.out.println("🔍 Checking existence: " + remotePath);

        storage.exists(remotePath)
            .thenAccept(exists -> {
                if (exists) {
                    System.out.println("✓ File exists in cloud storage");
                } else {
                    System.out.println("✗ File does not exist in cloud storage");
                }
            })
            .exceptionally(throwable -> {
                System.err.println("✗ Error checking file: " + throwable.getMessage());
                return null;
            })
            .join();
    }

    private static void handleDelete(CloudStorageUploader storage, String[] args) {
        if (args.length < 2) {
            System.err.println("Usage: delete <remote-path>");
            return;
        }

        String remotePath = args[1];

        System.out.println("🗑️  Deleting: " + remotePath);

        storage.delete(remotePath)
            .thenAccept(deleted -> {
                if (deleted) {
                    System.out.println("✓ File deleted successfully");
                } else {
                    System.out.println("✗ File did not exist (nothing to delete)");
                }
            })
            .exceptionally(throwable -> {
                System.err.println("✗ Delete failed: " + throwable.getMessage());
                return null;
            })
            .join();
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
        System.out.println("  Cloud Storage Manager - Full Example");
        System.out.println("================================================\n");
        System.out.println("Usage:");
        System.out.println("  java -cp examples-1.0.0-jar-with-dependencies.jar \\");
        System.out.println("    com.clouduploader.examples.CloudStorageManagerExample \\");
        System.out.println("    <command> [args...]\n");
        System.out.println("Commands:");
        System.out.println("  upload <local-file> <remote-path>");
        System.out.println("      Upload a file to cloud storage");
        System.out.println();
        System.out.println("  download <remote-path> <local-file>");
        System.out.println("      Download a file from cloud storage");
        System.out.println();
        System.out.println("  exists <remote-path>");
        System.out.println("      Check if a file exists in cloud storage");
        System.out.println();
        System.out.println("  delete <remote-path>");
        System.out.println("      Delete a file from cloud storage\n");
        System.out.println("Examples:");
        System.out.println("  # Upload a file");
        System.out.println("  java -cp examples-1.0.0-jar-with-dependencies.jar \\");
        System.out.println("    com.clouduploader.examples.CloudStorageManagerExample \\");
        System.out.println("    upload test.txt uploads/test.txt");
        System.out.println();
        System.out.println("  # Download a file");
        System.out.println("  java -cp examples-1.0.0-jar-with-dependencies.jar \\");
        System.out.println("    com.clouduploader.examples.CloudStorageManagerExample \\");
        System.out.println("    download uploads/test.txt downloaded.txt");
        System.out.println();
        System.out.println("  # Check if file exists");
        System.out.println("  java -cp examples-1.0.0-jar-with-dependencies.jar \\");
        System.out.println("    com.clouduploader.examples.CloudStorageManagerExample \\");
        System.out.println("    exists uploads/test.txt");
        System.out.println();
        System.out.println("  # Delete a file");
        System.out.println("  java -cp examples-1.0.0-jar-with-dependencies.jar \\");
        System.out.println("    com.clouduploader.examples.CloudStorageManagerExample \\");
        System.out.println("    delete uploads/test.txt\n");
    }
}

