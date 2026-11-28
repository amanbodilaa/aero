package com.aero.pojo;

import java.time.LocalDateTime;

public class BillingCorrectionPOJO {
    private Long id;
    private Long billingId;
    private String reason;
    private String oldValues;
    private String newValues;
    private Long correctedBy;
    private String correctorName;
    private LocalDateTime correctedAt;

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
