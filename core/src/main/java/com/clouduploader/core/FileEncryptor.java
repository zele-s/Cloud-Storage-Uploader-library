package com.clouduploader.core;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.*;
import java.security.SecureRandom;
import java.util.zip.CRC32;

/**
 * Provides file encryption and decryption capabilities using AES-256 symmetric encryption.
 * Includes CRC32 checksum verification for data integrity.
 */
public class FileEncryptor {
    
    private static final String ALGORITHM = "AES";
    private static final String TRANSFORMATION = "AES/CBC/PKCS5Padding";
    private static final int KEY_SIZE = 256; // AES-256
    private static final int IV_SIZE = 16; // 128 bits for AES
    private static final int BUFFER_SIZE = 8192;

    /**
     * Encrypts a file using AES-256 encryption with a randomly generated key.
     * 
     * @param inputFile the file to encrypt
     * @param outputFile the destination file for encrypted data
     * @return EncryptionResult containing encrypted file, key, sizes, and CRC values
     * @throws EncryptionException if encryption fails
     */
    public EncryptionResult encryptFile(File inputFile, File outputFile) throws EncryptionException {
        if (inputFile == null || !inputFile.exists()) {
            throw new EncryptionException("Input file does not exist: " + 
                (inputFile != null ? inputFile.getAbsolutePath() : "null"));
        }
        
        if (!inputFile.isFile()) {
            throw new EncryptionException("Input must be a file: " + inputFile.getAbsolutePath());
        }

        try {
            // Generate symmetric key
            KeyGenerator keyGenerator = KeyGenerator.getInstance(ALGORITHM);
            keyGenerator.init(KEY_SIZE, new SecureRandom());
            SecretKey secretKey = keyGenerator.generateKey();
            byte[] keyBytes = secretKey.getEncoded();

            // Generate IV
            byte[] iv = new byte[IV_SIZE];
            SecureRandom random = new SecureRandom();
            random.nextBytes(iv);
            IvParameterSpec ivSpec = new IvParameterSpec(iv);

            // Initialize cipher
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, ivSpec);

            // Calculate original file CRC and size
            long originalCrc = calculateCRC32(inputFile);
            long originalSize = inputFile.length();

            // Encrypt file
            encryptFileData(inputFile, outputFile, cipher, iv);

            // Calculate encrypted file CRC and size
            long encryptedCrc = calculateCRC32(outputFile);
            long encryptedSize = outputFile.length();

            return EncryptionResult.builder()
                    .encryptedFile(outputFile)
                    .symmetricKey(keyBytes)
                    .originalSize(originalSize)
                    .encryptedSize(encryptedSize)
                    .originalCrc(originalCrc)
                    .encryptedCrc(encryptedCrc)
                    .algorithm(TRANSFORMATION)
                    .build();

        } catch (Exception e) {
            throw new EncryptionException("Failed to encrypt file: " + inputFile.getAbsolutePath(), e);
        }
    }

    /**
     * Encrypts a file using a provided symmetric key.
     * 
     * @param inputFile the file to encrypt
     * @param outputFile the destination file for encrypted data
     * @param symmetricKey the symmetric key to use for encryption
     * @return EncryptionResult containing encrypted file, key, sizes, and CRC values
     * @throws EncryptionException if encryption fails
     */
    public EncryptionResult encryptFile(File inputFile, File outputFile, byte[] symmetricKey) 
            throws EncryptionException {
        if (inputFile == null || !inputFile.exists()) {
            throw new EncryptionException("Input file does not exist: " + 
                (inputFile != null ? inputFile.getAbsolutePath() : "null"));
        }
        
        if (!inputFile.isFile()) {
            throw new EncryptionException("Input must be a file: " + inputFile.getAbsolutePath());
        }

        if (symmetricKey == null || symmetricKey.length != 32) {
            throw new EncryptionException("Invalid symmetric key. Must be 32 bytes for AES-256");
        }

        try {
            // Create secret key from provided bytes
            SecretKey secretKey = new SecretKeySpec(symmetricKey, ALGORITHM);

            // Generate IV
            byte[] iv = new byte[IV_SIZE];
            SecureRandom random = new SecureRandom();
            random.nextBytes(iv);
            IvParameterSpec ivSpec = new IvParameterSpec(iv);

            // Initialize cipher
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, ivSpec);

            // Calculate original file CRC and size
            long originalCrc = calculateCRC32(inputFile);
            long originalSize = inputFile.length();

            // Encrypt file
            encryptFileData(inputFile, outputFile, cipher, iv);

            // Calculate encrypted file CRC and size
            long encryptedCrc = calculateCRC32(outputFile);
            long encryptedSize = outputFile.length();

            return EncryptionResult.builder()
                    .encryptedFile(outputFile)
                    .symmetricKey(symmetricKey)
                    .originalSize(originalSize)
                    .encryptedSize(encryptedSize)
                    .originalCrc(originalCrc)
                    .encryptedCrc(encryptedCrc)
                    .algorithm(TRANSFORMATION)
                    .build();

        } catch (Exception e) {
            throw new EncryptionException("Failed to encrypt file: " + inputFile.getAbsolutePath(), e);
        }
    }

    /**
     * Decrypts a file using the provided symmetric key and verifies CRC integrity.
     * 
     * @param encryptedFile the encrypted file to decrypt
     * @param outputFile the destination file for decrypted data
     * @param symmetricKey the symmetric key used for encryption
     * @param expectedOriginalCrc the expected CRC of the original file for verification
     * @return DecryptionResult containing decrypted file, sizes, CRC values, and verification status
     * @throws EncryptionException if decryption fails or CRC verification fails
     */
    public DecryptionResult decryptFile(File encryptedFile, File outputFile, 
                                       byte[] symmetricKey, long expectedOriginalCrc) 
            throws EncryptionException {
        if (encryptedFile == null || !encryptedFile.exists()) {
            throw new EncryptionException("Encrypted file does not exist: " + 
                (encryptedFile != null ? encryptedFile.getAbsolutePath() : "null"));
        }

        if (!encryptedFile.isFile()) {
            throw new EncryptionException("Encrypted input must be a file: " + 
                encryptedFile.getAbsolutePath());
        }

        if (symmetricKey == null || symmetricKey.length != 32) {
            throw new EncryptionException("Invalid symmetric key. Must be 32 bytes for AES-256");
        }

        try {
            // Create secret key from provided bytes
            SecretKey secretKey = new SecretKeySpec(symmetricKey, ALGORITHM);

            // Calculate encrypted file CRC and size
            long encryptedCrc = calculateCRC32(encryptedFile);
            long encryptedSize = encryptedFile.length();

            // Decrypt file
            decryptFileData(encryptedFile, outputFile, secretKey);

            // Calculate decrypted file CRC and size
            long decryptedCrc = calculateCRC32(outputFile);
            long decryptedSize = outputFile.length();

            // Verify CRC
            boolean crcVerified = (decryptedCrc == expectedOriginalCrc);

            if (!crcVerified) {
                throw new EncryptionException(
                    String.format("CRC verification failed! Expected: %d, Actual: %d", 
                        expectedOriginalCrc, decryptedCrc));
            }

            return DecryptionResult.builder()
                    .decryptedFile(outputFile)
                    .encryptedSize(encryptedSize)
                    .decryptedSize(decryptedSize)
                    .encryptedCrc(encryptedCrc)
                    .decryptedCrc(decryptedCrc)
                    .expectedCrc(expectedOriginalCrc)
                    .crcVerified(crcVerified)
                    .algorithm(TRANSFORMATION)
                    .build();

        } catch (EncryptionException e) {
            throw e;
        } catch (Exception e) {
            throw new EncryptionException("Failed to decrypt file: " + 
                encryptedFile.getAbsolutePath(), e);
        }
    }

    /**
     * Decrypts a file using the provided symmetric key without CRC verification.
     * 
     * @param encryptedFile the encrypted file to decrypt
     * @param outputFile the destination file for decrypted data
     * @param symmetricKey the symmetric key used for encryption
     * @return DecryptionResult containing decrypted file, sizes, and CRC values
     * @throws EncryptionException if decryption fails
     */
    public DecryptionResult decryptFile(File encryptedFile, File outputFile, byte[] symmetricKey) 
            throws EncryptionException {
        if (encryptedFile == null || !encryptedFile.exists()) {
            throw new EncryptionException("Encrypted file does not exist: " + 
                (encryptedFile != null ? encryptedFile.getAbsolutePath() : "null"));
        }

        if (!encryptedFile.isFile()) {
            throw new EncryptionException("Encrypted input must be a file: " + 
                encryptedFile.getAbsolutePath());
        }

        if (symmetricKey == null || symmetricKey.length != 32) {
            throw new EncryptionException("Invalid symmetric key. Must be 32 bytes for AES-256");
        }

        try {
            // Create secret key from provided bytes
            SecretKey secretKey = new SecretKeySpec(symmetricKey, ALGORITHM);

            // Calculate encrypted file CRC and size
            long encryptedCrc = calculateCRC32(encryptedFile);
            long encryptedSize = encryptedFile.length();

            // Decrypt file
            decryptFileData(encryptedFile, outputFile, secretKey);

            // Calculate decrypted file CRC and size
            long decryptedCrc = calculateCRC32(outputFile);
            long decryptedSize = outputFile.length();

            return DecryptionResult.builder()
                    .decryptedFile(outputFile)
                    .encryptedSize(encryptedSize)
                    .decryptedSize(decryptedSize)
                    .encryptedCrc(encryptedCrc)
                    .decryptedCrc(decryptedCrc)
                    .expectedCrc(decryptedCrc)
                    .crcVerified(true)
                    .algorithm(TRANSFORMATION)
                    .build();

        } catch (Exception e) {
            throw new EncryptionException("Failed to decrypt file: " + 
                encryptedFile.getAbsolutePath(), e);
        }
    }

    /**
     * Generates a new random symmetric key for AES-256 encryption.
     * 
     * @return byte array containing the generated key
     * @throws EncryptionException if key generation fails
     */
    public byte[] generateSymmetricKey() throws EncryptionException {
        try {
            KeyGenerator keyGenerator = KeyGenerator.getInstance(ALGORITHM);
            keyGenerator.init(KEY_SIZE, new SecureRandom());
            SecretKey secretKey = keyGenerator.generateKey();
            return secretKey.getEncoded();
        } catch (Exception e) {
            throw new EncryptionException("Failed to generate symmetric key", e);
        }
    }

    /**
     * Calculates CRC32 checksum of a file.
     * 
     * @param file the file to calculate CRC for
     * @return CRC32 checksum value
     * @throws IOException if file read fails
     */
    private long calculateCRC32(File file) throws IOException {
        CRC32 crc = new CRC32();
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] buffer = new byte[BUFFER_SIZE];
            int bytesRead;
            while ((bytesRead = fis.read(buffer)) != -1) {
                crc.update(buffer, 0, bytesRead);
            }
        }
        return crc.getValue();
    }

    /**
     * Encrypts file data and writes to output file with IV prepended.
     * 
     * @param inputFile source file
     * @param outputFile destination file
     * @param cipher initialized cipher for encryption
     * @param iv initialization vector
     * @throws IOException if file operations fail
     */
    private void encryptFileData(File inputFile, File outputFile, Cipher cipher, byte[] iv) 
            throws IOException {
        try (FileInputStream fis = new FileInputStream(inputFile);
             FileOutputStream fos = new FileOutputStream(outputFile)) {
            
            // Write IV to the beginning of the encrypted file
            fos.write(iv);

            byte[] inputBuffer = new byte[BUFFER_SIZE];
            int bytesRead;

            while ((bytesRead = fis.read(inputBuffer)) != -1) {
                byte[] outputBuffer = cipher.update(inputBuffer, 0, bytesRead);
                if (outputBuffer != null) {
                    fos.write(outputBuffer);
                }
            }

            // Write final block
            byte[] outputBuffer = cipher.doFinal();
            if (outputBuffer != null) {
                fos.write(outputBuffer);
            }
        } catch (Exception e) {
            throw new IOException("Error during encryption", e);
        }
    }

    /**
     * Decrypts file data reading IV from the beginning of encrypted file.
     * 
     * @param encryptedFile encrypted source file
     * @param outputFile destination file for decrypted data
     * @param secretKey secret key for decryption
     * @throws IOException if file operations fail
     */
    private void decryptFileData(File encryptedFile, File outputFile, SecretKey secretKey) 
            throws IOException {
        try (FileInputStream fis = new FileInputStream(encryptedFile);
             FileOutputStream fos = new FileOutputStream(outputFile)) {
            
            // Read IV from the beginning of the encrypted file
            byte[] iv = new byte[IV_SIZE];
            if (fis.read(iv) != IV_SIZE) {
                throw new IOException("Failed to read IV from encrypted file");
            }

            IvParameterSpec ivSpec = new IvParameterSpec(iv);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, ivSpec);

            byte[] inputBuffer = new byte[BUFFER_SIZE];
            int bytesRead;

            while ((bytesRead = fis.read(inputBuffer)) != -1) {
                byte[] outputBuffer = cipher.update(inputBuffer, 0, bytesRead);
                if (outputBuffer != null) {
                    fos.write(outputBuffer);
                }
            }

            // Write final block
            byte[] outputBuffer = cipher.doFinal();
            if (outputBuffer != null) {
                fos.write(outputBuffer);
            }
        } catch (Exception e) {
            throw new IOException("Error during decryption", e);
        }
    }
}

