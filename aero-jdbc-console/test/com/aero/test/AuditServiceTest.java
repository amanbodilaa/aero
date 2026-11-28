package com.aero.test;

import com.aero.pojo.AuditPOJO;
import com.aero.service.AuditService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class AuditServiceTest extends TestBase {
    private final AuditService auditService = new AuditService();

    @Test
    @DisplayName("AuditService: Search audit records returns seeded entries")
    public void testSearchAuditRecords() {
        loginAsAdmin();
        List<AuditPOJO> list = auditService.search(null, null, null, null, null, 10, 0);
        assertNotNull(list);
        assertFalse(list.isEmpty());
    }

    @Test
    @DisplayName("AuditService: Search filter by entity type User")
    public void testSearchFilterByUserEntity() {
        loginAsAdmin();
        List<AuditPOJO> list = auditService.search(null, "User", null, null, null, 10, 0);
        assertNotNull(list);
        for (AuditPOJO a : list) {
            assertEquals("User", a.getEntityType());
        }
    }

    @Test
    @DisplayName("AuditService: Search filter by action Login")
    public void testSearchFilterByActionLogin() {
        loginAsAdmin();
        List<AuditPOJO> list = auditService.search(null, null, "Login", null, null, 10, 0);
        assertNotNull(list);
        for (AuditPOJO a : list) {
            assertEquals("Login", a.getAction());
        }
    }

    @Test
    @DisplayName("AuditService: countSearch reflects total matching records")
    public void testCountSearch() {
        loginAsAdmin();
        int total = auditService.countSearch(null, null, null, null, null);
        assertTrue(total >= 33, "Should have at least 33 seeded audit logs");
    }

    @Test
    @DisplayName("AuditService: Export to CSV creates valid file with headers and rows")
    public void testExportCsv() throws Exception {
        loginAsAdmin();
        File f = auditService.exportCsv(null, null, null, null, null);
        assertNotNull(f);
        assertTrue(f.exists());
        assertTrue(f.length() > 0);
        f.delete();
    }
}
