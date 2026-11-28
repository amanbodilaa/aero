package com.aero.dao;

import com.aero.pojo.BillingStatusHistoryPOJO;
import java.sql.Connection;
import java.util.List;

public interface BillingHistoryDAO {
    void insert(Connection conn, BillingStatusHistoryPOJO history);
    List<BillingStatusHistoryPOJO> listByBilling(Connection conn, Long billingId);
}
