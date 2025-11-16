# Quick Start Guide - File Encryption Module

## 🚀 5-Minute Quick Start

### Step 1: Import the Classes

```java
import com.clouduploader.core.*;
import java.io.File;
```

### Step 2: Encrypt a File

```java
// Create encryptor
FileEncryptor encryptor = new FileEncryptor();

// Encrypt your file
File originalFile = new File("myfile.pdf");
File encryptedFile = new File("myfile.pdf.enc");

EncryptionResult result = encryptor.encryptFile(originalFile, encryptedFile);

// IMPORTANT: Save these for decryption!
byte[] key = result.getSymmetricKey();
long originalCrc = result.getOriginalCrc();

System.out.println("Encrypted successfully!");
System.out.println("Original size: " + result.getOriginalSize() + " bytes");
System.out.println("Encrypted size: " + result.getEncryptedSize() + " bytes");
```

### Step 3: Decrypt the File

```java
// Decrypt using the saved key and CRC
File decryptedFile = new File("myfile_restored.pdf");

DecryptionResult decResult = encryptor.decryptFile(
    encryptedFile,      // encrypted file
    decryptedFile,      // output file
    key,                // the key we saved
    originalCrc         // the CRC we saved
);

if (decResult.isCrcVerified()) {
    System.out.println("✅ File decrypted and verified successfully!");
} else {
    System.out.println("❌ Warning: File integrity check failed!");
}
```

## 📝 Complete Working Example

Here's a complete, copy-paste-ready example:

```java
package com.example;

import com.clouduploader.core.*;
import java.io.File;
import java.io.FileOutputStream;

public class MyEncryptionDemo {
    public static void main(String[] args) {
        try {
            // Create a test file
            File testFile = new File("test.txt");
            try (FileOutputStream fos = new FileOutputStream(testFile)) {
                fos.write("Hello, this is a secret message!".getBytes());
            }
            
            // Initialize encryptor
            FileEncryptor encryptor = new FileEncryptor();
            
            // Encrypt
            File encrypted = new File("test.txt.enc");
            EncryptionResult encResult = encryptor.encryptFile(testFile, encrypted);
            
            System.out.println("=== ENCRYPTION ===");
            System.out.println("Original Size: " + encResult.getOriginalSize());
            System.out.println("Encrypted Size: " + encResult.getEncryptedSize());
            System.out.println("Original CRC: " + encResult.getOriginalCrc());
            
            // Decrypt
            File decrypted = new File("test_decrypted.txt");
            DecryptionResult decResult = encryptor.decryptFile(
                encrypted, 
                decrypted, 
                encResult.getSymmetricKey(),
                encResult.getOriginalCrc()
            );
            
            System.out.println("\n=== DECRYPTION ===");
            System.out.println("Decrypted Size: " + decResult.getDecryptedSize());
            System.out.println("CRC Verified: " + decResult.isCrcVerified());
            
            // Cleanup
            testFile.delete();
            encrypted.delete();
            decrypted.delete();
            
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
```

## 🔑 Key Management Example

### Saving Keys to File (Development Only!)

```java
import java.util.Base64;
import java.nio.file.Files;
import java.nio.file.Paths;

// After encryption
byte[] key = result.getSymmetricKey();
String keyBase64 = Base64.getEncoder().encodeToString(key);

// Save to file (NOT SECURE - for development only!)
Files.writeString(Paths.get("key.txt"), keyBase64);

// Load from file
String loadedKeyBase64 = Files.readString(Paths.get("key.txt"));
byte[] loadedKey = Base64.getDecoder().decode(loadedKeyBase64);
```

⚠️ **WARNING**: Never store keys in plain text files in production!

### Better: Using Properties (Still for Development)

```java
import java.util.Properties;

Properties props = new Properties();
props.setProperty("encryption.key", keyBase64);
props.setProperty("file.crc", String.valueOf(originalCrc));
props.store(new FileOutputStream("encryption.properties"), "Encryption metadata");
```

## 🎯 Common Use Cases

### Use Case 1: Encrypt Before Cloud Upload

```java
// 1. Encrypt the file
FileEncryptor encryptor = new FileEncryptor();
File original = new File("confidential.pdf");
File encrypted = new File("confidential.pdf.enc");

EncryptionResult encResult = encryptor.encryptFile(original, encrypted);

// 2. Upload encrypted file to cloud
CloudStorageUploader uploader = new CloudStorageUploader.Builder()
    .config(config)
    .build();

UploadResult uploadResult = uploader.uploadFile(
    encrypted.getAbsolutePath(),
    "secure_files/confidential.pdf.enc"
);

// 3. Store encryption metadata
// TODO: Store encResult.getSymmetricKey() and encResult.getOriginalCrc() securely

System.out.println("Encrypted file uploaded successfully!");
```

### Use Case 2: Download and Decrypt from Cloud

```java
// 1. Download encrypted file
CloudStorageUploader uploader = new CloudStorageUploader.Builder()
    .config(config)
    .build();

File downloaded = new File("downloaded.enc");
uploader.downloadFile("secure_files/confidential.pdf.enc", 
                      downloaded.getAbsolutePath());

// 2. Retrieve encryption metadata
byte[] key = ...; // Retrieve from secure storage
long expectedCrc = ...; // Retrieve from metadata

// 3. Decrypt the file
FileEncryptor encryptor = new FileEncryptor();
File decrypted = new File("confidential_restored.pdf");

DecryptionResult decResult = encryptor.decryptFile(
    downloaded, 
    decrypted, 
    key,
    expectedCrc
);

if (decResult.isCrcVerified()) {
    System.out.println("File downloaded and decrypted successfully!");
}
```

