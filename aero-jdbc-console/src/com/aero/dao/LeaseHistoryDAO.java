package com.aero.dao;

import com.aero.pojo.LeaseStatusHistoryPOJO;
import java.sql.Connection;
import java.util.List;

public interface LeaseHistoryDAO {
    void insert(Connection conn, LeaseStatusHistoryPOJO history);
    List<LeaseStatusHistoryPOJO> listByLease(Connection conn, Long leaseId);
}
