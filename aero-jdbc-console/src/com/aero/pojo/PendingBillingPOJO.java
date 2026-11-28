package com.aero.pojo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class PendingBillingPOJO {
    private Long id;
    private String code;
    private Long leaseId;
    private String leaseCode;
    private Long customerId;
    private String customerName;
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private BigDecimal amount;
    private LocalDate billingDate;
    private String status;
    private BigDecimal expectedAmount;
    private LocalDateTime createdAt;
    private Integer daysPending;
    private boolean isIncomplete;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public Long getLeaseId() { return leaseId; }
    public void setLeaseId(Long leaseId) { this.leaseId = leaseId; }

    public String getLeaseCode() { return leaseCode; }
    public void setLeaseCode(String leaseCode) { this.leaseCode = leaseCode; }

    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }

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

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public BigDecimal getExpectedAmount() { return expectedAmount; }
    public void setExpectedAmount(BigDecimal expectedAmount) { this.expectedAmount = expectedAmount; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public Integer getDaysPending() { return daysPending; }
    public void setDaysPending(Integer daysPending) { this.daysPending = daysPending; }

    public boolean isIncomplete() { return isIncomplete; }
    public void setIncomplete(boolean incomplete) { isIncomplete = incomplete; }
}
