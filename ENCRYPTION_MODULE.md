# File Encryption Module

## Overview

The File Encryption Module provides robust AES-256 encryption and decryption capabilities with CRC32 integrity verification for the Cloud Storage Uploader project.

## Features

- **AES-256 Encryption**: Industry-standard symmetric encryption
- **CRC32 Verification**: Data integrity checking for both original and encrypted files
- **Key Management**: Generate or use custom symmetric keys
- **Streaming Processing**: Efficiently handles large files with buffer-based I/O
- **Comprehensive Error Handling**: Detailed exceptions for troubleshooting
- **Thread-Safe**: Can be used in multi-threaded environments

## Components

### 1. FileEncryptor
Main class providing encryption and decryption functionality.

### 2. EncryptionResult
Immutable result object containing:
- Encrypted file reference
- Symmetric key (32 bytes for AES-256)
- Original file size
- Encrypted file size
- Original file CRC32 checksum
- Encrypted file CRC32 checksum
- Algorithm used

### 3. DecryptionResult
Immutable result object containing:
- Decrypted file reference
- Encrypted file size
- Decrypted file size
- Encrypted file CRC32 checksum
- Decrypted file CRC32 checksum
- Expected CRC32 checksum
- CRC verification status
- Algorithm used

### 4. EncryptionException
Custom exception for encryption/decryption errors.

## Usage

### Basic Encryption and Decryption

```java
import com.clouduploader.core.*;
import java.io.File;

// Initialize encryptor
FileEncryptor encryptor = new FileEncryptor();

// Encrypt a file (auto-generates key)
File originalFile = new File("document.pdf");
File encryptedFile = new File("document.pdf.enc");

EncryptionResult encResult = encryptor.encryptFile(originalFile, encryptedFile);

// Save the key and original CRC for later decryption
byte[] key = encResult.getSymmetricKey();
long originalCrc = encResult.getOriginalCrc();

System.out.println("Original Size: " + encResult.getOriginalSize());
System.out.println("Encrypted Size: " + encResult.getEncryptedSize());
System.out.println("Original CRC: " + encResult.getOriginalCrc());
System.out.println("Encrypted CRC: " + encResult.getEncryptedCrc());

// Decrypt the file
File decryptedFile = new File("document_decrypted.pdf");

DecryptionResult decResult = encryptor.decryptFile(
    encryptedFile, 
    decryptedFile, 
    key,
    originalCrc
);

System.out.println("CRC Verified: " + decResult.isCrcVerified());
System.out.println("Decrypted Size: " + decResult.getDecryptedSize());
```

### Encryption with Custom Key

```java
FileEncryptor encryptor = new FileEncryptor();

// Generate a custom symmetric key
byte[] customKey = encryptor.generateSymmetricKey();

// Store this key securely (e.g., in a key management system)
String keyBase64 = Base64.getEncoder().encodeToString(customKey);

// Encrypt with custom key
File inputFile = new File("sensitive.doc");
File encryptedFile = new File("sensitive.doc.enc");

EncryptionResult result = encryptor.encryptFile(inputFile, encryptedFile, customKey);
```

### Decryption without CRC Verification

```java
FileEncryptor encryptor = new FileEncryptor();

File encryptedFile = new File("document.pdf.enc");
File decryptedFile = new File("document_restored.pdf");
byte[] key = ...; // Previously saved key

// Decrypt without providing expected CRC (still verifies internal consistency)
DecryptionResult result = encryptor.decryptFile(
    encryptedFile, 
    decryptedFile, 
    key
);

// This will always be true when not providing expected CRC
System.out.println("Decryption successful: " + result.isCrcVerified());
```

### Error Handling

```java
FileEncryptor encryptor = new FileEncryptor();

try {
    File encrypted = new File("data.enc");
    File decrypted = new File("data.txt");
    byte[] key = ...; // Your key
    long expectedCrc = ...; // Expected CRC
    
    DecryptionResult result = encryptor.decryptFile(
        encrypted, 
        decrypted, 
        key,
        expectedCrc
    );
    
    if (!result.isCrcVerified()) {
        System.err.println("Warning: File integrity check failed!");
    }
    
} catch (EncryptionException e) {
    System.err.println("Decryption failed: " + e.getMessage());
    // Handle error (wrong key, corrupted file, wrong CRC, etc.)
}
```

## Technical Details

### Encryption Algorithm
- **Algorithm**: AES (Advanced Encryption Standard)
- **Mode**: CBC (Cipher Block Chaining)
- **Padding**: PKCS5Padding
- **Key Size**: 256 bits (32 bytes)
- **IV Size**: 128 bits (16 bytes)

### File Format
Encrypted files have the following structure:
```
[IV (16 bytes)][Encrypted Data (variable)]
```

The Initialization Vector (IV) is prepended to the encrypted data and is required for decryption.

### CRC32 Calculation
- Uses `java.util.zip.CRC32` for checksum calculation
- Calculated on the entire file content
- Provides data integrity verification
- 32-bit checksum value

