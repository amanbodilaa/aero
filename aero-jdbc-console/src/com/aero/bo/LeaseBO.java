package com.aero.bo;

import com.aero.enums.LeaseStatus;
import com.aero.enums.ReturnCondition;
import com.aero.exception.ValidationException;
import com.aero.pojo.LeasePOJO;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public class LeaseBO {
    private Long id;
    private String code;
    private Long customerId;
    private String customerName;
    private Long assetId;
    private String assetName;
    private LocalDate startDate;
    private LocalDate endDate;
    private String currency;
    private LeaseStatus status;
    private Long ownerUserId;
    private String ownerName;
    private LocalDate actualReturnDate;
    private ReturnCondition returnCondition;
    private LocalDateTime closedAt;
    private Long closedBy;
    private LocalDateTime createdAt;
    private Long createdBy;
    private LocalDateTime updatedAt;
    private Long updatedBy;

    public void validate() {
        List<String> errors = new ArrayList<>();
        if (customerId == null) {
            errors.add("Customer is required.");
        }
        if (assetId == null) {
            errors.add("Asset is required.");
        }
        if (startDate == null) {
            errors.add("Start date is required.");
        }
        if (endDate == null) {
            errors.add("End date is required.");
        }
        if (startDate != null && endDate != null && !endDate.isAfter(startDate)) {
            errors.add("End date must be strictly after start date.");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    public void validateClose() {
        List<String> errors = new ArrayList<>();
        if (actualReturnDate == null) {
            errors.add("Actual return date is required.");
        } else if (startDate != null && actualReturnDate.isBefore(startDate)) {
            errors.add("Actual return date cannot be before lease start date.");
        } else if (actualReturnDate.isAfter(LocalDate.now())) {
            errors.add("Actual return date cannot be in the future.");
        }
        if (returnCondition == null) {
            errors.add("Return condition is required (Good, Minor Damage, Major Damage).");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    public long durationDays(boolean inclusive) {
        if (startDate == null || endDate == null) return 0;
        long days = ChronoUnit.DAYS.between(startDate, endDate);
        return inclusive ? days + 1 : days;
    }

    public int durationMonths() {
        if (startDate == null || endDate == null) return 0;
        Period p = Period.between(startDate, endDate);
        return p.getYears() * 12 + p.getMonths();
    }

    public boolean canMoveTo(LeaseStatus targetStatus) {
        if (targetStatus == null) return false;
        // Closure is the only allowed manual move
        if (targetStatus == LeaseStatus.CLOSED) {
            return this.status != LeaseStatus.CLOSED;
        }
        return false;
    }

    public LeasePOJO toPojo() {
        LeasePOJO p = new LeasePOJO();
        p.setId(id);
        p.setCode(code);
        p.setCustomerId(customerId);
        p.setCustomerName(customerName);
        p.setAssetId(assetId);
        p.setAssetName(assetName);
        p.setStartDate(startDate);
        p.setEndDate(endDate);
        p.setCurrency(currency != null ? currency : "USD");
        p.setStatus(status != null ? status.getValue() : "Draft");
        p.setOwnerUserId(ownerUserId);
        p.setOwnerName(ownerName);
        p.setActualReturnDate(actualReturnDate);
        p.setReturnCondition(returnCondition != null ? returnCondition.getValue() : null);
        p.setClosedAt(closedAt);
        p.setClosedBy(closedBy);
        p.setCreatedAt(createdAt);
        p.setCreatedBy(createdBy);
        p.setUpdatedAt(updatedAt);
        p.setUpdatedBy(updatedBy);
        return p;
    }

    public static LeaseBO fromPojo(LeasePOJO p) {
        if (p == null) return null;
        LeaseBO bo = new LeaseBO();
        bo.setId(p.getId());
        bo.setCode(p.getCode());
        bo.setCustomerId(p.getCustomerId());
        bo.setCustomerName(p.getCustomerName());
        bo.setAssetId(p.getAssetId());
        bo.setAssetName(p.getAssetName());
        bo.setStartDate(p.getStartDate());
        bo.setEndDate(p.getEndDate());
        bo.setCurrency(p.getCurrency());
        bo.setStatus(p.getStatus() != null ? LeaseStatus.fromString(p.getStatus()) : LeaseStatus.DRAFT);
        bo.setOwnerUserId(p.getOwnerUserId());
        bo.setOwnerName(p.getOwnerName());
        bo.setActualReturnDate(p.getActualReturnDate());
        bo.setReturnCondition(p.getReturnCondition() != null ? ReturnCondition.fromString(p.getReturnCondition()) : null);
        bo.setClosedAt(p.getClosedAt());
        bo.setClosedBy(p.getClosedBy());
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
    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public Long getAssetId() { return assetId; }
    public void setAssetId(Long assetId) { this.assetId = assetId; }
    public String getAssetName() { return assetName; }
    public void setAssetName(String assetName) { this.assetName = assetName; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public LeaseStatus getStatus() { return status; }
    public void setStatus(LeaseStatus status) { this.status = status; }
    public Long getOwnerUserId() { return ownerUserId; }
    public void setOwnerUserId(Long ownerUserId) { this.ownerUserId = ownerUserId; }
    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
    public LocalDate getActualReturnDate() { return actualReturnDate; }
    public void setActualReturnDate(LocalDate actualReturnDate) { this.actualReturnDate = actualReturnDate; }
    public ReturnCondition getReturnCondition() { return returnCondition; }
    public void setReturnCondition(ReturnCondition returnCondition) { this.returnCondition = returnCondition; }
    public LocalDateTime getClosedAt() { return closedAt; }
    public void setClosedAt(LocalDateTime closedAt) { this.closedAt = closedAt; }
    public Long getClosedBy() { return closedBy; }
    public void setClosedBy(Long closedBy) { this.closedBy = closedBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long createdBy) { this.createdBy = createdBy; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public Long getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(Long updatedBy) { this.updatedBy = updatedBy; }
}
