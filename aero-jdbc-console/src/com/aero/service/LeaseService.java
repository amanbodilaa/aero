package com.aero.service;

import com.aero.dao.AssetDAO;
import com.aero.dao.BillingDAO;
import com.aero.dao.CustomerDAO;
import com.aero.dao.JobDAO;
import com.aero.dao.LeaseDAO;
import com.aero.dao.LeaseHistoryDAO;
import com.aero.dao.SettingsDAO;
import com.aero.dao.impl.AssetDAOImpl;
import com.aero.dao.impl.BillingDAOImpl;
import com.aero.dao.impl.CustomerDAOImpl;
import com.aero.dao.impl.JobDAOImpl;
import com.aero.dao.impl.LeaseDAOImpl;
import com.aero.dao.impl.LeaseHistoryDAOImpl;
import com.aero.dao.impl.SettingsDAOImpl;
import com.aero.enums.Permission;
import com.aero.exception.BusinessRuleException;
import com.aero.pojo.AssetPOJO;
import com.aero.pojo.CustomerPOJO;
import com.aero.pojo.LeaseOverviewPOJO;
import com.aero.pojo.LeasePOJO;
import com.aero.pojo.LeaseStatusHistoryPOJO;
import com.aero.util.JsonLite;
import com.aero.util.Session;
import com.aero.util.TransactionManager;

import java.time.LocalDate;
import java.util.List;

public class LeaseService {
    private final LeaseDAO leaseDAO = new LeaseDAOImpl();
    private final LeaseHistoryDAO leaseHistoryDAO = new LeaseHistoryDAOImpl();
    private final CustomerDAO customerDAO = new CustomerDAOImpl();
    private final AssetDAO assetDAO = new AssetDAOImpl();
    private final BillingDAO billingDAO = new BillingDAOImpl();
    private final SettingsDAO settingsDAO = new SettingsDAOImpl();
    private final JobDAO jobDAO = new JobDAOImpl();
    private final AuditService auditService = new AuditService();

