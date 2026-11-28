package com.aero.test;

import com.aero.pojo.LeaseDocumentPOJO;
import com.aero.pojo.LeasePOJO;
import com.aero.service.DocumentService;
import com.aero.service.LeaseService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class DocumentServiceTest extends TestBase {
    private final DocumentService documentService = new DocumentService();
    private final LeaseService leaseService = new LeaseService();

    @Test
    @DisplayName("DocumentService: List documents by lease returns seeded documents")
    public void testListDocuments() {
        loginAsOperations();
        LeasePOJO lse1 = leaseService.findByCode("LSE-0001");
        assertNotNull(lse1);

        List<LeaseDocumentPOJO> docs = documentService.listByLease(lse1.getId());
        assertNotNull(docs);
        assertFalse(docs.isEmpty());
        assertTrue(docs.stream().anyMatch(d -> d.getFileName().contains("Skyline_Cessna208")));
    }

    @Test
    @DisplayName("DocumentService: Upload document with valid PDF header succeeds")
    public void testUploadDocument() throws Exception {
        loginAsOperations();
        LeasePOJO lse1 = leaseService.findByCode("LSE-0001");
        assertNotNull(lse1);

        File pdfFile = File.createTempFile("JUnit_Contract_", ".pdf");
        try (FileOutputStream fos = new FileOutputStream(pdfFile)) {
            // PDF Magic header: %PDF-1.4 ...
            fos.write("%PDF-1.4 Sample JUnit PDF Content".getBytes());
        }

        try {
            String code = documentService.upload(lse1.getId(), pdfFile, "Contract");
            assertNotNull(code);
            assertTrue(code.startsWith("DOC-"));
        } finally {
            pdfFile.delete();
        }
    }
}
