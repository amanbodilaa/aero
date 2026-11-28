package com.aero.util;

import com.aero.exception.ValidationException;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class FileStore {
    public static final long MAX_FILE_SIZE = 10 * 1024 * 1024; // 10 MB

    public static class FileValidationResult {
        public String storageKey;
        public String mimeType;
        public long sizeBytes;
        public String sha256Checksum;
        public File savedFile;
    }

    public static String sanitizeFilename(String filename) {
        if (filename == null) return "";
        // Extract base name
        File f = new File(filename);
        String name = f.getName();
        // Allow only letters, digits, space, dot, dash, underscore
        return name.replaceAll("[^a-zA-Z0-9 ._-]", "_");
    }

    public static FileValidationResult storeLeaseDocument(String leaseCode, int versionNo, File sourceFile) throws IOException {
        if (sourceFile == null || !sourceFile.exists() || !sourceFile.isFile()) {
            throw new ValidationException("Source file does not exist: " + sourceFile);
        }
        long size = sourceFile.length();
        if (size <= 0) {
            throw new ValidationException("File cannot be empty (0 bytes).");
        }
        if (size > MAX_FILE_SIZE) {
            throw new ValidationException("File size exceeds 10 MB limit (" + size + " bytes).");
        }

        String sanitizedName = sanitizeFilename(sourceFile.getName());
        String mimeType = detectMimeType(sourceFile, sanitizedName);

        // Calculate SHA-256
        String checksum = calculateSha256(sourceFile);

        // Destination: filestore/leases/<lease code>/v<version>/<file name>
        String relativeKey = "leases/" + leaseCode + "/v" + versionNo + "/" + sanitizedName;
        File destDir = new File(Config.getFilestoreDir(), "leases/" + leaseCode + "/v" + versionNo);
        if (!destDir.exists()) {
            destDir.mkdirs();
        }
        File destFile = new File(destDir, sanitizedName);

        // Copy file
        try (InputStream in = new FileInputStream(sourceFile); OutputStream out = new FileOutputStream(destFile)) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
        }

        FileValidationResult res = new FileValidationResult();
        res.storageKey = relativeKey;
        res.mimeType = mimeType;
        res.sizeBytes = size;
        res.sha256Checksum = checksum;
        res.savedFile = destFile;
        return res;
    }

    public static File getFile(String storageKey) {
        return new File(Config.getFilestoreDir(), storageKey);
    }

    public static void deleteFile(String storageKey) {
        try {
            File f = getFile(storageKey);
            if (f.exists()) {
                f.delete();
            }
        } catch (Exception ignored) {}
    }

    public static String detectMimeType(File file, String filename) throws IOException {
        String lower = filename.toLowerCase();
        byte[] magic = new byte[8];
        try (InputStream in = new FileInputStream(file)) {
            int read = in.read(magic);
            if (read < 4) {
                throw new ValidationException("File header is too short.");
            }
        }

        // PDF (%PDF-)
        if (magic[0] == 0x25 && magic[1] == 0x50 && magic[2] == 0x44 && magic[3] == 0x46) {
            return "application/pdf";
        }
        // PNG (\x89PNG\r\n\x1a\n)
        if (magic[0] == (byte) 0x89 && magic[1] == 0x50 && magic[2] == 0x4E && magic[3] == 0x47) {
            return "image/png";
        }
        // JPEG (\xFF\xD8\xFF)
        if (magic[0] == (byte) 0xFF && magic[1] == (byte) 0xD8 && magic[2] == (byte) 0xFF) {
            return "image/jpeg";
        }
        // DOCX / ZIP (PK\x03\x04)
        if (magic[0] == 0x50 && magic[1] == 0x4B && magic[2] == 0x03 && magic[3] == 0x04 && lower.endsWith(".docx")) {
            return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
        }

        if (lower.endsWith(".pdf")) return "application/pdf";
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".docx")) return "application/vnd.openxmlformats-officedocument.wordprocessingml.document";

        throw new ValidationException("Unsupported document type. Allowed types: PDF, DOCX, JPG, PNG.");
    }

    public static String calculateSha256(File file) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream in = new FileInputStream(file)) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) {
                    digest.update(buf, 0, n);
                }
            }
            byte[] hash = digest.digest();
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm missing", e);
        }
    }
}
