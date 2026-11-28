package com.aero.test;

import com.aero.bo.LeaseBO;
import com.aero.exception.BusinessRuleException;
import com.aero.pojo.AssetPOJO;
import com.aero.pojo.CustomerPOJO;
import com.aero.pojo.LeaseOverviewPOJO;
import com.aero.pojo.LeasePOJO;
import com.aero.service.AssetService;
import com.aero.service.CustomerService;
import com.aero.service.LeaseService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class LeaseServiceTest extends TestBase {
    private final LeaseService leaseService = new LeaseService();
    private final AssetService assetService = new AssetService();
    private final CustomerService customerService = new CustomerService();

    @Test
    @DisplayName("Case 16: Lease duration is calculated correctly (inclusive days and months)")
    public void testLeaseDurationCalculation() {
        LeaseBO bo = new LeaseBO();
        bo.setStartDate(LocalDate.of(2026, 1, 1));
        bo.setEndDate(LocalDate.of(2026, 1, 31));

        assertEquals(31, bo.durationDays(true));
        assertEquals(30, bo.durationDays(false));
    }

    @Test
    @DisplayName("Case 6: New lease overlapping an existing open lease on the same asset is refused")
    public void testLeaseOverlapRefused() {
        loginAsOperations();

        // King Air 350 (AST-0011) has Draft lease LSE-0013 starting in 10 days
        AssetPOJO kingAir = assetService.findByCode("AST-0011");
        CustomerPOJO customer = customerService.findByCode("CUS-0001");
        assertNotNull(kingAir);
        assertNotNull(customer);

        LeasePOJO overlappingLease = new LeasePOJO();
        overlappingLease.setCustomerId(customer.getId());
        overlappingLease.setAssetId(kingAir.getId());
        overlappingLease.setStartDate(LocalDate.now().plusDays(20));
        overlappingLease.setEndDate(LocalDate.now().plusDays(100));

        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> {
            leaseService.create(overlappingLease);
        });
        assertTrue(ex.getMessage().contains("overlaps") || ex.getMessage().contains("overlap") || ex.getMessage().contains("Available"));
    }

    @Test
    @DisplayName("Case 7: Close lease with incomplete/draft billing (LSE-0007) is refused")
    public void testCloseLeaseWithIncompleteBillingRefused() {
        loginAsOperations();
        // LSE-0007 has Draft BIL-0017 with missing amount and date
        LeasePOJO lse7 = leaseService.findByCode("LSE-0007");
        assertNotNull(lse7);

        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> {
            leaseService.close(lse7.getId(), LocalDate.now(), "Good", "Closure attempt");
        });
        assertTrue(ex.getMessage().contains("incomplete") || ex.getMessage().contains("draft"));
    }

    @Test
    @DisplayName("Case 18: Overdue leases view returns overdue records")
    public void testOverdueLeasesView() {
        loginAsOperations();
        List<LeaseOverviewPOJO> overdueList = leaseService.listOverdue(10, 0);
        assertNotNull(overdueList);
        assertFalse(overdueList.isEmpty());
        for (LeaseOverviewPOJO o : overdueList) {
            assertTrue(o.isOverdue());
            assertTrue(o.getDaysOverdue() > 0);
        }
    }

    @Test
    @DisplayName("Case 8: Close lease with completed billing (LSE-0008) succeeds and sets asset status to Available")
    public void testCloseLeaseWithCompletedBillingSucceeds() {
        loginAsOperations();
        LeasePOJO lse8 = leaseService.findByCode("LSE-0008");
        assertNotNull(lse8);

        // Close lease
        leaseService.close(lse8.getId(), LocalDate.now(), "Good", "Normal lease closure");

        // Verify status is Closed
        LeasePOJO closed = leaseService.findById(lse8.getId());
        assertEquals("Closed", closed.getStatus());

        // Verify asset became Available
        AssetPOJO asset = assetService.findById(lse8.getAssetId());
        assertEquals("Available", asset.getStatus());
    }

    @Test
    @DisplayName("Case 9: Close lease with Major Damage sets asset status to Under Maintenance")
    public void testCloseLeaseWithMajorDamage() {
        loginAsOperations();
        LeasePOJO lse9 = leaseService.findByCode("LSE-0009");
        assertNotNull(lse9);

        // Close lease with Major Damage
        leaseService.close(lse9.getId(), LocalDate.now(), "Major Damage", "Inspection found engine failure");

        // Verify asset status is Under Maintenance
        AssetPOJO asset = assetService.findById(lse9.getAssetId());
        assertEquals("Under Maintenance", asset.getStatus());
    }

    @Test
    @DisplayName("Create lease with non-existent customer is rejected")
    public void testCreateLeaseNonExistentCustomerFails() {
        loginAsOperations();
        AssetPOJO asset = assetService.findByCode("AST-0011");

        LeasePOJO l = new LeasePOJO();
        l.setCustomerId(999999L);
        l.setAssetId(asset.getId());
        l.setStartDate(LocalDate.now().plusDays(1));
        l.setEndDate(LocalDate.now().plusDays(30));

        assertThrows(BusinessRuleException.class, () -> leaseService.create(l));
    }

    @Test
    @DisplayName("Create lease with inactive customer is rejected")
    public void testCreateLeaseInactiveCustomerFails() {
        loginAsOperations();
        // CUS-0008 (Orion Aerial Surveys) is Inactive
        CustomerPOJO orion = customerService.findByCode("CUS-0008");
        assertNotNull(orion);
        assertEquals("Inactive", orion.getStatus());

        AssetPOJO asset = assetService.findByCode("AST-0011");

        LeasePOJO l = new LeasePOJO();
        l.setCustomerId(orion.getId());
        l.setAssetId(asset.getId());
        l.setStartDate(LocalDate.now().plusDays(1));
        l.setEndDate(LocalDate.now().plusDays(30));

        assertThrows(BusinessRuleException.class, () -> leaseService.create(l));
    }
}
