package com.aero.service;

import com.aero.dao.BillingDAO;
import com.aero.dao.ChargeDAO;
import com.aero.dao.LeaseDAO;
import com.aero.dao.impl.BillingDAOImpl;
import com.aero.dao.impl.ChargeDAOImpl;
import com.aero.dao.impl.LeaseDAOImpl;
import com.aero.enums.Permission;
import com.aero.exception.BusinessRuleException;
import com.aero.pojo.LeaseChargePOJO;
import com.aero.pojo.LeasePOJO;
import com.aero.util.JsonLite;
import com.aero.util.Session;
import com.aero.util.TransactionManager;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class ChargeService {
    private final ChargeDAO chargeDAO = new ChargeDAOImpl();
    private final LeaseDAO leaseDAO = new LeaseDAOImpl();
    private final BillingDAO billingDAO = new BillingDAOImpl();
    private final AuditService auditService = new AuditService();

    public String saveCharge(LeaseChargePOJO charge) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.CHARGE_CREATE);

            LeasePOJO lease = leaseDAO.findById(conn, charge.getLeaseId());
            if (lease == null) {
                throw new BusinessRuleException("Lease not found.");
            }
            if ("Closed".equalsIgnoreCase(lease.getStatus())) {
                throw new BusinessRuleException("Charges cannot be added to a closed lease.");
            }
            if (charge.getEffectiveDate().isBefore(lease.getStartDate())) {
                throw new BusinessRuleException("Effective date (" + charge.getEffectiveDate() + ") cannot be before lease start date (" + lease.getStartDate() + ").");
            }

            // Check if charge of this type already exists on this lease
            LeaseChargePOJO existing = chargeDAO.findByLeaseAndType(conn, charge.getLeaseId(), charge.getChargeType());
            if (existing != null) {
                // If billing records already exist for this lease, existing charge cannot be modified in place
                if (billingDAO.hasBilling(conn, charge.getLeaseId())) {
                    throw new BusinessRuleException("Charge rates cannot be modified once billing records exist for this lease.");
                }

                charge.setId(existing.getId());
                charge.setCode(existing.getCode());
                charge.setUpdatedBy(Session.getUserId());
                chargeDAO.update(conn, charge);

                auditService.record(conn, "Update", "Charge", existing.getId(), existing.getCode(),
                    JsonLite.create().put("rate", existing.getRate()).put("frequency", existing.getFrequency()).toJson(),
                    JsonLite.create().put("rate", charge.getRate()).put("frequency", charge.getFrequency()).toJson(),
                    "Charge updated for type " + charge.getChargeType());

                return existing.getCode();
            } else {
                // For a new charge on a lease that already has billing, the effective date cannot antedate the latest billed period
                LocalDate lastBilled = billingDAO.lastPeriodEnd(conn, charge.getLeaseId());
                if (lastBilled != null && !charge.getEffectiveDate().isAfter(lastBilled)) {
                    throw new BusinessRuleException("Effective date (" + charge.getEffectiveDate() + ") must be after the latest billed period end date (" + lastBilled + ").");
                }

                charge.setCreatedBy(Session.getUserId());
                charge.setUpdatedBy(Session.getUserId());
                String code = chargeDAO.insert(conn, charge);

                auditService.record(conn, "Create", "Charge", charge.getId(), code, null,
                    JsonLite.create().put("type", charge.getChargeType()).put("rate", charge.getRate()).put("frequency", charge.getFrequency()).toJson(),
                    "New charge recorded for lease " + lease.getCode());

                return code;
            }
        });
    }

    public List<LeaseChargePOJO> listByLease(Long leaseId) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.CHARGE_VIEW);
            return chargeDAO.listByLease(conn, leaseId);
        });
    }

    public BigDecimal calculateExpected(Long leaseId, LocalDate start, LocalDate end) {
        return TransactionManager.run(conn -> {
            auditService.checkPermission(conn, Permission.CHARGE_VIEW);
            return chargeDAO.expectedAmount(conn, leaseId, start, end);
        });
    }
}
