# Encryption Integration in CloudUploaderExample

## Overview

The `CloudUploaderExample.java` has been enhanced to demonstrate secure file upload with encryption. The example now supports two modes:
- **Standard Mode**: Upload files without encryption (default)
- **Secure Mode**: Encrypt → Upload → Download → Decrypt (with `--encrypt` flag)

## What Was Added

### New Command Line Option

```bash
# Standard upload (no encryption)
java -jar examples-1.0.0-jar-with-dependencies.jar document.pdf

# Secure upload (with encryption)
java -jar examples-1.0.0-jar-with-dependencies.jar document.pdf --encrypt
```

### Complete Secure Workflow

When using the `--encrypt` flag, the example demonstrates a complete secure workflow:

1. **Encrypt**: File is encrypted using AES-256
2. **Upload**: Encrypted file is uploaded to cloud storage
3. **Download**: Encrypted file is downloaded back
4. **Decrypt**: File is decrypted and verified with CRC check

## Features Demonstrated

### 1. File Encryption Before Upload

```java
// Create encryptor
FileEncryptor encryptor = new FileEncryptor();

// Encrypt the file
EncryptionResult encResult = encryptor.encryptFile(originalFile, encryptedFile);

// Get encryption details
byte[] key = encResult.getSymmetricKey();
long originalCrc = encResult.getOriginalCrc();
```

### 2. Metadata Storage

The encrypted file is uploaded with metadata that includes:
- `encrypted`: "true" - Indicates file is encrypted
- `original_crc`: CRC32 of original file
- `encryption_algorithm`: Algorithm used (AES/CBC/PKCS5Padding)
- Other standard metadata (filename, source, etc.)

```java
Map<String, String> metadata = new HashMap<>();
metadata.put("encrypted", "true");
metadata.put("original_crc", String.valueOf(originalCrc));
metadata.put("encryption_algorithm", encResult.getAlgorithm());
```

### 3. Secure Upload

```java
// Upload encrypted file to 'secure/' folder
String destination = "secure/" + filePath.getFileName() + ".enc";
uploader.upload(Paths.get(encryptedFile.getAbsolutePath()), destination, metadata);
```

### 4. Download and Decrypt

```java
// Download encrypted file
uploader.download(destination, downloadedFile.toPath()).join();

// Decrypt with CRC verification
DecryptionResult decResult = encryptor.decryptFile(
    downloadedFile, 
    decryptedFile, 
    encryptionKey,
    originalCrc
);

// Verify integrity
if (decResult.isCrcVerified()) {
    System.out.println("✓ File verified!");
}
```

## Example Output

### Standard Mode

```
📤 STANDARD MODE: Uploading without encryption
Tip: Use --encrypt flag for secure upload
Uploading file: document.pdf
To container: my-container

✓ Upload successful!
  Destination: uploads/document.pdf
  Size: 1.5 MB
  Content Type: application/pdf
  ETag: "0x8DC..."
```

### Secure Mode

```
🔐 SECURE MODE: Encrypting before upload
Original file: document.pdf
To container: my-container

[1/4] Encrypting file...
✓ Encryption complete:
  Original size: 1.5 MB
  Encrypted size: 1.5 MB
  Original CRC32: 3245678901
  Encrypted CRC32: 9876543210
  Algorithm: AES/CBC/PKCS5Padding
  Encryption key (Base64): dGhpc2lzYXNlY3JldGt...
  ⚠️  IMPORTANT: Store this key securely for decryption!

[2/4] Uploading encrypted file...
✓ Upload successful!
  Destination: secure/document.pdf.enc
  Size: 1.5 MB
  Content Type: application/octet-stream
  ETag: "0x8DC..."

[3/4] Downloading encrypted file...
✓ Download complete: 1.5 MB

[4/4] Decrypting file...
✓ Decryption complete:
  Decrypted size: 1.5 MB
  Decrypted CRC32: 3245678901
  Expected CRC32: 3245678901
  CRC Verified: ✓ YES

🎉 SUCCESS! File encrypted, uploaded, downloaded, and decrypted successfully!
📁 Decrypted file: E:\path\to\document.pdf.decrypted

🧹 Cleaning up temporary files...
✓ Cleanup complete (decrypted file kept for verification)
```

