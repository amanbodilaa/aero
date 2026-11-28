package com.aero.bo;

import com.aero.enums.AssetStatus;
import com.aero.enums.AssetType;
import com.aero.exception.ValidationException;
import com.aero.pojo.AssetPOJO;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class AssetBO {
    private Long id;
    private String code;
    private String name;
    private AssetType assetType;
    private String serialNumber;
    private LocalDate acquisitionDate;
    private AssetStatus status;
    private LocalDateTime createdAt;
    private Long createdBy;
    private LocalDateTime updatedAt;
    private Long updatedBy;

    public void validate() {
        List<String> errors = new ArrayList<>();
        if (name == null || name.trim().isEmpty()) {
            errors.add("Asset name is required.");
        } else if (name.trim().length() > 100) {
            errors.add("Asset name cannot exceed 100 characters.");
        }

        if (assetType == null) {
            errors.add("Asset type is required (Aircraft, Engine, Avionics, Ground Equipment, Other).");
        }

        if (serialNumber == null || serialNumber.trim().isEmpty()) {
            errors.add("Serial number is required.");
        } else if (serialNumber.trim().length() > 50) {
            errors.add("Serial number cannot exceed 50 characters.");
        }

        if (acquisitionDate == null) {
            errors.add("Acquisition date is required.");
        } else if (acquisitionDate.isAfter(LocalDate.now())) {
            errors.add("Acquisition date cannot be in the future.");
        }

        if (status == null) {
            status = AssetStatus.AVAILABLE;
        }

        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    public AssetPOJO toPojo() {
        AssetPOJO p = new AssetPOJO();
        p.setId(id);
        p.setCode(code);
        p.setName(name != null ? name.trim() : null);
        p.setAssetType(assetType != null ? assetType.getValue() : null);
        p.setSerialNumber(serialNumber != null ? serialNumber.trim() : null);
        p.setAcquisitionDate(acquisitionDate);
        p.setStatus(status != null ? status.getValue() : "Available");
        p.setCreatedAt(createdAt);
        p.setCreatedBy(createdBy);
        p.setUpdatedAt(updatedAt);
        p.setUpdatedBy(updatedBy);
        return p;
    }

    public static AssetBO fromPojo(AssetPOJO p) {
        if (p == null) return null;
        AssetBO bo = new AssetBO();
        bo.setId(p.getId());
        bo.setCode(p.getCode());
        bo.setName(p.getName());
        bo.setAssetType(p.getAssetType() != null ? AssetType.fromString(p.getAssetType()) : null);
        bo.setSerialNumber(p.getSerialNumber());
        bo.setAcquisitionDate(p.getAcquisitionDate());
        bo.setStatus(p.getStatus() != null ? AssetStatus.fromString(p.getStatus()) : AssetStatus.AVAILABLE);
        bo.setCreatedAt(p.getCreatedAt());
        bo.setCreatedBy(p.getCreatedBy());
        bo.setUpdatedAt(p.getUpdatedAt());
        bo.setUpdatedBy(p.getUpdatedBy());
        return bo;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public AssetType getAssetType() { return assetType; }
    public void setAssetType(AssetType assetType) { this.assetType = assetType; }
    public String getSerialNumber() { return serialNumber; }
    public void setSerialNumber(String serialNumber) { this.serialNumber = serialNumber; }
    public LocalDate getAcquisitionDate() { return acquisitionDate; }
    public void setAcquisitionDate(LocalDate acquisitionDate) { this.acquisitionDate = acquisitionDate; }
    public AssetStatus getStatus() { return status; }
    public void setStatus(AssetStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long createdBy) { this.createdBy = createdBy; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public Long getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(Long updatedBy) { this.updatedBy = updatedBy; }
}
