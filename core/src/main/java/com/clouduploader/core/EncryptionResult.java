package com.clouduploader.core;

import java.io.File;
import java.util.Objects;

/**
 * Result of file encryption operation containing encrypted file details,
 * encryption key, file sizes, and CRC checksums for integrity verification.
 */
public class EncryptionResult {
    private final File encryptedFile;
    private final byte[] symmetricKey;
    private final long originalSize;
    private final long encryptedSize;
    private final long originalCrc;
    private final long encryptedCrc;
    private final String algorithm;

    private EncryptionResult(Builder builder) {
        this.encryptedFile = builder.encryptedFile;
        this.symmetricKey = builder.symmetricKey;
        this.originalSize = builder.originalSize;
        this.encryptedSize = builder.encryptedSize;
        this.originalCrc = builder.originalCrc;
        this.encryptedCrc = builder.encryptedCrc;
        this.algorithm = builder.algorithm;
    }

    public File getEncryptedFile() {
        return encryptedFile;
    }

    public byte[] getSymmetricKey() {
        return symmetricKey;
    }

    public long getOriginalSize() {
        return originalSize;
    }

    public long getEncryptedSize() {
        return encryptedSize;
    }

    public long getOriginalCrc() {
        return originalCrc;
    }

    public long getEncryptedCrc() {
        return encryptedCrc;
    }

    public String getAlgorithm() {
        return algorithm;
    }

    @Override
    public String toString() {
        return "EncryptionResult{" +
                "encryptedFile=" + encryptedFile.getAbsolutePath() +
                ", originalSize=" + originalSize +
                ", encryptedSize=" + encryptedSize +
                ", originalCrc=" + originalCrc +
                ", encryptedCrc=" + encryptedCrc +
                ", algorithm='" + algorithm + '\'' +
                '}';
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private File encryptedFile;
        private byte[] symmetricKey;
        private long originalSize;
        private long encryptedSize;
        private long originalCrc;
        private long encryptedCrc;
        private String algorithm = "AES/CBC/PKCS5Padding";

        public Builder encryptedFile(File encryptedFile) {
            this.encryptedFile = encryptedFile;
            return this;
        }

        public Builder symmetricKey(byte[] symmetricKey) {
            this.symmetricKey = symmetricKey;
            return this;
        }

        public Builder originalSize(long originalSize) {
            this.originalSize = originalSize;
            return this;
        }

        public Builder encryptedSize(long encryptedSize) {
            this.encryptedSize = encryptedSize;
            return this;
        }

        public Builder originalCrc(long originalCrc) {
            this.originalCrc = originalCrc;
            return this;
        }

        public Builder encryptedCrc(long encryptedCrc) {
            this.encryptedCrc = encryptedCrc;
            return this;
        }

        public Builder algorithm(String algorithm) {
            this.algorithm = algorithm;
            return this;
        }

        public EncryptionResult build() {
            Objects.requireNonNull(encryptedFile, "Encrypted file cannot be null");
            Objects.requireNonNull(symmetricKey, "Symmetric key cannot be null");
            return new EncryptionResult(this);
        }
    }
}

