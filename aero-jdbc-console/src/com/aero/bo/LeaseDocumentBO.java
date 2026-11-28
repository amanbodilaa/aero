package com.aero.bo;

import com.aero.enums.DocumentType;
import com.aero.exception.ValidationException;
import com.aero.pojo.LeaseDocumentPOJO;

import java.io.File;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class LeaseDocumentBO {
    private Long id;
    private String code;
    private Long leaseId;
    private String fileName;
    private DocumentType documentType;
    private Integer versionNo;
    private String mimeType;
    private Long sizeBytes;
    private String storageKey;
    private String checksum;
    private Long uploadedBy;
    private String uploaderName;
    private LocalDateTime uploadedAt;
    private File localFile;

    public void validateUpload() {
        List<String> errors = new ArrayList<>();
        if (leaseId == null) {
            errors.add("Lease ID is required.");
        }
        if (localFile == null || !localFile.exists() || !localFile.isFile()) {
            errors.add("A valid, existing local file must be provided.");
        } else {
            long size = localFile.length();
            if (size <= 0) {
                errors.add("File cannot be empty (0 bytes).");
            } else if (size > 10 * 1024 * 1024) {
                errors.add("File size cannot exceed 10 MB limit.");
            }
        }
        if (documentType == null) {
            errors.add("Document type is required (Contract, Amendment, Other).");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    public LeaseDocumentPOJO toPojo() {
        LeaseDocumentPOJO p = new LeaseDocumentPOJO();
        p.setId(id);
        p.setCode(code);
        p.setLeaseId(leaseId);
        p.setFileName(fileName);
        p.setDocumentType(documentType != null ? documentType.getValue() : null);
        p.setVersionNo(versionNo != null ? versionNo : 1);
        p.setMimeType(mimeType);
        p.setSizeBytes(sizeBytes);
        p.setStorageKey(storageKey);
        p.setChecksum(checksum);
        p.setUploadedBy(uploadedBy);
        p.setUploaderName(uploaderName);
        p.setUploadedAt(uploadedAt);
        return p;
    }

    public static LeaseDocumentBO fromPojo(LeaseDocumentPOJO p) {
        if (p == null) return null;
        LeaseDocumentBO bo = new LeaseDocumentBO();
        bo.setId(p.getId());
        bo.setCode(p.getCode());
        bo.setLeaseId(p.getLeaseId());
        bo.setFileName(p.getFileName());
        bo.setDocumentType(p.getDocumentType() != null ? DocumentType.fromString(p.getDocumentType()) : null);
        bo.setVersionNo(p.getVersionNo());
        bo.setMimeType(p.getMimeType());
        bo.setSizeBytes(p.getSizeBytes());
        bo.setStorageKey(p.getStorageKey());
        bo.setChecksum(p.getChecksum());
        bo.setUploadedBy(p.getUploadedBy());
        bo.setUploaderName(p.getUploaderName());
        bo.setUploadedAt(p.getUploadedAt());
        return bo;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public Long getLeaseId() { return leaseId; }
    public void setLeaseId(Long leaseId) { this.leaseId = leaseId; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public DocumentType getDocumentType() { return documentType; }
    public void setDocumentType(DocumentType documentType) { this.documentType = documentType; }
    public Integer getVersionNo() { return versionNo; }
    public void setVersionNo(Integer versionNo) { this.versionNo = versionNo; }
    public String getMimeType() { return mimeType; }
    public void setMimeType(String mimeType) { this.mimeType = mimeType; }
    public Long getSizeBytes() { return sizeBytes; }
    public void setSizeBytes(Long sizeBytes) { this.sizeBytes = sizeBytes; }
    public String getStorageKey() { return storageKey; }
    public void setStorageKey(String storageKey) { this.storageKey = storageKey; }
    public String getChecksum() { return checksum; }
    public void setChecksum(String checksum) { this.checksum = checksum; }
    public Long getUploadedBy() { return uploadedBy; }
    public void setUploadedBy(Long uploadedBy) { this.uploadedBy = uploadedBy; }
    public String getUploaderName() { return uploaderName; }
    public void setUploaderName(String uploaderName) { this.uploaderName = uploaderName; }
    public LocalDateTime getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(LocalDateTime uploadedAt) { this.uploadedAt = uploadedAt; }
    public File getLocalFile() { return localFile; }
    public void setLocalFile(File localFile) { this.localFile = localFile; }
}
