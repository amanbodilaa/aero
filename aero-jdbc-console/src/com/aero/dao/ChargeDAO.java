package com.aero.dao;

import com.aero.pojo.LeaseChargePOJO;
import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;

public interface ChargeDAO {
    String insert(Connection conn, LeaseChargePOJO charge);
    void update(Connection conn, LeaseChargePOJO charge);
    List<LeaseChargePOJO> listByLease(Connection conn, Long leaseId);
    LeaseChargePOJO findByLeaseAndType(Connection conn, Long leaseId, String chargeType);
    BigDecimal expectedAmount(Connection conn, Long leaseId, LocalDate start, LocalDate end);
}
