package com.aero.service;

import com.aero.dao.AuditDAO;
import com.aero.dao.UserDAO;
import com.aero.dao.impl.AuditDAOImpl;
import com.aero.dao.impl.UserDAOImpl;
import com.aero.enums.Permission;
import com.aero.enums.Role;
import com.aero.exception.AccessDeniedException;
import com.aero.pojo.AuditPOJO;
import com.aero.pojo.UserPOJO;
import com.aero.util.CsvWriter;
import com.aero.util.Session;
import com.aero.util.TransactionManager;

import java.io.File;
import java.io.IOException;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class AuditService {
    private final AuditDAO auditDAO = new AuditDAOImpl();
    private final UserDAO userDAO = new UserDAOImpl();

    public void checkPermission(Connection conn, Permission permission) {
        if (!Session.isLoggedIn()) {
            throw new AccessDeniedException("You must be logged in to perform this action.");
        }
        // US-03: Re-read user's status from database so a deactivated user loses access immediately
        UserPOJO user = userDAO.findById(conn, Session.getUserId());
        if (user == null || !"Active".equalsIgnoreCase(user.getStatus())) {
            Session.logout();
            throw new AccessDeniedException("Your account is no longer active. You have been logged out.");
        }
        if (!Permission.isAllowed(Session.getRole(), permission)) {
            // Denied attempts audited as Access Denied
            record(conn, "Access Denied", "Permission", null, permission.name(), null, null, "Role not permitted: " + Session.getRole());
            throw new AccessDeniedException("Access denied: You do not have permission for " + permission);
        }
    }

    public void record(Connection conn, String action, String entityType, Long entityId, String entityCode, String oldValues, String newValues, String reason) {
        AuditPOJO a = new AuditPOJO();
        a.setUserId(Session.getUserId());
        a.setUserName(Session.getUserName() != null ? Session.getUserName() : "System");
        a.setRoleName(Session.getRole() != null ? Session.getRole().getDisplayName() : "Unknown");
        a.setAction(action);
        a.setEntityType(entityType);
        a.setEntityId(entityId);
        a.setEntityCode(entityCode);
        a.setOldValues(oldValues);
        a.setNewValues(newValues);
        a.setReason(reason);
        a.setIpAddress("127.0.0.1");
        auditDAO.insert(conn, a);
    }

    public List<AuditPOJO> search(Long userId, String entityType, String action, LocalDate fromDate, LocalDate toDate, int limit, int offset) {
        return TransactionManager.run(conn -> {
            checkPermission(conn, Permission.AUDIT_VIEW);
            return auditDAO.search(conn, userId, entityType, action, fromDate, toDate, limit, offset);
        });
    }

    public int countSearch(Long userId, String entityType, String action, LocalDate fromDate, LocalDate toDate) {
        return TransactionManager.run(conn -> {
            checkPermission(conn, Permission.AUDIT_VIEW);
            return auditDAO.countSearch(conn, userId, entityType, action, fromDate, toDate);
        });
    }

    public File exportCsv(Long userId, String entityType, String action, LocalDate fromDate, LocalDate toDate) throws IOException {
        return TransactionManager.run(conn -> {
            checkPermission(conn, Permission.AUDIT_EXPORT);
            List<AuditPOJO> list = auditDAO.exportAll(conn, userId, entityType, action, fromDate, toDate);
            List<String> headers = Arrays.asList("ID", "Timestamp", "User ID", "User Name", "Role", "Action", "Entity Type", "Entity ID", "Entity Code", "Reason");
            List<List<String>> rows = new ArrayList<>();
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

            for (AuditPOJO a : list) {
                rows.add(Arrays.asList(
                    String.valueOf(a.getId()),
                    a.getOccurredAt() != null ? a.getOccurredAt().format(fmt) : "",
                    a.getUserId() != null ? String.valueOf(a.getUserId()) : "",
                    a.getUserName() != null ? a.getUserName() : "",
                    a.getRoleName() != null ? a.getRoleName() : "",
                    a.getAction() != null ? a.getAction() : "",
                    a.getEntityType() != null ? a.getEntityType() : "",
                    a.getEntityId() != null ? String.valueOf(a.getEntityId()) : "",
                    a.getEntityCode() != null ? a.getEntityCode() : "",
                    a.getReason() != null ? a.getReason() : ""
                ));
            }
            File file = CsvWriter.writeCsv("audit-log", headers, rows);
            record(conn, "Export", "Audit", null, null, null, null, "Exported " + rows.size() + " audit records to CSV");
            return file;
        });
    }
}
