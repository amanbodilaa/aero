package com.aero.dao;

import com.aero.pojo.AuditPOJO;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;

public interface AuditDAO {
    void insert(Connection conn, AuditPOJO audit);
    List<AuditPOJO> search(Connection conn, Long userId, String entityType, String action, LocalDate fromDate, LocalDate toDate, int limit, int offset);
    int countSearch(Connection conn, Long userId, String entityType, String action, LocalDate fromDate, LocalDate toDate);
    List<AuditPOJO> exportAll(Connection conn, Long userId, String entityType, String action, LocalDate fromDate, LocalDate toDate);
}
