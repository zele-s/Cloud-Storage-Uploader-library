package com.clouduploader.core;

import java.io.File;
import java.util.Objects;

/**
 * Result of file decryption operation containing decrypted file details,
 * file sizes, CRC checksums, and verification status.
 */
public class DecryptionResult {
    private final File decryptedFile;
    private final long encryptedSize;
    private final long decryptedSize;
    private final long encryptedCrc;
    private final long decryptedCrc;
    private final long expectedCrc;
    private final boolean crcVerified;
    private final String algorithm;

    private DecryptionResult(Builder builder) {
        this.decryptedFile = builder.decryptedFile;
        this.encryptedSize = builder.encryptedSize;
        this.decryptedSize = builder.decryptedSize;
        this.encryptedCrc = builder.encryptedCrc;
        this.decryptedCrc = builder.decryptedCrc;
        this.expectedCrc = builder.expectedCrc;
        this.crcVerified = builder.crcVerified;
        this.algorithm = builder.algorithm;
    }

    public File getDecryptedFile() {
        return decryptedFile;
    }

    public long getEncryptedSize() {
        return encryptedSize;
    }

    public long getDecryptedSize() {
        return decryptedSize;
    }

    public long getEncryptedCrc() {
        return encryptedCrc;
    }

    public long getDecryptedCrc() {
        return decryptedCrc;
    }

    public long getExpectedCrc() {
        return expectedCrc;
    }

    public boolean isCrcVerified() {
        return crcVerified;
    }

    public String getAlgorithm() {
        return algorithm;
    }

    @Override
    public String toString() {
        return "DecryptionResult{" +
                "decryptedFile=" + decryptedFile.getAbsolutePath() +
                ", encryptedSize=" + encryptedSize +
                ", decryptedSize=" + decryptedSize +
                ", encryptedCrc=" + encryptedCrc +
                ", decryptedCrc=" + decryptedCrc +
                ", expectedCrc=" + expectedCrc +
                ", crcVerified=" + crcVerified +
                ", algorithm='" + algorithm + '\'' +
                '}';
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private File decryptedFile;
        private long encryptedSize;
        private long decryptedSize;
        private long encryptedCrc;
        private long decryptedCrc;
        private long expectedCrc;
        private boolean crcVerified;
        private String algorithm = "AES/CBC/PKCS5Padding";

        public Builder decryptedFile(File decryptedFile) {
            this.decryptedFile = decryptedFile;
            return this;
        }

        public Builder encryptedSize(long encryptedSize) {
            this.encryptedSize = encryptedSize;
            return this;
        }

        public Builder decryptedSize(long decryptedSize) {
            this.decryptedSize = decryptedSize;
            return this;
        }

        public Builder encryptedCrc(long encryptedCrc) {
            this.encryptedCrc = encryptedCrc;
            return this;
        }

        public Builder decryptedCrc(long decryptedCrc) {
            this.decryptedCrc = decryptedCrc;
            return this;
        }

        public Builder expectedCrc(long expectedCrc) {
            this.expectedCrc = expectedCrc;
            return this;
        }

        public Builder crcVerified(boolean crcVerified) {
            this.crcVerified = crcVerified;
            return this;
        }

        public Builder algorithm(String algorithm) {
            this.algorithm = algorithm;
            return this;
        }

        public DecryptionResult build() {
            Objects.requireNonNull(decryptedFile, "Decrypted file cannot be null");
            return new DecryptionResult(this);
        }
    }
}

