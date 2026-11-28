package com.aero.dao;

import com.aero.pojo.BillingCorrectionPOJO;
import java.sql.Connection;
import java.util.List;

public interface BillingCorrectionDAO {
    void insert(Connection conn, BillingCorrectionPOJO correction);
    List<BillingCorrectionPOJO> listByBilling(Connection conn, Long billingId);
    int countAll(Connection conn);
}
