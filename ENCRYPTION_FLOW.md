# Encryption Module - Flow Diagrams

## 📊 How It Works

### Encryption Flow

```
┌─────────────────────────────────────────────────────────────────┐
│                        ENCRYPTION PROCESS                        │
└─────────────────────────────────────────────────────────────────┘

Input File                                        Output File
(original.pdf)                                    (encrypted.enc)
     │                                                  ▲
     │                                                  │
     ▼                                                  │
┌─────────────┐                                        │
│  Read File  │                                        │
│  (8KB buff) │                                        │
└──────┬──────┘                                        │
       │                                                │
       ├──────────────┐                                │
       │              │                                │
       ▼              ▼                                │
  ┌─────────┐   ┌─────────┐                          │
  │Calculate│   │Generate │                           │
  │  CRC32  │   │   Key   │                           │
  │Original │   │ (32 B)  │                           │
  └────┬────┘   └────┬────┘                          │
       │             │                                 │
       │             ▼                                 │
       │        ┌─────────┐                           │
       │        │Generate │                           │
       │        │   IV    │                           │
       │        │ (16 B)  │                           │
       │        └────┬────┘                           │
       │             │                                 │
       ▼             ▼                                 │
  [Saved for  ┌──────────────┐                        │
   decrypt]   │  AES-256-CBC │                        │
              │   Encrypt    │                        │
              └──────┬───────┘                        │
                     │                                 │
                     ▼                                 │
              ┌──────────────┐                        │
              │ Write Output │                        │
              │  [IV + Data] │────────────────────────┘
              └──────┬───────┘
                     │
                     ▼
              ┌──────────────┐
              │  Calculate   │
              │  CRC32 of    │
              │  Encrypted   │
              └──────┬───────┘
                     │
                     ▼
         ┌────────────────────────┐
         │  EncryptionResult      │
         ├────────────────────────┤
         │ • Encrypted File       │
         │ • Symmetric Key (32B)  │
         │ • Original Size        │
         │ • Encrypted Size       │
         │ • Original CRC32       │
         │ • Encrypted CRC32      │
         │ • Algorithm Info       │
         └────────────────────────┘
```

### Decryption Flow

```
┌─────────────────────────────────────────────────────────────────┐
│                        DECRYPTION PROCESS                        │
└─────────────────────────────────────────────────────────────────┘

Encrypted File                                    Output File
(encrypted.enc)                                   (restored.pdf)
     │                                                  ▲
     │                                                  │
     ▼                                                  │
┌─────────────┐                                        │
│  Read File  │                                        │
│Calculate CRC│                                        │
└──────┬──────┘                                        │
       │                                                │
       ▼                                                │
┌─────────────┐                                        │
│  Read IV    │                                        │
│  (16 bytes) │                                        │
└──────┬──────┘                                        │
       │                                                │
       ▼                                                │
┌─────────────┐      ┌──────────────┐                 │
│  User Key   │─────▶│  AES-256-CBC │                 │
│  (32 bytes) │      │   Decrypt    │                 │
└─────────────┘      └──────┬───────┘                 │
                            │                          │
                            ▼                          │
                     ┌──────────────┐                 │
                     │ Write Output │─────────────────┘
                     │  (Plaintext) │
                     └──────┬───────┘
                            │
                            ▼
                     ┌──────────────┐
                     │  Calculate   │
                     │  CRC32 of    │
                     │  Decrypted   │
                     └──────┬───────┘
                            │
                            ▼
                     ┌──────────────┐      ┌──────────────┐
                     │  Compare     │─────▶│   Expected   │
                     │  CRC32       │      │   CRC32      │
                     │  Values      │      │ (from user)  │
                     └──────┬───────┘      └──────────────┘
                            │
                            ├─── Match? ───┐
                            │              │
                         ✅ Yes          ❌ No
                            │              │
                            ▼              ▼
                      [Continue]    [Throw Exception]
                            │
                            ▼
         ┌────────────────────────┐
         │  DecryptionResult      │
         ├────────────────────────┤
         │ • Decrypted File       │
         │ • Encrypted Size       │
         │ • Decrypted Size       │
         │ • Encrypted CRC32      │
         │ • Decrypted CRC32      │
         │ • Expected CRC32       │
         │ • CRC Verified: true   │
         │ • Algorithm Info       │
         └────────────────────────┘
```

## 🔄 Integration with Cloud Storage

### Complete Workflow: Encrypt → Upload → Download → Decrypt

