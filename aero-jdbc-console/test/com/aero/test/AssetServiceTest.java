package com.aero.test;

import com.aero.exception.BusinessRuleException;
import com.aero.exception.DuplicateException;
import com.aero.pojo.AssetPOJO;
import com.aero.service.AssetService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class AssetServiceTest extends TestBase {
    private final AssetService assetService = new AssetService();

    @Test
    @DisplayName("Search available assets returns assets with status Available")
    public void testListAvailableAssets() {
        loginAsOperations();
        List<AssetPOJO> avail = assetService.listAvailable();
        assertNotNull(avail);
        for (AssetPOJO a : avail) {
            assertEquals("Available", a.getStatus());
        }
    }

    @Test
    @DisplayName("Create asset with duplicate serial number is rejected")
    public void testDuplicateSerialNumberRefused() {
        loginAsOperations();
        AssetPOJO a = new AssetPOJO();
        a.setName("Duplicate Cessna");
        a.setAssetType("Aircraft");
        a.setSerialNumber("AC-CE208-001"); // already exists in seed
        a.setAcquisitionDate(LocalDate.now().minusYears(1));
        a.setStatus("Available");

        assertThrows(DuplicateException.class, () -> {
            assetService.create(a);
        });
    }

    @Test
    @DisplayName("Acquisition date in the future is rejected")
    public void testFutureAcquisitionDateRefused() {
        loginAsOperations();
        AssetPOJO a = new AssetPOJO();
        a.setName("Future Plane");
        a.setAssetType("Aircraft");
        a.setSerialNumber("AC-FUT-" + System.currentTimeMillis());
        a.setAcquisitionDate(LocalDate.now().plusDays(10));
        a.setStatus("Available");

        assertThrows(BusinessRuleException.class, () -> {
            assetService.create(a);
        });
    }

    @Test
    @DisplayName("Asset with open lease cannot be marked Available or Retired manually")
    public void testAssetWithOpenLeaseCannotBeMadeAvailable() {
        loginAsOperations();
        // AST-0001 (Cessna 208 Caravan) has active lease LSE-0001
        AssetPOJO ast = assetService.findByCode("AST-0001");
        assertNotNull(ast);

        ast.setStatus("Available");
        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> {
            assetService.update(ast);
        });
        assertTrue(ex.getMessage().contains("open lease"));
    }
}
