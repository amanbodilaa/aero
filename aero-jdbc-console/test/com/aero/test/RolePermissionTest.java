package com.aero.test;

import com.aero.exception.AccessDeniedException;
import com.aero.service.AuditService;
import com.aero.service.UserService;
import com.aero.util.DbConnection;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

public class RolePermissionTest extends TestBase {
    private final UserService userService = new UserService();
    private final AuditService auditService = new AuditService();

    @Test
    @DisplayName("Case 16: Role boundaries: Finance user cannot access user management or audit")
    public void testFinanceCannotAccessUserManagementOrAudit() {
        loginAsFinance();

        assertThrows(AccessDeniedException.class, () -> {
            userService.search("test", 10, 0);
        });

        assertThrows(AccessDeniedException.class, () -> {
            auditService.search(null, null, null, null, null, 10, 0);
        });
    }

    @Test
    @DisplayName("Case 17: Audit logs are append-only: database trigger blocks direct update or delete")
    public void testAuditLogsImmutability() {
        loginAsAdmin();

        try (Connection conn = DbConnection.getConnection(); Statement stmt = conn.createStatement()) {
            assertThrows(SQLException.class, () -> {
                stmt.executeUpdate("DELETE FROM audit_logs WHERE id = (SELECT min(id) FROM audit_logs)");
            }, "Database trigger trg_audit_no_change must prevent delete");

            assertThrows(SQLException.class, () -> {
                stmt.executeUpdate("UPDATE audit_logs SET action = 'Hacked' WHERE id = (SELECT min(id) FROM audit_logs)");
            }, "Database trigger trg_audit_no_change must prevent update");
        } catch (SQLException e) {
            fail("Database error: " + e.getMessage());
        }
    }
}
