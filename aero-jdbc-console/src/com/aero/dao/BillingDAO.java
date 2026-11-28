package com.aero.dao;

import com.aero.pojo.BillingPOJO;
import com.aero.pojo.PendingBillingPOJO;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;

public interface BillingDAO {
    String insert(Connection conn, BillingPOJO billing);
    BillingPOJO findById(Connection conn, Long id);
    BillingPOJO findByCode(Connection conn, String code);
    List<BillingPOJO> search(Connection conn, String leaseCode, String status, int limit, int offset);
    int countSearch(Connection conn, String leaseCode, String status);
    void update(Connection conn, BillingPOJO billing);
    void updateStatus(Connection conn, Long id, String status, String cancelReason, Long updatedBy);
    List<PendingBillingPOJO> listPending(Connection conn, int limit, int offset);
    int countPending(Connection conn);
    boolean hasBilling(Connection conn, Long leaseId);
    LocalDate lastPeriodEnd(Connection conn, Long leaseId);
    int countIncomplete(Connection conn, Long leaseId);
    boolean findOverlap(Connection conn, Long leaseId, Long excludeBillingId, LocalDate start, LocalDate end);
}
