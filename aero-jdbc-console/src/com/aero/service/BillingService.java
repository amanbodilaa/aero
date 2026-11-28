package com.aero.service;

import com.aero.dao.BillingCorrectionDAO;
import com.aero.dao.BillingDAO;
import com.aero.dao.BillingHistoryDAO;
import com.aero.dao.ChargeDAO;
import com.aero.dao.LeaseDAO;
import com.aero.dao.impl.BillingCorrectionDAOImpl;
import com.aero.dao.impl.BillingDAOImpl;
import com.aero.dao.impl.BillingHistoryDAOImpl;
import com.aero.dao.impl.ChargeDAOImpl;
import com.aero.dao.impl.LeaseDAOImpl;
import com.aero.enums.Permission;
import com.aero.exception.BusinessRuleException;
import com.aero.pojo.BillingCorrectionPOJO;
import com.aero.pojo.BillingPOJO;
import com.aero.pojo.BillingStatusHistoryPOJO;
import com.aero.pojo.LeasePOJO;
import com.aero.pojo.PendingBillingPOJO;
import com.aero.util.CsvWriter;
import com.aero.util.JsonLite;
import com.aero.util.Session;
import com.aero.util.TransactionManager;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class BillingService {
    private final BillingDAO billingDAO = new BillingDAOImpl();
    private final BillingHistoryDAO billingHistoryDAO = new BillingHistoryDAOImpl();
    private final BillingCorrectionDAO billingCorrectionDAO = new BillingCorrectionDAOImpl();
    private final LeaseDAO leaseDAO = new LeaseDAOImpl();
    private final ChargeDAO chargeDAO = new ChargeDAOImpl();
    private final AuditService auditService = new AuditService();

    public String create(BillingPOJO b) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.BILLING_CREATE);

            LeasePOJO lease = leaseDAO.findById(conn, b.getLeaseId());
            if (lease == null) {
                throw new BusinessRuleException("Lease not found.");
            }
            // Rule: Billing needs lease Active, Due for Return, Overdue or Closed
            String lStatus = lease.getStatus();
            if (!("Active".equalsIgnoreCase(lStatus) || "Due for Return".equalsIgnoreCase(lStatus) ||
                  "Overdue".equalsIgnoreCase(lStatus) || "Closed".equalsIgnoreCase(lStatus))) {
                throw new BusinessRuleException("Billing records can only be created for Active, Due for Return, Overdue, or Closed leases (lease status is " + lStatus + ").");
            }

            // Period inside lease dates
            if (b.getPeriodStart().isBefore(lease.getStartDate()) || b.getPeriodEnd().isAfter(lease.getEndDate())) {
                throw new BusinessRuleException("Billing period (" + b.getPeriodStart() + " to " + b.getPeriodEnd() + ") must fall within lease dates (" + lease.getStartDate() + " to " + lease.getEndDate() + ").");
            }

            // No overlap with existing non-cancelled billing on same lease
            if (billingDAO.findOverlap(conn, b.getLeaseId(), null, b.getPeriodStart(), b.getPeriodEnd())) {
                throw new BusinessRuleException("A billing record already covers part of this period for this lease.");
            }

            // Snapshot expected billing
            BigDecimal expected = chargeDAO.expectedAmount(conn, b.getLeaseId(), b.getPeriodStart(), b.getPeriodEnd());
            b.setExpectedAmount(expected);
            b.setStatus("Draft");
            b.setCreatedBy(Session.getUserId());
            b.setUpdatedBy(Session.getUserId());

            String code = billingDAO.insert(conn, b);

            // History
            BillingStatusHistoryPOJO hist = new BillingStatusHistoryPOJO();
            hist.setBillingId(b.getId());
            hist.setFromStatus(null);
            hist.setToStatus("Draft");
            hist.setChangedBy(Session.getUserId());
            hist.setReason("Billing record created");
            billingHistoryDAO.insert(conn, hist);

            auditService.record(conn, "Create", "Billing", b.getId(), code, null,
                JsonLite.create().put("status", "Draft").put("expected_amount", expected).put("amount", b.getAmount()).toJson(),
                "New billing record created");

            return code;
        });
    }

    public List<BillingPOJO> search(String leaseCode, String status, int limit, int offset) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.BILLING_VIEW);
            return billingDAO.search(conn, leaseCode, status, limit, offset);
        });
    }

    public int countSearch(String leaseCode, String status) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.BILLING_VIEW);
            return billingDAO.countSearch(conn, leaseCode, status);
        });
    }

    public BillingPOJO findById(Long id) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.BILLING_VIEW);
            return billingDAO.findById(conn, id);
        });
    }

    public BillingPOJO findByCode(String code) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.BILLING_VIEW);
            return billingDAO.findByCode(conn, code);
        });
    }

    public List<BillingStatusHistoryPOJO> getHistory(Long billingId) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.BILLING_VIEW);
            return billingHistoryDAO.listByBilling(conn, billingId);
        });
    }

    public List<BillingCorrectionPOJO> getCorrections(Long billingId) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.BILLING_VIEW);
            return billingCorrectionDAO.listByBilling(conn, billingId);
        });
    }

    public void updateStatus(Long billingId, String targetStatus, String reason) {
        TransactionManager.runVoid(conn -> {
            auditService.checkPermission(conn, Permission.BILLING_STATUS_UPDATE);
            BillingPOJO old = billingDAO.findById(conn, billingId);
            if (old == null) {
                throw new BusinessRuleException("Billing record not found.");
            }

            if ("Closed".equalsIgnoreCase(old.getStatus()) || "Cancelled".equalsIgnoreCase(old.getStatus())) {
                throw new BusinessRuleException("Closed or Cancelled billing records cannot change status.");
            }

            if ("Cancelled".equalsIgnoreCase(targetStatus)) {
                if (reason == null || reason.trim().isEmpty()) {
                    throw new BusinessRuleException("A reason is required to cancel a billing record.");
                }
            } else {
                // Must be complete if advancing past Draft
                if ("Draft".equalsIgnoreCase(old.getStatus()) && (old.getAmount() == null || old.getBillingDate() == null)) {
                    throw new BusinessRuleException("Amount and billing date are required before this status.");
                }
            }

            billingDAO.updateStatus(conn, billingId, targetStatus, reason, Session.getUserId());

            BillingStatusHistoryPOJO hist = new BillingStatusHistoryPOJO();
            hist.setBillingId(billingId);
            hist.setFromStatus(old.getStatus());
            hist.setToStatus(targetStatus);
            hist.setChangedBy(Session.getUserId());
            hist.setReason(reason);
            billingHistoryDAO.insert(conn, hist);

            auditService.record(conn, "Status Change", "Billing", billingId, old.getCode(),
                JsonLite.create().put("status", old.getStatus()).toJson(),
                JsonLite.create().put("status", targetStatus).toJson(),
                reason != null ? reason : "Status changed to " + targetStatus);
        });
    }

    public void correct(Long billingId, BigDecimal newAmount, LocalDate newBillingDate, String reason) {
        TransactionManager.runVoid(conn -> {
            auditService.checkPermission(conn, Permission.BILLING_CORRECT);

            BillingPOJO old = billingDAO.findById(conn, billingId);
            if (old == null) {
                throw new BusinessRuleException("Billing record not found.");
            }
            if ("Closed".equalsIgnoreCase(old.getStatus()) || "Cancelled".equalsIgnoreCase(old.getStatus())) {
                throw new BusinessRuleException("Corrections are only allowed on Draft, Pending, or Invoiced records.");
            }
            if (reason == null || reason.trim().isEmpty()) {
                throw new BusinessRuleException("A reason is required to make a billing correction.");
            }

            // Recalculate expected amount
            BigDecimal newExpected = chargeDAO.expectedAmount(conn, old.getLeaseId(), old.getPeriodStart(), old.getPeriodEnd());

            BillingPOJO updated = new BillingPOJO();
            updated.setId(billingId);
            updated.setPeriodStart(old.getPeriodStart());
            updated.setPeriodEnd(old.getPeriodEnd());
            updated.setAmount(newAmount != null ? newAmount : old.getAmount());
            updated.setBillingDate(newBillingDate != null ? newBillingDate : old.getBillingDate());
            updated.setExpectedAmount(newExpected);
            updated.setUpdatedBy(Session.getUserId());
            billingDAO.update(conn, updated);

            // Record correction
            BillingCorrectionPOJO corr = new BillingCorrectionPOJO();
            corr.setBillingId(billingId);
            corr.setReason(reason);
            corr.setOldValues(JsonLite.create().put("amount", old.getAmount()).put("billing_date", old.getBillingDate() != null ? old.getBillingDate().toString() : null).toJson());
            corr.setNewValues(JsonLite.create().put("amount", updated.getAmount()).put("billing_date", updated.getBillingDate() != null ? updated.getBillingDate().toString() : null).toJson());
            corr.setCorrectedBy(Session.getUserId());
            billingCorrectionDAO.insert(conn, corr);

            auditService.record(conn, "Correction", "Billing", billingId, old.getCode(),
                corr.getOldValues(), corr.getNewValues(), reason);
        });
    }

    public List<PendingBillingPOJO> listPending(int limit, int offset) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.BILLING_PENDING_VIEW);
            return billingDAO.listPending(conn, limit, offset);
        });
    }

    public int countPending() {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.BILLING_PENDING_VIEW);
            return billingDAO.countPending(conn);
        });
    }

    public File exportPendingCsv() throws IOException {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.BILLING_EXPORT);
            List<PendingBillingPOJO> list = billingDAO.listPending(conn, 10000, 0);

            List<String> headers = Arrays.asList("Billing Code", "Lease Code", "Customer", "Period Start", "Period End", "Amount", "Billing Date", "Status", "Days Pending", "Incomplete");
            List<List<String>> rows = new ArrayList<>();
            for (PendingBillingPOJO p : list) {
                rows.add(Arrays.asList(
                    p.getCode(),
                    p.getLeaseCode(),
                    p.getCustomerName(),
                    p.getPeriodStart() != null ? p.getPeriodStart().toString() : "",
                    p.getPeriodEnd() != null ? p.getPeriodEnd().toString() : "",
                    p.getAmount() != null ? p.getAmount().toPlainString() : "",
                    p.getBillingDate() != null ? p.getBillingDate().toString() : "",
                    p.getStatus(),
                    String.valueOf(p.getDaysPending()),
                    p.isIncomplete() ? "YES" : "NO"
                ));
            }
            File file = CsvWriter.writeCsv("pending-billing", headers, rows);
            auditService.record(conn, "Export", "Billing", null, null, null, null, "Exported " + rows.size() + " pending billing records to CSV");
            return file;
        });
    }
}