### Use Case 3: Generate and Use Custom Key

```java
FileEncryptor encryptor = new FileEncryptor();

// Generate a custom key
byte[] customKey = encryptor.generateSymmetricKey();

// Use it for encryption
EncryptionResult result = encryptor.encryptFile(
    new File("document.docx"),
    new File("document.docx.enc"),
    customKey  // Use our custom key
);

// The result will contain the same key we provided
assert Arrays.equals(customKey, result.getSymmetricKey());
```

### Use Case 4: Encrypt Multiple Files with Same Key

```java
FileEncryptor encryptor = new FileEncryptor();

// Generate one key for multiple files
byte[] sharedKey = encryptor.generateSymmetricKey();

// Encrypt multiple files with the same key
String[] files = {"file1.txt", "file2.txt", "file3.txt"};

for (String filename : files) {
    File input = new File(filename);
    File output = new File(filename + ".enc");
    
    EncryptionResult result = encryptor.encryptFile(input, output, sharedKey);
    System.out.println("Encrypted: " + filename);
}

// Later decrypt all with the same key
```

## ⚠️ Important Security Notes

### DO ✅
- Store keys in a secure key management system (KMS)
- Use HTTPS/TLS for transmitting keys
- Verify CRC checksums when decrypting
- Delete original files securely after encryption
- Rotate keys periodically
- Use different keys for different security domains

### DON'T ❌
- Store keys in plain text files
- Commit keys to version control (Git)
- Log keys in application logs
- Send keys via unsecured channels
- Reuse the same key indefinitely
- Ignore CRC verification failures

## 🐛 Troubleshooting

### Error: "CRC verification failed"

**Problem**: The decrypted file doesn't match the original.

**Solutions**:
1. Check if you're using the correct key
2. Verify the encrypted file wasn't corrupted
3. Re-download the file if it came from cloud storage
4. Re-encrypt the original file

```java
try {
    DecryptionResult result = encryptor.decryptFile(...);
} catch (EncryptionException e) {
    if (e.getMessage().contains("CRC verification failed")) {
        System.err.println("File integrity check failed!");
        System.err.println("Possible causes:");
        System.err.println("- Wrong decryption key");
        System.err.println("- File was corrupted during transfer");
        System.err.println("- File was modified after encryption");
    }
}
```

### Error: "Invalid symmetric key"

**Problem**: Key is not 32 bytes.

**Solution**: Always use `generateSymmetricKey()` or ensure your key is exactly 32 bytes.

```java
// WRONG ❌
byte[] wrongKey = "mykey".getBytes(); // Only 5 bytes

// RIGHT ✅
byte[] rightKey = encryptor.generateSymmetricKey(); // 32 bytes
```

### Error: "Failed to read IV from encrypted file"

**Problem**: File is not a valid encrypted file.

**Solution**: Make sure you're trying to decrypt a file that was encrypted by `FileEncryptor`.

### File Takes Long Time to Encrypt

**Situation**: Very large files.

**This is normal**: The encryption process streams data and is limited by disk I/O speed.

**Performance tips**:
- Use SSD instead of HDD for better performance
- Ensure enough free disk space
- Large files (>100 MB) will take longer

## 📊 What Information is Returned?

### After Encryption

```java
EncryptionResult result = encryptor.encryptFile(input, output);

result.getEncryptedFile()    // File: reference to encrypted file
result.getSymmetricKey()     // byte[32]: the encryption key (SAVE THIS!)
result.getOriginalSize()     // long: size of original file in bytes
result.getEncryptedSize()    // long: size of encrypted file in bytes
result.getOriginalCrc()      // long: CRC32 of original file (SAVE THIS!)
result.getEncryptedCrc()     // long: CRC32 of encrypted file
result.getAlgorithm()        // String: "AES/CBC/PKCS5Padding"
```

### After Decryption

```java
DecryptionResult result = encryptor.decryptFile(encrypted, output, key, crc);

result.getDecryptedFile()    // File: reference to decrypted file
result.getEncryptedSize()    // long: size of encrypted file
result.getDecryptedSize()    // long: size of decrypted file
result.getEncryptedCrc()     // long: CRC32 of encrypted file
result.getDecryptedCrc()     // long: CRC32 of decrypted file
result.getExpectedCrc()      // long: CRC32 we expected (parameter passed in)
result.isCrcVerified()       // boolean: true if CRC matches
result.getAlgorithm()        // String: "AES/CBC/PKCS5Padding"
```

## 🎓 Next Steps

1. **Read the full documentation**: See `ENCRYPTION_MODULE.md` for complete details
2. **Run the example**: Execute `FileEncryptionExample.java` to see it in action
3. **Implement key management**: Set up secure key storage for production
4. **Integrate with cloud**: Add encryption to your cloud upload/download workflows
5. **Write tests**: Create tests for your specific use cases

## 📞 Need Help?

- **Full Documentation**: `ENCRYPTION_MODULE.md`
- **Feature Summary**: `ENCRYPTION_FEATURE_SUMMARY.md`
- **Working Examples**: `FileEncryptionExample.java`
- **Unit Tests**: `FileEncryptorTest.java`

---

**Happy Encrypting! 🔐**

