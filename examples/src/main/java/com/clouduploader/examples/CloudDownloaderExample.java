package com.clouduploader.examples;

import com.clouduploader.core.CloudStorageUploader;
import com.clouduploader.core.DecryptionResult;
import com.clouduploader.core.DownloadResult;
import com.clouduploader.core.EncryptionException;
import com.clouduploader.core.FileEncryptor;
import com.clouduploader.core.StorageException;
import io.github.cdimascio.dotenv.Dotenv;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;

/**
 * Example demonstrating how to download files from Azure Blob Storage.
 * Supports downloading encrypted files and decrypting them.
 * 
 * Usage: 
 *   Standard: java CloudDownloaderExample <remote-path> <local-destination>
 *   Decrypt:  java CloudDownloaderExample <remote-path> <local-destination> --decrypt <encryption-key-base64> <expected-crc>
 * 
 * Required environment variables:
 * - AZURE_STORAGE_CONNECTION_STRING: Azure Storage connection string
 * - AZURE_CONTAINER_NAME: Azure Blob container name
 */
public class CloudDownloaderExample {

    public static void main(String[] args) {
        // Load environment variables from .env file
        Dotenv dotenv = Dotenv.configure()
            .directory("./")
            .ignoreIfMissing()
            .load();
        
        if (args.length < 2) {
            printUsage();
            return;
        }

        String remotePath = args[0];
        Path localDestination = Paths.get(args[1]);
        
        // Check for decryption mode
        boolean decrypt = false;
        String encryptionKeyBase64 = null;
        Long expectedCrc = null;
        
        if (args.length >= 5 && args[2].equalsIgnoreCase("--decrypt")) {
            decrypt = true;
            encryptionKeyBase64 = args[3];
            try {
                expectedCrc = Long.parseLong(args[4]);
            } catch (NumberFormatException e) {
                System.err.println("Error: Invalid CRC value. Must be a number.");
                printUsage();
                return;
            }
        }

        try {
            // Get configuration from environment variables
            String connectionString = dotenv.get("AZURE_STORAGE_CONNECTION_STRING");
            String containerName = dotenv.get("AZURE_CONTAINER_NAME");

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

            // Create the uploader
            CloudStorageUploader uploader = CloudStorageUploader.builder()
                .connectionString(connectionString)
                .container(containerName)
                .build();

            // Verify uploader is ready
            if (!uploader.isReady()) {
                System.err.println("Error: Cloud Storage uploader is not properly configured");
                return;
            }

            if (decrypt) {
                System.out.println("\n🔐 SECURE MODE: Download and decrypt file");
                performSecureDownload(uploader, remotePath, localDestination, encryptionKeyBase64, expectedCrc);
            } else {
                System.out.println("\n📥 STANDARD MODE: Download without decryption");
                performStandardDownload(uploader, remotePath, localDestination);
            }

        } catch (StorageException e) {
            System.err.println("Storage error: " + e.getMessage());
            e.printStackTrace();
        } catch (Exception e) {
            System.err.println("Unexpected error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Performs standard download without decryption.
     */
    private static void performStandardDownload(CloudStorageUploader uploader, String remotePath, Path localDestination) {
        // Check if file exists before downloading
        System.out.println("Checking if file exists: " + remotePath);
        uploader.exists(remotePath)
            .thenAccept(exists -> {
                if (!exists) {
                    System.err.println("✗ File not found in cloud storage: " + remotePath);
                    return;
                }

                System.out.println("✓ File exists, starting download...");
                System.out.println("From: " + remotePath);
                System.out.println("To: " + localDestination);
                System.out.println();

                // Download the file
                uploader.download(remotePath, localDestination)
                    .thenAccept(result -> {
                        System.out.println("✓ Download successful!");
                        System.out.println("  Source: " + result.getSource());
                        System.out.println("  Destination: " + result.getDestination());
                        System.out.println("  Size: " + formatFileSize(result.getSize()));
                        System.out.println("  Content Type: " + result.getContentType());
                        System.out.println("  ETag: " + result.getIdentifier());
                    }).exceptionally(throwable -> {
                        System.err.println("✗ Download failed: " + throwable.getMessage());
                        throwable.printStackTrace();
                        return null;
                    }).join();
            }).exceptionally(throwable -> {
                System.err.println("✗ Error checking file existence: " + throwable.getMessage());
                return null;
            }).join();
    }

    /**
     * Performs secure download with decryption.
     */
    private static void performSecureDownload(CloudStorageUploader uploader, String remotePath, 
                                             Path localDestination, String encryptionKeyBase64, long expectedCrc) {
        try {
            // Decode encryption key
            byte[] encryptionKey = Base64.getDecoder().decode(encryptionKeyBase64);
            
            if (encryptionKey.length != 32) {
                System.err.println("Error: Invalid encryption key. Must be 32 bytes (256 bits) for AES-256");
                return;
            }

            // Check if file exists
            System.out.println("Checking if file exists: " + remotePath);
            Boolean exists = uploader.exists(remotePath).join();
            
            if (!exists) {
                System.err.println("✗ File not found in cloud storage: " + remotePath);
                return;
            }

            System.out.println("✓ File exists");
            System.out.println("From: " + remotePath);
            System.out.println("To: " + localDestination);
            System.out.println();

            // Step 1: Download encrypted file
            System.out.println("[1/2] Downloading encrypted file...");
            
            // Download to a temporary encrypted file
            String tempEncryptedPath = localDestination.toString() + ".encrypted.tmp";
            File tempEncryptedFile = new File(tempEncryptedPath);
            
            DownloadResult downloadResult = uploader.download(remotePath, tempEncryptedFile.toPath()).join();
            
            System.out.println("✓ Download complete:");
            System.out.println("  Downloaded size: " + formatFileSize(downloadResult.getSize()));
            System.out.println("  Content Type: " + downloadResult.getContentType());

            // Step 2: Decrypt the file
            System.out.println("\n[2/2] Decrypting file...");
            FileEncryptor encryptor = new FileEncryptor();
            
            DecryptionResult decResult = encryptor.decryptFile(
                tempEncryptedFile,
                localDestination.toFile(),
                encryptionKey,
                expectedCrc
            );

            System.out.println("✓ Decryption complete:");
            System.out.println("  Decrypted size: " + formatFileSize(decResult.getDecryptedSize()));
            System.out.println("  Decrypted CRC32: " + decResult.getDecryptedCrc());
            System.out.println("  Expected CRC32: " + decResult.getExpectedCrc());
            System.out.println("  CRC Verified: " + (decResult.isCrcVerified() ? "✓ YES" : "✗ NO"));

            if (decResult.isCrcVerified()) {
                System.out.println("\n🎉 SUCCESS! File downloaded and decrypted successfully!");
                System.out.println("📁 Decrypted file: " + localDestination.toAbsolutePath());
            } else {
                System.err.println("\n⚠️  WARNING: CRC verification failed! File may be corrupted.");
            }

            // Cleanup temporary encrypted file
            System.out.println("\n🧹 Cleaning up temporary files...");
            tempEncryptedFile.delete();
            System.out.println("✓ Cleanup complete");

        } catch (EncryptionException e) {
            System.err.println("Decryption error: " + e.getMessage());
            e.printStackTrace();
        } catch (IllegalArgumentException e) {
            System.err.println("Invalid encryption key format: " + e.getMessage());
            System.err.println("Key must be Base64 encoded 32-byte AES-256 key");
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
        System.out.println("\n========================================================");
        System.out.println("  Cloud Storage Downloader - Azure Example");
        System.out.println("========================================================\n");
        System.out.println("Usage:");
        System.out.println("  Standard download:");
        System.out.println("    java -cp examples-1.0.0-jar-with-dependencies.jar \\");
        System.out.println("      com.clouduploader.examples.CloudDownloaderExample \\");
        System.out.println("      <remote-path> <local-destination>\n");
        System.out.println("  Download and decrypt:");
        System.out.println("    java -cp examples-1.0.0-jar-with-dependencies.jar \\");
        System.out.println("      com.clouduploader.examples.CloudDownloaderExample \\");
        System.out.println("      <remote-path> <local-destination> --decrypt <key-base64> <expected-crc>\n");
        System.out.println("Arguments:");
        System.out.println("  remote-path       Path to the file in Azure Blob Storage");
        System.out.println("  local-destination Local path where the file will be saved");
        System.out.println("  --decrypt         Enable decryption mode");
        System.out.println("  key-base64        Base64-encoded encryption key (32 bytes)");
        System.out.println("  expected-crc      Expected CRC32 checksum of original file\n");
        System.out.println("Configuration:");
        System.out.println("  Create a .env file in the current directory with:");
        System.out.println("    AZURE_STORAGE_CONNECTION_STRING=DefaultEndpointsProtocol=https;...;");
        System.out.println("    AZURE_CONTAINER_NAME=my-container\n");
        System.out.println("Examples:");
        System.out.println("  # Download a file");
        System.out.println("  java -cp examples-1.0.0-jar-with-dependencies.jar \\");
        System.out.println("    com.clouduploader.examples.CloudDownloaderExample \\");
        System.out.println("    uploads/file.txt downloaded-file.txt\n");
        System.out.println("  # Download and decrypt an encrypted file");
        System.out.println("  java -cp examples-1.0.0-jar-with-dependencies.jar \\");
        System.out.println("    com.clouduploader.examples.CloudDownloaderExample \\");
        System.out.println("    secure/file.txt.enc decrypted-file.txt --decrypt \\");
        System.out.println("    dGhpc2lzYXNlY3JldGtleQ== 3245678901\n");
    }
}

