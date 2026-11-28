package com.aero.test.util;

import com.aero.exception.ValidationException;
import com.aero.util.FileStore;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.FileOutputStream;

import static org.junit.jupiter.api.Assertions.*;

public class FileStoreTest {

    @Test
    @DisplayName("FileStore: sanitizeFilename strips invalid path traversal characters")
    public void testSanitizeFilename() {
        assertEquals("my_report.pdf", FileStore.sanitizeFilename("../../my_report.pdf"));
        assertEquals("contract_v1.docx", FileStore.sanitizeFilename("contract:v1?.docx"));
        assertEquals("test_file.png", FileStore.sanitizeFilename("test file.png".replace(" ", " ")));
    }

    @Test
    @DisplayName("FileStore: Rejects non-existent file")
    public void testNonExistentFileThrows() {
        File nonExistent = new File("filestore/non_existent_file.pdf");
        assertThrows(ValidationException.class, () -> {
            FileStore.storeLeaseDocument("LSE-0001", 1, nonExistent);
        });
    }

    @Test
    @DisplayName("FileStore: Rejects 0-byte empty file")
    public void testEmptyFileThrows() throws Exception {
        File emptyFile = File.createTempFile("empty", ".pdf");
        try {
            assertThrows(ValidationException.class, () -> {
                FileStore.storeLeaseDocument("LSE-0001", 1, emptyFile);
            });
        } finally {
            emptyFile.delete();
        }
    }

    @Test
    @DisplayName("FileStore: Calculates valid 64-char SHA-256 checksum")
    public void testChecksumCalculation() throws Exception {
        File temp = File.createTempFile("test_calc", ".txt");
        try (FileOutputStream fos = new FileOutputStream(temp)) {
            fos.write("Hello Aero Platform".getBytes());
        }

        try {
            String hash = FileStore.calculateSha256(temp);
            assertNotNull(hash);
            assertEquals(64, hash.length());
        } finally {
            temp.delete();
        }
    }
}
