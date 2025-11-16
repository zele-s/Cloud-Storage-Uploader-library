package com.clouduploader.core;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for FileEncryptor class.
 */
class FileEncryptorTest {

    private FileEncryptor encryptor;
    
    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        encryptor = new FileEncryptor();
    }

    @Test
    void testEncryptFile_Success() throws Exception {
        // Create test file
        File inputFile = createTestFile("test.txt", "Hello, World!");
        File outputFile = new File(tempDir.toFile(), "encrypted.enc");

        // Encrypt
        EncryptionResult result = encryptor.encryptFile(inputFile, outputFile);

        // Verify result
        assertNotNull(result);
        assertNotNull(result.getEncryptedFile());
        assertNotNull(result.getSymmetricKey());
        assertEquals(32, result.getSymmetricKey().length); // AES-256 key size
        assertTrue(result.getOriginalSize() > 0);
        assertTrue(result.getEncryptedSize() > 0);
        assertTrue(result.getEncryptedSize() > result.getOriginalSize()); // Encrypted file is larger due to IV
        assertTrue(outputFile.exists());
        assertEquals("AES/CBC/PKCS5Padding", result.getAlgorithm());
    }

    @Test
    void testEncryptFile_WithCustomKey() throws Exception {
        // Generate key
        byte[] customKey = encryptor.generateSymmetricKey();
        
        // Create test file
        File inputFile = createTestFile("test_custom.txt", "Custom key test!");
        File outputFile = new File(tempDir.toFile(), "encrypted_custom.enc");

        // Encrypt
        EncryptionResult result = encryptor.encryptFile(inputFile, outputFile, customKey);

        // Verify result
        assertNotNull(result);
        assertArrayEquals(customKey, result.getSymmetricKey());
        assertTrue(outputFile.exists());
    }

    @Test
    void testDecryptFile_Success() throws Exception {
        // Create and encrypt file
        File originalFile = createTestFile("original.txt", "Secret message!");
        File encryptedFile = new File(tempDir.toFile(), "encrypted.enc");
        File decryptedFile = new File(tempDir.toFile(), "decrypted.txt");

        EncryptionResult encResult = encryptor.encryptFile(originalFile, encryptedFile);

        // Decrypt
        DecryptionResult decResult = encryptor.decryptFile(
            encryptedFile, 
            decryptedFile, 
            encResult.getSymmetricKey(),
            encResult.getOriginalCrc()
        );

        // Verify result
        assertNotNull(decResult);
        assertTrue(decResult.isCrcVerified());
        assertEquals(encResult.getOriginalCrc(), decResult.getDecryptedCrc());
        assertTrue(decryptedFile.exists());

        // Verify content
        String originalContent = Files.readString(originalFile.toPath());
        String decryptedContent = Files.readString(decryptedFile.toPath());
        assertEquals(originalContent, decryptedContent);
    }

    @Test
    void testDecryptFile_CrcVerificationFails() throws Exception {
        // Create and encrypt file
        File originalFile = createTestFile("original.txt", "Secret message!");
        File encryptedFile = new File(tempDir.toFile(), "encrypted.enc");
        File decryptedFile = new File(tempDir.toFile(), "decrypted.txt");

        EncryptionResult encResult = encryptor.encryptFile(originalFile, encryptedFile);

        // Decrypt with wrong CRC
        assertThrows(EncryptionException.class, () -> {
            encryptor.decryptFile(
                encryptedFile, 
                decryptedFile, 
                encResult.getSymmetricKey(),
                99999L  // Wrong CRC
            );
        });
    }

    @Test
    void testDecryptFile_WithoutCrcVerification() throws Exception {
        // Create and encrypt file
        File originalFile = createTestFile("original.txt", "No CRC check!");
        File encryptedFile = new File(tempDir.toFile(), "encrypted.enc");
        File decryptedFile = new File(tempDir.toFile(), "decrypted.txt");

        EncryptionResult encResult = encryptor.encryptFile(originalFile, encryptedFile);

        // Decrypt without CRC verification
        DecryptionResult decResult = encryptor.decryptFile(
            encryptedFile, 
            decryptedFile, 
            encResult.getSymmetricKey()
        );

        // Verify result
        assertNotNull(decResult);
        assertTrue(decResult.isCrcVerified());
        assertTrue(decryptedFile.exists());

        // Verify content
        String originalContent = Files.readString(originalFile.toPath());
        String decryptedContent = Files.readString(decryptedFile.toPath());
        assertEquals(originalContent, decryptedContent);
    }

    @Test
    void testEncryptFile_NullInput() {
        File outputFile = new File(tempDir.toFile(), "output.enc");
        
        assertThrows(EncryptionException.class, () -> {
            encryptor.encryptFile(null, outputFile);
        });
    }

    @Test
    void testEncryptFile_NonExistentInput() {
        File inputFile = new File(tempDir.toFile(), "nonexistent.txt");
        File outputFile = new File(tempDir.toFile(), "output.enc");
        
        assertThrows(EncryptionException.class, () -> {
            encryptor.encryptFile(inputFile, outputFile);
        });
    }

    @Test
    void testEncryptFile_DirectoryInput() {
        File dirFile = tempDir.toFile();
        File outputFile = new File(tempDir.toFile(), "output.enc");
        
        assertThrows(EncryptionException.class, () -> {
            encryptor.encryptFile(dirFile, outputFile);
        });
    }

    @Test
    void testEncryptFile_InvalidKey() throws Exception {
        File inputFile = createTestFile("test.txt", "Test");
        File outputFile = new File(tempDir.toFile(), "output.enc");
        byte[] invalidKey = new byte[16]; // Wrong size
        
        assertThrows(EncryptionException.class, () -> {
            encryptor.encryptFile(inputFile, outputFile, invalidKey);
        });
    }

    @Test
    void testDecryptFile_InvalidKey() throws Exception {
        File inputFile = createTestFile("test.txt", "Test");
        File encryptedFile = new File(tempDir.toFile(), "encrypted.enc");
        File decryptedFile = new File(tempDir.toFile(), "decrypted.txt");
        
        EncryptionResult encResult = encryptor.encryptFile(inputFile, encryptedFile);
        
        byte[] wrongKey = encryptor.generateSymmetricKey(); // Different key
        
        assertThrows(EncryptionException.class, () -> {
            encryptor.decryptFile(
                encryptedFile, 
                decryptedFile, 
                wrongKey,
                encResult.getOriginalCrc()
            );
        });
    }

    @Test
    void testGenerateSymmetricKey() throws Exception {
        byte[] key1 = encryptor.generateSymmetricKey();
        byte[] key2 = encryptor.generateSymmetricKey();
        
        assertNotNull(key1);
        assertNotNull(key2);
        assertEquals(32, key1.length); // AES-256
        assertEquals(32, key2.length);
        assertFalse(java.util.Arrays.equals(key1, key2)); // Keys should be different
    }

    @Test
    void testEncryptDecrypt_LargeFile() throws Exception {
        // Create a larger file (1MB)
        byte[] data = new byte[1024 * 1024];
        for (int i = 0; i < data.length; i++) {
            data[i] = (byte) (i % 256);
        }
        
        File inputFile = new File(tempDir.toFile(), "large.bin");
        try (FileOutputStream fos = new FileOutputStream(inputFile)) {
            fos.write(data);
        }
        
        File encryptedFile = new File(tempDir.toFile(), "large.enc");
        File decryptedFile = new File(tempDir.toFile(), "large_decrypted.bin");

        // Encrypt
        EncryptionResult encResult = encryptor.encryptFile(inputFile, encryptedFile);
        
        // Decrypt
        DecryptionResult decResult = encryptor.decryptFile(
            encryptedFile, 
            decryptedFile, 
            encResult.getSymmetricKey(),
            encResult.getOriginalCrc()
        );

        // Verify
        assertTrue(decResult.isCrcVerified());
        assertEquals(data.length, decryptedFile.length());
        
        byte[] decryptedData = Files.readAllBytes(decryptedFile.toPath());
        assertArrayEquals(data, decryptedData);
    }

    @Test
    void testEncryptDecrypt_EmptyFile() throws Exception {
        File inputFile = createTestFile("empty.txt", "");
        File encryptedFile = new File(tempDir.toFile(), "empty.enc");
        File decryptedFile = new File(tempDir.toFile(), "empty_decrypted.txt");

        // Encrypt
        EncryptionResult encResult = encryptor.encryptFile(inputFile, encryptedFile);
        assertEquals(0, encResult.getOriginalSize());
        
        // Decrypt
        DecryptionResult decResult = encryptor.decryptFile(
            encryptedFile, 
            decryptedFile, 
            encResult.getSymmetricKey(),
            encResult.getOriginalCrc()
        );

        // Verify
        assertTrue(decResult.isCrcVerified());
        assertEquals(0, decryptedFile.length());
    }

    @Test
    void testEncryptDecrypt_SpecialCharacters() throws Exception {
        String content = "Special chars: !@#$%^&*()_+{}|:<>?~`[]\\;',./\n\t\r漢字";
        File inputFile = createTestFile("special.txt", content);
        File encryptedFile = new File(tempDir.toFile(), "special.enc");
        File decryptedFile = new File(tempDir.toFile(), "special_decrypted.txt");

        // Encrypt and Decrypt
        EncryptionResult encResult = encryptor.encryptFile(inputFile, encryptedFile);
        DecryptionResult decResult = encryptor.decryptFile(
            encryptedFile, 
            decryptedFile, 
            encResult.getSymmetricKey(),
            encResult.getOriginalCrc()
        );

        // Verify content
        assertTrue(decResult.isCrcVerified());
        String decryptedContent = Files.readString(decryptedFile.toPath());
        assertEquals(content, decryptedContent);
    }

    private File createTestFile(String filename, String content) throws IOException {
        File file = new File(tempDir.toFile(), filename);
        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(content.getBytes());
        }
        return file;
    }
}

