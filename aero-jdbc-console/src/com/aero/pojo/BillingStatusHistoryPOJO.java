package com.aero.pojo;

import java.time.LocalDateTime;

public class BillingStatusHistoryPOJO {
    private Long id;
    private Long billingId;
    private String fromStatus;
    private String toStatus;
    private LocalDateTime changedAt;
    private Long changedBy;
    private String changerName;
    private String reason;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getBillingId() { return billingId; }
    public void setBillingId(Long billingId) { this.billingId = billingId; }

    public String getFromStatus() { return fromStatus; }
    public void setFromStatus(String fromStatus) { this.fromStatus = fromStatus; }

    public String getToStatus() { return toStatus; }
    public void setToStatus(String toStatus) { this.toStatus = toStatus; }

    public LocalDateTime getChangedAt() { return changedAt; }
    public void setChangedAt(LocalDateTime changedAt) { this.changedAt = changedAt; }

    public Long getChangedBy() { return changedBy; }
    public void setChangedBy(Long changedBy) { this.changedBy = changedBy; }

    public String getChangerName() { return changerName; }
    public void setChangerName(String changerName) { this.changerName = changerName; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