```
┌──────────────────────────────────────────────────────────────────────┐
│                    COMPLETE SECURE WORKFLOW                          │
└──────────────────────────────────────────────────────────────────────┘

      LOCAL                           CLOUD                    LOCAL
      
┌──────────────┐                                         ┌──────────────┐
│ Original     │                                         │  Restored    │
│ File         │                                         │  File        │
│ document.pdf │                                         │ document.pdf │
└──────┬───────┘                                         └───────▲──────┘
       │                                                         │
       ▼                                                         │
┌──────────────┐                                                │
│  ENCRYPT     │                                                │
│ FileEncryptor│                                                │
└──────┬───────┘                                                │
       │                                                         │
       ├─────────────┐                                          │
       │             │                                           │
       ▼             ▼                                           │
┌──────────┐   ┌─────────┐                                     │
│Encrypted │   │  Key &  │                                     │
│   File   │   │   CRC   │                                     │
│ .enc     │   │(SAVE!)  │                                     │
└────┬─────┘   └────┬────┘                                     │
     │              │                                            │
     │              └────────────────────┐                      │
     │                                   │                      │
     ▼                                   ▼                      │
┌──────────────┐              ┌───────────────────┐           │
│   UPLOAD     │              │ Store Metadata    │           │
│CloudUploader │              │ • Key (secure!)   │           │
└──────┬───────┘              │ • CRC             │           │
       │                      │ • File ID         │           │
       │                      └─────────┬─────────┘           │
       │                                │                      │
       ▼                                │                      │
┌─────────────────────────┐            │                      │
│     CLOUD STORAGE       │            │                      │
│  ┌─────────────────┐   │            │                      │
│  │  Encrypted Data  │   │            │                      │
│  │  (Secure)        │   │            │                      │
│  └─────────────────┘   │            │                      │
└───────────┬─────────────┘            │                      │
            │                           │                      │
            │ (Time passes...)          │                      │
            │                           │                      │
            ▼                           │                      │
┌──────────────┐                       │                      │
│   DOWNLOAD   │                       │                      │
│CloudUploader │                       │                      │
└──────┬───────┘                       │                      │
       │                                │                      │
       ▼                                │                      │
┌──────────────┐                       │                      │
│ Downloaded   │                       │                      │
│ Encrypted    │                       │                      │
│ File         │                       │                      │
└──────┬───────┘                       │                      │
       │                                │                      │
       │        ┌───────────────────────┘                      │
       │        │ Retrieve Metadata                            │
       │        │ • Key                                        │
       │        │ • CRC                                        │
       │        │                                              │
       ▼        ▼                                              │
┌──────────────────┐                                          │
│     DECRYPT      │                                          │
│  FileEncryptor   │                                          │
│  (with CRC check)│──────────────────────────────────────────┘
└──────────────────┘
       │
       ▼
   ✅ Success!
```

## 🔑 Key Management Flow

### Development Environment

```
┌────────────────────────────────────────────┐
│         DEVELOPMENT KEY FLOW               │
└────────────────────────────────────────────┘

Encryption
    │
    ▼
┌─────────────┐
│ Generate Key│
└──────┬──────┘
       │
       ▼
┌─────────────┐
│ Base64      │
│ Encode      │
└──────┬──────┘
       │
       ▼
┌─────────────┐
│ Save to     │
│ Properties  │
│ File        │
└──────┬──────┘
       │
       ▼
(Later...)
       │
       ▼
┌─────────────┐
│ Load from   │
│ Properties  │
└──────┬──────┘
       │
       ▼
┌─────────────┐
│ Base64      │
│ Decode      │
└──────┬──────┘
       │
       ▼
Decryption
```

### Production Environment (Recommended)

```
┌────────────────────────────────────────────┐
│         PRODUCTION KEY FLOW                │
└────────────────────────────────────────────┘

Encryption
    │
    ▼
┌─────────────┐
│ Generate Key│
└──────┬──────┘
       │
       ▼
┌──────────────┐        ┌─────────────┐
│Store in KMS/ │───────▶│ Get Key ID  │
│HSM/Vault     │        └──────┬──────┘
└──────────────┘               │
                                │
                                ▼
                         ┌─────────────┐
                         │ Store Key ID│
                         │ with file   │
                         │ metadata    │
                         └──────┬──────┘
                                │
                                ▼
                         (Later...)
                                │
                                ▼
                         ┌─────────────┐
                         │ Retrieve    │
                         │ Key ID      │
                         └──────┬──────┘
                                │
                                ▼
┌──────────────┐        ┌──────────────┐
│Retrieve Key  │◀───────│ Request Key  │
│from KMS/HSM  │        │ by ID        │
└──────┬───────┘        └──────────────┘
       │
       ▼
Decryption
```

## 📦 File Structure

### Encrypted File Format

