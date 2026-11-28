package com.aero.bo;

import com.aero.exception.ValidationException;
import com.aero.pojo.BillingCorrectionPOJO;

import java.time.LocalDateTime;

public class BillingCorrectionBO {
    private Long id;
    private Long billingId;
    private String reason;
    private String oldValues;
    private String newValues;
    private Long correctedBy;
    private String correctorName;
    private LocalDateTime correctedAt;

    public void validate() {
        if (reason == null || reason.trim().isEmpty()) {
            throw new ValidationException("Correction reason is required and cannot be blank.");
        }
        if (billingId == null) {
            throw new ValidationException("Billing ID is required.");
        }
    }

    public BillingCorrectionPOJO toPojo() {
        BillingCorrectionPOJO p = new BillingCorrectionPOJO();
        p.setId(id);
        p.setBillingId(billingId);
        p.setReason(reason != null ? reason.trim() : null);
        p.setOldValues(oldValues);
        p.setNewValues(newValues);
        p.setCorrectedBy(correctedBy);
        p.setCorrectorName(correctorName);
        p.setCorrectedAt(correctedAt);
        return p;
    }

    public static BillingCorrectionBO fromPojo(BillingCorrectionPOJO p) {
        if (p == null) return null;
        BillingCorrectionBO bo = new BillingCorrectionBO();
        bo.setId(p.getId());
        bo.setBillingId(p.getBillingId());
        bo.setReason(p.getReason());
        bo.setOldValues(p.getOldValues());
        bo.setNewValues(p.getNewValues());
        bo.setCorrectedBy(p.getCorrectedBy());
        bo.setCorrectorName(p.getCorrectorName());
        bo.setCorrectedAt(p.getCorrectedAt());
        return bo;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getBillingId() { return billingId; }
    public void setBillingId(Long billingId) { this.billingId = billingId; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getOldValues() { return oldValues; }
    public void setOldValues(String oldValues) { this.oldValues = oldValues; }
    public String getNewValues() { return newValues; }
    public void setNewValues(String newValues) { this.newValues = newValues; }
    public Long getCorrectedBy() { return correctedBy; }
    public void setCorrectedBy(Long correctedBy) { this.correctedBy = correctedBy; }
    public String getCorrectorName() { return correctorName; }
    public void setCorrectorName(String correctorName) { this.correctorName = correctorName; }
    public LocalDateTime getCorrectedAt() { return correctedAt; }
    public void setCorrectedAt(LocalDateTime correctedAt) { this.correctedAt = correctedAt; }
}
