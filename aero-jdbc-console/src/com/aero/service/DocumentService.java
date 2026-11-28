package com.aero.service;

import com.aero.dao.DocumentDAO;
import com.aero.dao.LeaseDAO;
import com.aero.dao.impl.DocumentDAOImpl;
import com.aero.dao.impl.LeaseDAOImpl;
import com.aero.enums.Permission;
import com.aero.exception.BusinessRuleException;
import com.aero.pojo.LeaseDocumentPOJO;
import com.aero.pojo.LeasePOJO;
import com.aero.util.Config;
import com.aero.util.FileStore;
import com.aero.util.JsonLite;
import com.aero.util.Session;
import com.aero.util.TransactionManager;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;

public class DocumentService {
    private final DocumentDAO documentDAO = new DocumentDAOImpl();
    private final LeaseDAO leaseDAO = new LeaseDAOImpl();
    private final AuditService auditService = new AuditService();

    public String upload(Long leaseId, File localFile, String documentType) throws IOException {
        // Step 1: Validation and file storage preparation
        FileStore.FileValidationResult fileRes;
        LeasePOJO lease;

        // Fetch lease and next version in read turn
        final int[] nextVerHolder = new int[1];
        final LeasePOJO[] leaseHolder = new LeasePOJO[1];

        TransactionManager.runVoid(conn -> {
            auditService.checkPermission(conn, Permission.DOCUMENT_UPLOAD);
            LeasePOJO l = leaseDAO.findById(conn, leaseId);
            if (l == null) {
                throw new BusinessRuleException("Lease not found.");
            }
            leaseHolder[0] = l;
            String sanitizedName = FileStore.sanitizeFilename(localFile.getName());
            nextVerHolder[0] = documentDAO.nextVersion(conn, leaseId, sanitizedName);
        });

        lease = leaseHolder[0];
        int nextVer = nextVerHolder[0];

        // Store file physically on disk first
        fileRes = FileStore.storeLeaseDocument(lease.getCode(), nextVer, localFile);

        try {
            return TransactionManager.run(conn -> {
                auditService.checkPermission(conn, Permission.DOCUMENT_UPLOAD);

                LeaseDocumentPOJO doc = new LeaseDocumentPOJO();
                doc.setLeaseId(leaseId);
                doc.setFileName(fileRes.savedFile.getName());
                doc.setDocumentType(documentType);
                doc.setVersionNo(nextVer);
                doc.setMimeType(fileRes.mimeType);
                doc.setSizeBytes(fileRes.sizeBytes);
                doc.setStorageKey(fileRes.storageKey);
                doc.setChecksum(fileRes.sha256Checksum);
                doc.setUploadedBy(Session.getUserId());

                String code = documentDAO.insert(conn, doc);

                auditService.record(conn, "Upload", "Document", doc.getId(), code, null,
                    JsonLite.create().put("file_name", doc.getFileName()).put("version", nextVer).toJson(),
                    "Lease document uploaded");

                return code;
            });
        } catch (Exception ex) {
            // Rollback cleanup: delete file if database insert failed
            FileStore.deleteFile(fileRes.storageKey);
            throw ex;
        }
    }

    public List<LeaseDocumentPOJO> listByLease(Long leaseId) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.DOCUMENT_VIEW);
            return documentDAO.listByLease(conn, leaseId);
        });
    }

    public File download(Long documentId) throws IOException {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.DOCUMENT_DOWNLOAD);
            LeaseDocumentPOJO doc = documentDAO.findById(conn, documentId);
            if (doc == null) {
                throw new BusinessRuleException("Document not found.");
            }

            File src = FileStore.getFile(doc.getStorageKey());
            if (!src.exists()) {
                throw new BusinessRuleException("Physical document file is missing from store: " + doc.getStorageKey());
            }

            File exportDir = new File(Config.getExportDir());
            if (!exportDir.exists()) exportDir.mkdirs();
            File dest = new File(exportDir, doc.getFileName());

            try (InputStream in = new FileInputStream(src); OutputStream out = new FileOutputStream(dest)) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                }
            }

            auditService.record(conn, "Download", "Document", doc.getId(), doc.getCode(), null, null,
                "Downloaded file " + doc.getFileName());

            return dest;
        });
    }
}
