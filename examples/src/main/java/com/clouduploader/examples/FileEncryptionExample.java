package com.clouduploader.examples;

import com.clouduploader.core.DecryptionResult;
import com.clouduploader.core.EncryptionException;
import com.clouduploader.core.EncryptionResult;
import com.clouduploader.core.FileEncryptor;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Base64;

/**
 * Example demonstrating file encryption and decryption with CRC verification.
 */
public class FileEncryptionExample {

    public static void main(String[] args) {
        FileEncryptionExample example = new FileEncryptionExample();
        
        try {
            // Example 1: Basic encryption and decryption
            System.out.println("=== Example 1: Basic Encryption and Decryption ===");
            example.basicEncryptionDecryption();
            
            System.out.println("\n=== Example 2: Encryption with Custom Key ===");
            example.encryptionWithCustomKey();
            
            System.out.println("\n=== Example 3: CRC Verification ===");
            example.crcVerificationExample();
            
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Demonstrates basic file encryption and decryption.
     */
    public void basicEncryptionDecryption() throws EncryptionException, IOException {
        // Create a sample file
        File originalFile = createSampleFile("sample_original.txt", 
            "This is a secret message that needs to be encrypted!");

        File encryptedFile = new File("sample_encrypted.enc");
        File decryptedFile = new File("sample_decrypted.txt");

        FileEncryptor encryptor = new FileEncryptor();

        // Encrypt the file
        System.out.println("Encrypting file: " + originalFile.getAbsolutePath());
        EncryptionResult encResult = encryptor.encryptFile(originalFile, encryptedFile);

        System.out.println("\nEncryption completed:");
        System.out.println("  Original Size: " + encResult.getOriginalSize() + " bytes");
        System.out.println("  Encrypted Size: " + encResult.getEncryptedSize() + " bytes");
        System.out.println("  Original CRC32: " + encResult.getOriginalCrc());
        System.out.println("  Encrypted CRC32: " + encResult.getEncryptedCrc());
        System.out.println("  Algorithm: " + encResult.getAlgorithm());
        System.out.println("  Key (Base64): " + Base64.getEncoder().encodeToString(encResult.getSymmetricKey()));

        // Decrypt the file
        System.out.println("\nDecrypting file...");
        DecryptionResult decResult = encryptor.decryptFile(
            encryptedFile, 
            decryptedFile, 
            encResult.getSymmetricKey(),
            encResult.getOriginalCrc()
        );

        System.out.println("\nDecryption completed:");
        System.out.println("  Encrypted Size: " + decResult.getEncryptedSize() + " bytes");
        System.out.println("  Decrypted Size: " + decResult.getDecryptedSize() + " bytes");
        System.out.println("  Encrypted CRC32: " + decResult.getEncryptedCrc());
        System.out.println("  Decrypted CRC32: " + decResult.getDecryptedCrc());
        System.out.println("  Expected CRC32: " + decResult.getExpectedCrc());
        System.out.println("  CRC Verified: " + decResult.isCrcVerified());

        // Verify content
        String decryptedContent = Files.readString(decryptedFile.toPath());
        System.out.println("  Decrypted Content: " + decryptedContent);

        // Cleanup
        cleanupFiles(originalFile, encryptedFile, decryptedFile);
    }

    /**
     * Demonstrates encryption with a custom key.
     */
    public void encryptionWithCustomKey() throws EncryptionException, IOException {
        FileEncryptor encryptor = new FileEncryptor();

        // Generate a symmetric key
        System.out.println("Generating symmetric key...");
        byte[] customKey = encryptor.generateSymmetricKey();
        System.out.println("Key (Base64): " + Base64.getEncoder().encodeToString(customKey));

        // Create a sample file
        File originalFile = createSampleFile("custom_key_original.txt", 
            "Encrypting with a custom generated key!");

        File encryptedFile = new File("custom_key_encrypted.enc");
        File decryptedFile = new File("custom_key_decrypted.txt");

        // Encrypt with custom key
        System.out.println("\nEncrypting with custom key...");
        EncryptionResult encResult = encryptor.encryptFile(originalFile, encryptedFile, customKey);

        System.out.println("Encryption completed:");
        System.out.println("  Original Size: " + encResult.getOriginalSize() + " bytes");
        System.out.println("  Encrypted Size: " + encResult.getEncryptedSize() + " bytes");
        System.out.println("  Original CRC32: " + encResult.getOriginalCrc());

        // Decrypt with the same key
        System.out.println("\nDecrypting with custom key...");
        DecryptionResult decResult = encryptor.decryptFile(
            encryptedFile, 
            decryptedFile, 
            customKey,
            encResult.getOriginalCrc()
        );

        System.out.println("Decryption completed:");
        System.out.println("  CRC Verified: " + decResult.isCrcVerified());
        System.out.println("  Decrypted Content: " + Files.readString(decryptedFile.toPath()));

        // Cleanup
        cleanupFiles(originalFile, encryptedFile, decryptedFile);
    }

    /**
     * Demonstrates CRC verification failure scenario.
     */
    public void crcVerificationExample() throws EncryptionException, IOException {
        FileEncryptor encryptor = new FileEncryptor();

        // Create a sample file
        File originalFile = createSampleFile("crc_test_original.txt", 
            "Testing CRC verification!");

        File encryptedFile = new File("crc_test_encrypted.enc");
        File decryptedFile = new File("crc_test_decrypted.txt");

        // Encrypt the file
        System.out.println("Encrypting file...");
        EncryptionResult encResult = encryptor.encryptFile(originalFile, encryptedFile);
        System.out.println("Original CRC32: " + encResult.getOriginalCrc());

        // Decrypt with correct CRC
        System.out.println("\nDecrypting with correct CRC...");
        DecryptionResult decResult = encryptor.decryptFile(
            encryptedFile, 
            decryptedFile, 
            encResult.getSymmetricKey(),
            encResult.getOriginalCrc()
        );
        System.out.println("CRC Verified: " + decResult.isCrcVerified());

        // Try to decrypt with wrong CRC (this will fail)
        System.out.println("\nTrying to decrypt with incorrect CRC...");
        File decryptedFile2 = new File("crc_test_decrypted2.txt");
        try {
            encryptor.decryptFile(
                encryptedFile, 
                decryptedFile2, 
                encResult.getSymmetricKey(),
                12345L  // Wrong CRC
            );
            System.out.println("This shouldn't be reached!");
        } catch (EncryptionException e) {
            System.out.println("Expected error: " + e.getMessage());
        }

        // Cleanup
        cleanupFiles(originalFile, encryptedFile, decryptedFile, decryptedFile2);
    }

    /**
     * Creates a sample file with given content.
     */
    private File createSampleFile(String filename, String content) throws IOException {
        File file = new File(filename);
        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(content.getBytes());
        }
        return file;
    }

    /**
     * Cleans up temporary files.
     */
    private void cleanupFiles(File... files) {
        for (File file : files) {
            if (file != null && file.exists()) {
                file.delete();
            }
        }
    }
}

