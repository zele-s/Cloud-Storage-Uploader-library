package com.clouduploader.examples;

import com.clouduploader.core.CloudStorageUploader;
import com.clouduploader.core.DecryptionResult;
import com.clouduploader.core.EncryptionException;
import com.clouduploader.core.EncryptionResult;
import com.clouduploader.core.FileEncryptor;
import com.clouduploader.core.StorageException;
import io.github.cdimascio.dotenv.Dotenv;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Example demonstrating how to use the Cloud Storage Uploader library with encryption.
 * 
 * This example shows:
 * 1. Encrypting a file before upload
 * 2. Uploading the encrypted file to cloud storage
 * 3. Downloading the encrypted file
 * 4. Decrypting the file back to original
 * 
 * Usage: java CloudUploaderExample <file-path> [--encrypt]
 * 
 * Required environment variables:
 * - AZURE_STORAGE_CONNECTION_STRING: Azure Storage connection string
 * - AZURE_CONTAINER_NAME: Azure Blob container name
 */
public class CloudUploaderExample {
    static final boolean trimKey = false;


    public static void main(String[] args) {
        // Load environment variables from .env file (falls back to system env if not found)
        Dotenv dotenv = Dotenv.configure()
            .directory("./")
            .ignoreIfMissing()
            .load();
        
        if (args.length < 1) {
            printUsage();
            return;
        }

        Path filePath = Paths.get(args[0]);
        boolean useEncryption = args.length > 1 && args[1].equalsIgnoreCase("--encrypt");

        try {
            // Get configuration from environment variables (.env file or system env)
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

            if (useEncryption) {
                System.out.println("\n🔐 SECURE MODE: Encrypting before upload");
                performSecureUpload(uploader, filePath, containerName);
            } else {
                System.out.println("\n📤 STANDARD MODE: Uploading without encryption");
                System.out.println("Tip: Use --encrypt flag for secure upload");
                performStandardUpload(uploader, filePath, containerName);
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
     * Performs secure upload with encryption.
     */
    private static void performSecureUpload(CloudStorageUploader uploader, Path filePath, String containerName) 
            throws Exception {
        System.out.println("Original file: " + filePath.getFileName());
        System.out.println("To container: " + containerName);
        
        File originalFile = filePath.toFile();
        
        // Generate unique filename with timestamp and random number
        long timestamp = Instant.now().toEpochMilli();
        int randomNum = new Random().nextInt(10000);
        String encryptedFileName = originalFile.getAbsolutePath() + "." + timestamp + "-" + randomNum + ".enc";
        File encryptedFile = new File(encryptedFileName);
        
        try {
            // Step 1: Encrypt the file
            System.out.println("\n[1/4] Encrypting file...");
            FileEncryptor encryptor = new FileEncryptor();
            EncryptionResult encResult = encryptor.encryptFile(originalFile, encryptedFile);
            
            System.out.println("✓ Encryption complete:");
            System.out.println("  Original size: " + formatFileSize(encResult.getOriginalSize()));
            System.out.println("  Encrypted size: " + formatFileSize(encResult.getEncryptedSize()));
            System.out.println("  Original CRC32: " + encResult.getOriginalCrc());
            System.out.println("  Encrypted CRC32: " + encResult.getEncryptedCrc());
            System.out.println("  Algorithm: " + encResult.getAlgorithm());
            
            // Store encryption key and CRC (in production, use secure key management!)
            byte[] encryptionKey = encResult.getSymmetricKey();
            long originalCrc = encResult.getOriginalCrc();
            String keyBase64 = Base64.getEncoder().encodeToString(encryptionKey);

            int trimlength = !trimKey ? keyBase64.length() : 20;
            
            System.out.println("  Encryption key (Base64): " + keyBase64.substring(0, trimlength) + "...");
            System.out.println("  ⚠️  IMPORTANT: Store this key securely for decryption!");
            
            // Step 2: Upload encrypted file
            System.out.println("\n[2/4] Uploading encrypted file...");
            Map<String, String> metadata = new HashMap<>();
            metadata.put("source", "cloud_uploader_example");
            metadata.put("uploaded_by", "java_app");
            metadata.put("filename", filePath.getFileName().toString());
            metadata.put("encrypted", "true");
            metadata.put("original_crc", String.valueOf(originalCrc));
            metadata.put("encryption_algorithm", encResult.getAlgorithm());
            
            String destination = "secure/" + filePath.getFileName() + "." + timestamp + "." + randomNum + ".enc";
            
            uploader.upload(Paths.get(encryptedFile.getAbsolutePath()), destination, metadata)
                .thenAccept(result -> {
                    System.out.println("✓ Upload successful!");
                    System.out.println("  Destination: " + result.getDestination());
                    System.out.println("  Size: " + formatFileSize(result.getSize()));
                    System.out.println("  Content Type: " + result.getContentType());
                    System.out.println("  ETag: " + result.getIdentifier());
                    System.out.println("  Storage: " + result.getStorageSignature());
                }).exceptionally(throwable -> {
                    System.err.println("✗ Upload failed: " + throwable.getMessage());
                    throwable.printStackTrace();
                    return null;
                }).join();
            
            // Step 3: Download the encrypted file (simulating retrieval)
            System.out.println("\n[3/4] Downloading encrypted file...");
            File downloadedFile = new File(originalFile.getAbsolutePath() + ".downloaded.enc");
            uploader.download(destination, downloadedFile.toPath()).join();
            System.out.println("✓ Download complete: " + formatFileSize(downloadedFile.length()));
            
            // Step 4: Decrypt the downloaded file
            System.out.println("\n[4/4] Decrypting file...");
            File decryptedFile = new File(originalFile.getAbsolutePath() + ".decrypted");
            DecryptionResult decResult = encryptor.decryptFile(
                downloadedFile, 
                decryptedFile, 
                encryptionKey,
                originalCrc
            );
            
            System.out.println("✓ Decryption complete:");
            System.out.println("  Decrypted size: " + formatFileSize(decResult.getDecryptedSize()));
            System.out.println("  Decrypted CRC32: " + decResult.getDecryptedCrc());
            System.out.println("  Expected CRC32: " + decResult.getExpectedCrc());
            System.out.println("  CRC Verified: " + (decResult.isCrcVerified() ? "✓ YES" : "✗ NO"));
            
            if (decResult.isCrcVerified()) {
                System.out.println("\n🎉 SUCCESS! File encrypted, uploaded, downloaded, and decrypted successfully!");
                System.out.println("📁 Decrypted file: " + decryptedFile.getAbsolutePath());
            } else {
                System.err.println("\n⚠️  WARNING: CRC verification failed! File may be corrupted.");
            }
            
            // Cleanup temporary files
            System.out.println("\n🧹 Cleaning up temporary files...");
            encryptedFile.delete();
            downloadedFile.delete();
            // Keep decrypted file for user to verify
            System.out.println("✓ Cleanup complete (decrypted file kept for verification)");
            
        } catch (EncryptionException e) {
            System.err.println("Encryption error: " + e.getMessage());
            e.printStackTrace();
            // Cleanup on error
            if (encryptedFile.exists()) encryptedFile.delete();
        }
    }

    /**
     * Performs standard upload without encryption.
     */
    private static void performStandardUpload(CloudStorageUploader uploader, Path filePath, String containerName) {
        System.out.println("Uploading file: " + filePath.getFileName());
        System.out.println("To container: " + containerName);

        // Add custom metadata
        Map<String, String> metadata = new HashMap<>();
        metadata.put("source", "cloud_uploader_example");
        metadata.put("uploaded_by", "java_app");
        metadata.put("filename", filePath.getFileName().toString());

        // Upload the file asynchronously
        uploader.upload(filePath, "uploads/" + filePath.getFileName(), metadata)
            .thenAccept(result -> {
                System.out.println("\n✓ Upload successful!");
                System.out.println("  Destination: " + result.getDestination());
                System.out.println("  Size: " + formatFileSize(result.getSize()));
                System.out.println("  Content Type: " + result.getContentType());
                System.out.println("  ETag: " + result.getIdentifier());
                System.out.println("  Storage: " + result.getStorageSignature());
            }).exceptionally(throwable -> {
                System.err.println("\n✗ Upload failed: " + throwable.getMessage());
                throwable.printStackTrace();
                return null;
            }).join(); // Wait for completion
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
        System.out.println("  Cloud Storage Uploader - Azure Example");
        System.out.println("========================================================\n");
        System.out.println("Usage:");
        System.out.println("  java -jar examples-1.0.0-jar-with-dependencies.jar <file-path> [--encrypt]\n");
        System.out.println("Options:");
        System.out.println("  --encrypt    Encrypt the file before uploading (recommended for sensitive data)\n");
        System.out.println("Examples:");
        System.out.println("  Standard upload:");
        System.out.println("    java -jar examples-1.0.0-jar-with-dependencies.jar document.pdf");
        System.out.println("  Secure upload (with encryption):");
        System.out.println("    java -jar examples-1.0.0-jar-with-dependencies.jar document.pdf --encrypt\n");
        System.out.println("Configuration:");
        System.out.println("  Create a .env file in the current directory with:");
        System.out.println("    AZURE_STORAGE_CONNECTION_STRING=DefaultEndpointsProtocol=https;...;");
        System.out.println("    AZURE_CONTAINER_NAME=my-container\n");
        System.out.println("  OR set environment variables:\n");
        System.out.println("  Windows (PowerShell):");
        System.out.println("    $env:AZURE_STORAGE_CONNECTION_STRING=\"DefaultEndpointsProtocol=https;...\"");
        System.out.println("    $env:AZURE_CONTAINER_NAME=\"my-container\"");
        System.out.println("    java -jar examples-1.0.0-jar-with-dependencies.jar C:\\path\\to\\file.txt --encrypt\n");
        System.out.println("  Linux/Mac:");
        System.out.println("    export AZURE_STORAGE_CONNECTION_STRING=\"DefaultEndpointsProtocol=https;...\"");
        System.out.println("    export AZURE_CONTAINER_NAME=\"my-container\"");
        System.out.println("    java -jar examples-1.0.0-jar-with-dependencies.jar /path/to/file.txt --encrypt\n");
    }
}
