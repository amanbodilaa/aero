package com.aero.bo;

import com.aero.enums.ChargeType;
import com.aero.enums.Frequency;
import com.aero.exception.ValidationException;
import com.aero.pojo.LeaseChargePOJO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class LeaseChargeBO {
    private Long id;
    private String code;
    private Long leaseId;
    private ChargeType chargeType;
    private BigDecimal rate;
    private Frequency frequency;
    private LocalDate effectiveDate;
    private LocalDateTime createdAt;
    private Long createdBy;
    private LocalDateTime updatedAt;
    private Long updatedBy;

    public void validate() {
        List<String> errors = new ArrayList<>();
        if (leaseId == null) {
            errors.add("Lease ID is required.");
        }
        if (chargeType == null) {
            errors.add("Charge type is required (Base Lease Rate, Maintenance, Insurance, Other).");
        }
        if (rate == null) {
            errors.add("Rate is required.");
        } else if (rate.compareTo(BigDecimal.ZERO) <= 0) {
            errors.add("Rate must be strictly greater than 0.");
        } else if (rate.scale() > 2) {
            errors.add("Rate can have at most 2 decimal places.");
        }
        if (frequency == null) {
            errors.add("Frequency is required (Daily, Monthly).");
        }
        if (effectiveDate == null) {
            errors.add("Effective date is required.");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    public LeaseChargePOJO toPojo() {
        LeaseChargePOJO p = new LeaseChargePOJO();
        p.setId(id);
        p.setCode(code);
        p.setLeaseId(leaseId);
        p.setChargeType(chargeType != null ? chargeType.getValue() : null);
        p.setRate(rate);
        p.setFrequency(frequency != null ? frequency.getValue() : null);
        p.setEffectiveDate(effectiveDate);
        p.setCreatedAt(createdAt);
        p.setCreatedBy(createdBy);
        p.setUpdatedAt(updatedAt);
        p.setUpdatedBy(updatedBy);
        return p;
    }

    public static LeaseChargeBO fromPojo(LeaseChargePOJO p) {
        if (p == null) return null;
        LeaseChargeBO bo = new LeaseChargeBO();
        bo.setId(p.getId());
        bo.setCode(p.getCode());
        bo.setLeaseId(p.getLeaseId());
        bo.setChargeType(p.getChargeType() != null ? ChargeType.fromString(p.getChargeType()) : null);
        bo.setRate(p.getRate());
        bo.setFrequency(p.getFrequency() != null ? Frequency.fromString(p.getFrequency()) : null);
        bo.setEffectiveDate(p.getEffectiveDate());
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
    public ChargeType getChargeType() { return chargeType; }
    public void setChargeType(ChargeType chargeType) { this.chargeType = chargeType; }
    public BigDecimal getRate() { return rate; }
    public void setRate(BigDecimal rate) { this.rate = rate; }
    public Frequency getFrequency() { return frequency; }
    public void setFrequency(Frequency frequency) { this.frequency = frequency; }
    public LocalDate getEffectiveDate() { return effectiveDate; }
    public void setEffectiveDate(LocalDate effectiveDate) { this.effectiveDate = effectiveDate; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long createdBy) { this.createdBy = createdBy; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public Long getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(Long updatedBy) { this.updatedBy = updatedBy; }
}