### Security Considerations

1. **Key Management**: 
   - Keys are 256 bits (32 bytes)
   - Generated using `SecureRandom`
   - Should be stored securely (never in plaintext)
   - Consider using key management systems (KMS) for production

2. **IV (Initialization Vector)**:
   - Randomly generated for each encryption
   - Stored with encrypted file
   - Ensures same plaintext produces different ciphertext

3. **File Permissions**:
   - Encrypted files should have restricted permissions
   - Original files should be securely deleted after encryption

4. **Best Practices**:
   - Always verify CRC when decrypting
   - Use secure channels for key transmission
   - Rotate keys periodically
   - Keep backups of keys securely

## Performance

### Benchmarks (Approximate)
- **Small files** (< 1 MB): < 100ms
- **Medium files** (1-100 MB): 1-5 seconds
- **Large files** (> 100 MB): Scales linearly

### Memory Usage
- Fixed buffer size: 8 KB
- Memory efficient for files of any size
- Streaming approach prevents memory overflow

## Examples

See the complete example in `examples/src/main/java/com/clouduploader/examples/FileEncryptionExample.java` for:
- Basic encryption and decryption
- Custom key generation and usage
- CRC verification demonstrations
- Error handling scenarios

## Running Examples

```bash
# From project root
cd examples
mvn clean compile
mvn exec:java -Dexec.mainClass="com.clouduploader.examples.FileEncryptionExample"
```

## Testing

Run unit tests:
```bash
cd core
mvn test -Dtest=FileEncryptorTest
```

## API Reference

### FileEncryptor

#### Methods

**`EncryptionResult encryptFile(File inputFile, File outputFile)`**
- Encrypts a file with auto-generated key
- Returns encryption result with key and checksums
- Throws `EncryptionException` on failure

**`EncryptionResult encryptFile(File inputFile, File outputFile, byte[] symmetricKey)`**
- Encrypts a file with provided key
- Key must be 32 bytes (AES-256)
- Returns encryption result
- Throws `EncryptionException` on failure

**`DecryptionResult decryptFile(File encryptedFile, File outputFile, byte[] symmetricKey, long expectedOriginalCrc)`**
- Decrypts a file with CRC verification
- Throws `EncryptionException` if CRC doesn't match
- Returns decryption result

**`DecryptionResult decryptFile(File encryptedFile, File outputFile, byte[] symmetricKey)`**
- Decrypts a file without CRC verification
- Returns decryption result
- Throws `EncryptionException` on failure

**`byte[] generateSymmetricKey()`**
- Generates a new random 256-bit AES key
- Returns 32-byte array
- Uses `SecureRandom` for key generation
- Throws `EncryptionException` on failure

## Integration with Cloud Storage

The encryption module can be integrated with the existing cloud storage uploaders:

```java
// Encrypt before upload
FileEncryptor encryptor = new FileEncryptor();
File originalFile = new File("sensitive.pdf");
File encryptedFile = new File("sensitive.pdf.enc");

EncryptionResult encResult = encryptor.encryptFile(originalFile, encryptedFile);

// Upload encrypted file
CloudStorageUploader uploader = new CloudStorageUploader.Builder()
    .config(config)
    .build();

UploadResult uploadResult = uploader.uploadFile(
    encResult.getEncryptedFile().getAbsolutePath(),
    "encrypted_files/sensitive.pdf.enc"
);

// Store encryption metadata
// Save: encResult.getSymmetricKey(), encResult.getOriginalCrc()
// These are needed for decryption

// Later: Download and decrypt
File downloadedFile = new File("downloaded.pdf.enc");
uploader.downloadFile("encrypted_files/sensitive.pdf.enc", downloadedFile.getAbsolutePath());

File decryptedFile = new File("restored.pdf");
DecryptionResult decResult = encryptor.decryptFile(
    downloadedFile,
    decryptedFile,
    savedKey,  // Retrieved from secure storage
    savedCrc   // Retrieved from metadata
);
```

## Troubleshooting

### Common Issues

1. **"CRC verification failed"**
   - File was corrupted during transfer
   - Wrong key was used
   - File was modified after encryption
   - Solution: Re-download or re-encrypt the file

2. **"Invalid symmetric key"**
   - Key is not 32 bytes
   - Solution: Use `generateSymmetricKey()` or ensure key is correct length

3. **"Failed to read IV from encrypted file"**
   - File is not properly encrypted
   - File is corrupted
   - Solution: Re-encrypt the original file

4. **OutOfMemoryError**
   - Should not occur with current implementation
   - If it does, check available disk space
   - Solution: Increase JVM heap size if necessary

## Future Enhancements

- Support for asymmetric encryption (RSA)
- Multiple encryption algorithms (ChaCha20, etc.)
- Compression before encryption
- Password-based encryption (PBKDF2)
- Authenticated encryption (GCM mode)
- Streaming API for cloud upload/download

## License

Same as the main Cloud Storage Uploader project.

## Support

For issues or questions, please refer to the main project documentation or create an issue in the project repository.

