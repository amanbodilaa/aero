package com.aero.bo;

import com.aero.enums.BillingStatus;
import com.aero.exception.ValidationException;
import com.aero.pojo.BillingPOJO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class BillingRecordBO {
    private Long id;
    private String code;
    private Long leaseId;
    private String leaseCode;
    private String customerName;
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private BigDecimal amount;
    private LocalDate billingDate;
    private BillingStatus status;
    private BigDecimal expectedAmount;
    private BigDecimal variance;
    private String cancellationReason;
    private LocalDateTime createdAt;
    private Long createdBy;
    private LocalDateTime updatedAt;
    private Long updatedBy;

    public void validate() {
        List<String> errors = new ArrayList<>();
        if (leaseId == null) {
            errors.add("Lease ID is required.");
        }
        if (periodStart == null) {
            errors.add("Period start date is required.");
        }
        if (periodEnd == null) {
            errors.add("Period end date is required.");
        }
        if (periodStart != null && periodEnd != null && periodEnd.isBefore(periodStart)) {
            errors.add("Period end date cannot be before period start date.");
        }
        if (amount != null) {
            if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                errors.add("Billing amount must be strictly greater than 0.");
            } else if (amount.scale() > 2) {
                errors.add("Billing amount can have at most 2 decimal places.");
            }
        }
        if (status != null && status != BillingStatus.DRAFT && status != BillingStatus.CANCELLED) {
            if (amount == null) {
                errors.add("Amount is required before advancing past Draft.");
            }
            if (billingDate == null) {
                errors.add("Billing date is required before advancing past Draft.");
            }
        }
        if (status == BillingStatus.CANCELLED) {
            if (cancellationReason == null || cancellationReason.trim().isEmpty()) {
                errors.add("Cancellation reason is required when cancelling a billing record.");
            }
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    public boolean canMoveTo(BillingStatus target) {
        if (target == null) return false;
        if (this.status == BillingStatus.CLOSED || this.status == BillingStatus.CANCELLED) {
            return false; // read-only final states
        }
        if (target == BillingStatus.CANCELLED) {
            return this.status == BillingStatus.DRAFT || this.status == BillingStatus.PENDING;
        }
        if (this.status == BillingStatus.DRAFT) {
            return target == BillingStatus.PENDING;
        }
        if (this.status == BillingStatus.PENDING) {
            return target == BillingStatus.INVOICED;
        }
        if (this.status == BillingStatus.INVOICED) {
            return target == BillingStatus.CLOSED;
        }
        return false;
    }

    public BillingPOJO toPojo() {
        BillingPOJO p = new BillingPOJO();
        p.setId(id);
        p.setCode(code);
        p.setLeaseId(leaseId);
        p.setLeaseCode(leaseCode);
        p.setCustomerName(customerName);
        p.setPeriodStart(periodStart);
        p.setPeriodEnd(periodEnd);
        p.setAmount(amount);
        p.setBillingDate(billingDate);
        p.setStatus(status != null ? status.getValue() : "Draft");
        p.setExpectedAmount(expectedAmount);
        p.setVariance(variance);
        p.setCancellationReason(cancellationReason);
        p.setCreatedAt(createdAt);
        p.setCreatedBy(createdBy);
        p.setUpdatedAt(updatedAt);
        p.setUpdatedBy(updatedBy);
        return p;
    }

    public static BillingRecordBO fromPojo(BillingPOJO p) {
        if (p == null) return null;
        BillingRecordBO bo = new BillingRecordBO();
        bo.setId(p.getId());
        bo.setCode(p.getCode());
        bo.setLeaseId(p.getLeaseId());
        bo.setLeaseCode(p.getLeaseCode());
        bo.setCustomerName(p.getCustomerName());
        bo.setPeriodStart(p.getPeriodStart());
        bo.setPeriodEnd(p.getPeriodEnd());
        bo.setAmount(p.getAmount());
        bo.setBillingDate(p.getBillingDate());
        bo.setStatus(p.getStatus() != null ? BillingStatus.fromString(p.getStatus()) : BillingStatus.DRAFT);
        bo.setExpectedAmount(p.getExpectedAmount());
        bo.setVariance(p.getVariance());
        bo.setCancellationReason(p.getCancellationReason());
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
    public Long getLeaseId() { return leaseId; }
    public void setLeaseId(Long leaseId) { this.leaseId = leaseId; }
    public String getLeaseCode() { return leaseCode; }
    public void setLeaseCode(String leaseCode) { this.leaseCode = leaseCode; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public LocalDate getPeriodStart() { return periodStart; }
    public void setPeriodStart(LocalDate periodStart) { this.periodStart = periodStart; }
    public LocalDate getPeriodEnd() { return periodEnd; }
    public void setPeriodEnd(LocalDate periodEnd) { this.periodEnd = periodEnd; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public LocalDate getBillingDate() { return billingDate; }
    public void setBillingDate(LocalDate billingDate) { this.billingDate = billingDate; }
    public BillingStatus getStatus() { return status; }
    public void setStatus(BillingStatus status) { this.status = status; }
    public BigDecimal getExpectedAmount() { return expectedAmount; }
    public void setExpectedAmount(BigDecimal expectedAmount) { this.expectedAmount = expectedAmount; }
    public BigDecimal getVariance() { return variance; }
    public void setVariance(BigDecimal variance) { this.variance = variance; }
    public String getCancellationReason() { return cancellationReason; }
    public void setCancellationReason(String cancellationReason) { this.cancellationReason = cancellationReason; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long createdBy) { this.createdBy = createdBy; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public Long getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(Long updatedBy) { this.updatedBy = updatedBy; }
}
