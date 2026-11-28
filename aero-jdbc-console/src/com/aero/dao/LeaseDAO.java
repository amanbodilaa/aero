package com.aero.dao;

import com.aero.pojo.LeaseOverviewPOJO;
import com.aero.pojo.LeasePOJO;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;

public interface LeaseDAO {
    String insert(Connection conn, LeasePOJO lease);
    LeasePOJO findById(Connection conn, Long id);
    LeasePOJO findByCode(Connection conn, String code);
    List<LeaseOverviewPOJO> search(Connection conn, String code, String customer, String asset, String status, LocalDate fromDate, LocalDate toDate, int limit, int offset);
    int countSearch(Connection conn, String code, String customer, String asset, String status, LocalDate fromDate, LocalDate toDate);
    void update(Connection conn, LeasePOJO lease);
    void close(Connection conn, Long leaseId, LocalDate actualReturnDate, String returnCondition, Long closedBy);
    boolean findOverlap(Connection conn, Long assetId, Long excludeLeaseId, LocalDate start, LocalDate end);
    List<LeaseOverviewPOJO> listOverdue(Connection conn, int limit, int offset);
    int countOverdue(Connection conn);
}