    public String create(LeasePOJO lease) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.LEASE_CREATE);

            // 1. Confirm customer is Active
            CustomerPOJO customer = customerDAO.findById(conn, lease.getCustomerId());
            if (customer == null || !"Active".equalsIgnoreCase(customer.getStatus())) {
                throw new BusinessRuleException("Customer is not active or does not exist.");
            }

            // 2. Confirm asset is Available
            AssetPOJO asset = assetDAO.findById(conn, lease.getAssetId());
            if (asset == null || !"Available".equalsIgnoreCase(asset.getStatus())) {
                throw new BusinessRuleException("Asset is not Available (current status: " + (asset != null ? asset.getStatus() : "null") + ").");
            }

            // 3. Overlap check
            if (leaseDAO.findOverlap(conn, lease.getAssetId(), null, lease.getStartDate(), lease.getEndDate())) {
                throw new BusinessRuleException("This asset already has an open lease that overlaps these dates.");
            }

            // 4. Default currency and owner
            String defCurrency = settingsDAO.getString(conn, "currency", "USD");
            lease.setCurrency(defCurrency);
            lease.setOwnerUserId(Session.getUserId());
            lease.setStatus("Draft");
            lease.setCreatedBy(Session.getUserId());
            lease.setUpdatedBy(Session.getUserId());

            String code = leaseDAO.insert(conn, lease);

            // 5. History row
            LeaseStatusHistoryPOJO hist = new LeaseStatusHistoryPOJO();
            hist.setLeaseId(lease.getId());
            hist.setFromStatus(null);
            hist.setToStatus("Draft");
            hist.setChangedBy(Session.getUserId());
            hist.setNote("Lease created");
            leaseHistoryDAO.insert(conn, hist);

            // 6. Refresh lease status if starting today or earlier
            jobDAO.refreshStatuses(conn, LocalDate.now());

            auditService.record(conn, "Create", "Lease", lease.getId(), code, null,
                JsonLite.create().put("customer_id", customer.getId()).put("asset_id", asset.getId())
                        .put("start_date", lease.getStartDate().toString()).put("end_date", lease.getEndDate().toString()).toJson(),
                "New lease created in Draft");

            return code;
        });
    }

    public List<LeaseOverviewPOJO> search(String code, String customer, String asset, String status, LocalDate fromDate, LocalDate toDate, int limit, int offset) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.LEASE_VIEW);
            return leaseDAO.search(conn, code, customer, asset, status, fromDate, toDate, limit, offset);
        });
    }

    public int countSearch(String code, String customer, String asset, String status, LocalDate fromDate, LocalDate toDate) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.LEASE_VIEW);
            return leaseDAO.countSearch(conn, code, customer, asset, status, fromDate, toDate);
        });
    }

    public LeasePOJO findById(Long id) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.LEASE_VIEW);
            return leaseDAO.findById(conn, id);
        });
    }

    public LeasePOJO findByCode(String code) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.LEASE_VIEW);
            return leaseDAO.findByCode(conn, code);
        });
    }

    public List<LeaseStatusHistoryPOJO> getHistory(Long leaseId) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.LEASE_VIEW);
            return leaseHistoryDAO.listByLease(conn, leaseId);
        });
    }

    public void update(LeasePOJO lease, String reason) {
        TransactionManager.runVoid(conn -> {
            auditService.checkPermission(conn, Permission.LEASE_UPDATE);
            LeasePOJO old = leaseDAO.findById(conn, lease.getId());
            if (old == null) {
                throw new BusinessRuleException("Lease not found.");
            }
            if ("Closed".equalsIgnoreCase(old.getStatus())) {
                throw new BusinessRuleException("A closed lease cannot be updated.");
            }

            // Customer and asset locked once any billing record exists
            boolean hasBilling = billingDAO.hasBilling(conn, lease.getId());
            if (hasBilling) {
                if (!old.getCustomerId().equals(lease.getCustomerId())) {
                    throw new BusinessRuleException("Customer cannot be changed once billing records exist for this lease.");
                }
                if (!old.getAssetId().equals(lease.getAssetId())) {
                    throw new BusinessRuleException("Asset cannot be changed once billing records exist for this lease.");
                }
            }

            // Overlap re-check if asset or dates changed
            if (!old.getAssetId().equals(lease.getAssetId()) ||
                !old.getStartDate().equals(lease.getStartDate()) ||
                !old.getEndDate().equals(lease.getEndDate())) {
                if (leaseDAO.findOverlap(conn, lease.getAssetId(), lease.getId(), lease.getStartDate(), lease.getEndDate())) {
                    throw new BusinessRuleException("The updated dates overlap with another open lease on this asset.");
                }
            }

            // New end date not before last billed period
            LocalDate lastBilledEnd = billingDAO.lastPeriodEnd(conn, lease.getId());
            if (lastBilledEnd != null && lease.getEndDate().isBefore(lastBilledEnd)) {
                throw new BusinessRuleException("New end date (" + lease.getEndDate() + ") cannot be before the last billed period end (" + lastBilledEnd + ").");
            }

            lease.setUpdatedBy(Session.getUserId());
            leaseDAO.update(conn, lease);

            jobDAO.refreshStatuses(conn, LocalDate.now());

            auditService.record(conn, "Update", "Lease", lease.getId(), old.getCode(),
                JsonLite.create().put("start_date", old.getStartDate().toString()).put("end_date", old.getEndDate().toString()).toJson(),
                JsonLite.create().put("start_date", lease.getStartDate().toString()).put("end_date", lease.getEndDate().toString()).toJson(),
                reason != null ? reason : "Lease dates updated");
        });
    }

    public void close(Long leaseId, LocalDate actualReturnDate, String returnCondition, String note) {
        TransactionManager.runVoid(conn -> {
            auditService.checkPermission(conn, Permission.LEASE_CLOSE);
            LeasePOJO old = leaseDAO.findById(conn, leaseId);
            if (old == null) {
                throw new BusinessRuleException("Lease not found.");
            }
            if ("Closed".equalsIgnoreCase(old.getStatus())) {
                throw new BusinessRuleException("This lease is already closed.");
            }

            // Check closure blocker: Draft billing or missing amount/date
            int incompleteBilling = billingDAO.countIncomplete(conn, leaseId);
            if (incompleteBilling > 0) {
                throw new BusinessRuleException("Cannot close lease: " + incompleteBilling + " incomplete or draft billing record(s) exist.");
            }

            // Close lease
            leaseDAO.close(conn, leaseId, actualReturnDate, returnCondition, Session.getUserId());

            // Status history
            LeaseStatusHistoryPOJO hist = new LeaseStatusHistoryPOJO();
            hist.setLeaseId(leaseId);
            hist.setFromStatus(old.getStatus());
            hist.setToStatus("Closed");
            hist.setChangedBy(Session.getUserId());
            hist.setNote(note != null ? note : "Asset returned and lease closed (" + returnCondition + ")");
            leaseHistoryDAO.insert(conn, hist);

            // Asset status update
            // Major Damage -> Under Maintenance; Good / Minor Damage -> Available
            String newAssetStatus = "Major Damage".equalsIgnoreCase(returnCondition) ? "Under Maintenance" : "Available";
            assetDAO.setStatus(conn, old.getAssetId(), newAssetStatus, Session.getUserId());

            auditService.record(conn, "Status Change", "Lease", leaseId, old.getCode(),
                JsonLite.create().put("status", old.getStatus()).toJson(),
                JsonLite.create().put("status", "Closed").put("return_condition", returnCondition).put("asset_status", newAssetStatus).toJson(),
                "Lease closed with condition " + returnCondition);
        });
    }

    public List<LeaseOverviewPOJO> listOverdue(int limit, int offset) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.LEASE_OVERDUE_VIEW);
            return leaseDAO.listOverdue(conn, limit, offset);
        });
    }

    public int countOverdue() {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.LEASE_OVERDUE_VIEW);
            return leaseDAO.countOverdue(conn);
        });
    }
}