```
┌────────────────────────────────────────────┐
│         ENCRYPTED FILE STRUCTURE            │
└────────────────────────────────────────────┘

Byte Position    Content             Size
─────────────────────────────────────────────
0-15             IV (Random)         16 bytes
16-EOF           Encrypted Data      Variable
                 (includes padding)

Total Size = 16 + Encrypted Data Size
Overhead = 16 bytes (IV) + 0-15 bytes (padding)
```

### Example File Sizes

```
Original: document.pdf (100,000 bytes)
    │
    ▼ [Encrypt]
    │
Encrypted: document.pdf.enc (100,032 bytes)
    │
    ├─ IV:        16 bytes
    ├─ Data:      99,984 bytes (encrypted)
    └─ Padding:   32 bytes (PKCS5)
```

## 🔐 Security Layers

```
┌─────────────────────────────────────────────────┐
│           SECURITY ARCHITECTURE                  │
└─────────────────────────────────────────────────┘

Layer 1: Encryption
    └─ AES-256-CBC
       ├─ 256-bit key (SecureRandom)
       └─ Unique IV per file

Layer 2: Integrity
    └─ CRC32 Checksum
       ├─ Original file CRC
       └─ Verification on decrypt

Layer 3: Key Management (Your Responsibility)
    └─ Secure Storage
       ├─ KMS/HSM (Production)
       ├─ Encrypted storage
       └─ Access controls

Layer 4: Transport Security
    └─ TLS/HTTPS
       └─ For cloud upload/download

Layer 5: Access Control
    └─ File Permissions
       └─ Restrict encrypted files
```

## ⚡ Performance Profile

```
┌─────────────────────────────────────────────────┐
│           PERFORMANCE CHARACTERISTICS            │
└─────────────────────────────────────────────────┘

File Size vs. Time (Approximate)

1 KB    ▓ (<10ms)
10 KB   ▓▓ (<20ms)
100 KB  ▓▓▓ (<50ms)
1 MB    ▓▓▓▓▓▓▓▓ (~100ms)
10 MB   ▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓ (~1s)
100 MB  ▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓ (~5s)

Memory Usage (Constant)
█████ 8 KB (Buffer Size)

Factors affecting speed:
• Disk I/O speed (SSD vs HDD)
• CPU performance
• File system
• Available memory
```

## 🎯 Use Case Patterns

### Pattern 1: Simple Encryption

```
You have: original.pdf
You want: Encrypted file

┌──────────┐      ┌───────────┐
│ original │─────▶│ ENCRYPT   │
│   .pdf   │      │           │
└──────────┘      └─────┬─────┘
                        │
                        ▼
                  ┌───────────┐
                  │ encrypted │
                  │   .enc    │
                  └───────────┘
                        +
                  ┌───────────┐
                  │    key    │
                  │  (save!)  │
                  └───────────┘
```

### Pattern 2: Encrypt → Upload

```
┌──────────┐   ┌─────────┐   ┌───────┐   ┌──────────┐
│ original │──▶│ ENCRYPT │──▶│ UPLOAD│──▶│  Cloud   │
└──────────┘   └─────────┘   └───────┘   └──────────┘
                     │
                     ▼
               ┌─────────┐
               │ Save Key│
               │ & CRC   │
               └─────────┘
```

### Pattern 3: Download → Decrypt

```
┌──────────┐   ┌─────────┐   ┌─────────┐   ┌──────────┐
│  Cloud   │──▶│DOWNLOAD │──▶│ DECRYPT │──▶│ original │
└──────────┘   └─────────┘   └─────────┘   └──────────┘
                                  ▲
                                  │
                            ┌─────────┐
                            │ Get Key │
                            │ & CRC   │
                            └─────────┘
```

### Pattern 4: Batch Processing

```
File 1 ─┐
File 2 ─┤
File 3 ─┼──▶ [ Same Key ] ──▶ Encrypt All ──▶ Upload All
File 4 ─┤
File 5 ─┘
```

## 📊 Decision Tree: When to Use What

```
Need to encrypt a file?
    │
    ├─ Yes ─▶ Do you have a key?
    │           │
    │           ├─ No ──▶ Use encryptFile(input, output)
    │           │          (generates key automatically)
    │           │
    │           └─ Yes ─▶ Use encryptFile(input, output, key)
    │                      (uses your key)
    │
    └─ No ──▶ Use regular upload
    
Need to decrypt a file?
    │
    ├─ Have original CRC? ─▶ Use decryptFile(enc, out, key, crc)
    │                         (verifies integrity)
    │
    └─ No CRC? ────────────▶ Use decryptFile(enc, out, key)
                              (skips CRC check)
```

---

**This flow guide helps visualize the encryption module's operation and integration patterns.**