## Code Structure

### Main Method Flow

```
main()
  │
  ├─ Parse arguments (check for --encrypt flag)
  │
  ├─ Load environment variables
  │
  ├─ Create CloudStorageUploader
  │
  └─ Route to appropriate method:
      │
      ├─ performSecureUpload() if --encrypt
      │   ├─ Encrypt file
      │   ├─ Upload encrypted file
      │   ├─ Download encrypted file
      │   ├─ Decrypt file
      │   └─ Verify integrity
      │
      └─ performStandardUpload() if no --encrypt
          └─ Upload file directly
```

### Two Upload Methods

1. **`performSecureUpload()`** - Complete encrypt/upload/download/decrypt workflow
2. **`performStandardUpload()`** - Original simple upload

This separation keeps the code clean and demonstrates both approaches clearly.

## Key Points

### Security Considerations

1. **Key Management**: The example shows the encryption key in Base64 format for demonstration purposes. In production:
   - Never log or print keys
   - Store keys in a Key Management Service (KMS)
   - Use environment variables or secure vaults
   - Implement key rotation policies

2. **Metadata**: The original CRC is stored in metadata for later verification. This is safe because:
   - CRC is for integrity, not security
   - The encrypted file itself provides confidentiality
   - CRC helps detect corruption/tampering

3. **File Cleanup**: Temporary files (.enc, .downloaded.enc) are cleaned up automatically

### Production Enhancements

For production use, consider:
- Store encryption key in KMS/HSM
- Add key identifier to metadata instead of key itself
- Implement automatic key rotation
- Add audit logging
- Use secure deletion for temporary files
- Add retry logic for network operations

## Usage Examples

### Quick Test with Sample File

```bash
# Create a test file
echo "This is sensitive data" > test.txt

# Standard upload
java -jar examples-1.0.0-jar-with-dependencies.jar test.txt

# Secure upload with encryption
java -jar examples-1.0.0-jar-with-dependencies.jar test.txt --encrypt
```

### Upload Sensitive Document

```bash
# Windows
java -jar examples-1.0.0-jar-with-dependencies.jar C:\Documents\confidential.pdf --encrypt

# Linux/Mac
java -jar examples-1.0.0-jar-with-dependencies.jar ~/Documents/confidential.pdf --encrypt
```

### Build and Run

```bash
# Build with dependencies
cd examples
mvn clean package

# Run standard mode
java -jar target/examples-1.0.0-jar-with-dependencies.jar myfile.txt

# Run secure mode
java -jar target/examples-1.0.0-jar-with-dependencies.jar myfile.txt --encrypt
```

## Integration Pattern

This example demonstrates the recommended integration pattern:

```
Application Code
      │
      ├─ Need encryption? ──YES──▶ FileEncryptor.encryptFile()
      │                              │
      │                              ▼
      └──────────────────────────▶ CloudStorageUploader.upload()
                                     │
                                     ▼
                                  Cloud Storage
                                     │
                                     ▼
      ┌──────────────────────────▶ CloudStorageUploader.download()
      │                              │
      │                              ▼
      └─ Need decryption? ──YES──▶ FileEncryptor.decryptFile()
                                     │
                                     ▼
                               Verified Original File
```

## Files Modified

- **`CloudUploaderExample.java`**: Enhanced with encryption support
  - Added `performSecureUpload()` method
  - Added `performStandardUpload()` method
  - Updated imports and documentation
  - Added `--encrypt` flag parsing
  - Updated usage help text

## Compilation Status

✅ **Compiles Successfully**
- No compilation errors
- No linter errors
- All dependencies resolved

## Next Steps

1. **Try It Out**: Run the example with your files
2. **Modify**: Adapt the code for your use case
3. **Enhance**: Add key management for production
4. **Integrate**: Use this pattern in your applications

## Summary

The `CloudUploaderExample` now demonstrates best practices for secure file storage:
- ✅ Encryption before upload
- ✅ Metadata management
- ✅ CRC integrity verification
- ✅ Complete workflow demonstration
- ✅ Clean code separation
- ✅ Production-ready pattern

This serves as both a working example and a template for implementing secure file uploads in your own applications.

