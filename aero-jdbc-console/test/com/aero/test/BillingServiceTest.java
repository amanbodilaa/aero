package com.aero.test;

import com.aero.exception.BusinessRuleException;
import com.aero.pojo.BillingCorrectionPOJO;
import com.aero.pojo.BillingPOJO;
import com.aero.pojo.PendingBillingPOJO;
import com.aero.service.BillingService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class BillingServiceTest extends TestBase {
    private final BillingService billingService = new BillingService();

    @Test
    @DisplayName("Case 10: Billing variance is calculated and preserved (BIL-0005 has +150.00 variance)")
    public void testBillingVariance() {
        loginAsFinance();
        BillingPOJO bil5 = billingService.findByCode("BIL-0005");
        assertNotNull(bil5);
        assertNotNull(bil5.getAmount());
        assertNotNull(bil5.getExpectedAmount());
        assertNotNull(bil5.getVariance());
        assertEquals(new BigDecimal("150.00"), bil5.getVariance());
    }

    @Test
    @DisplayName("Case 11: Billing correction on BIL-0011 displays side-by-side snapshots and recalculates expected")
    public void testBillingCorrection() {
        loginAsFinance();
        BillingPOJO bil11 = billingService.findByCode("BIL-0011");
        assertNotNull(bil11);

        List<BillingCorrectionPOJO> corrections = billingService.getCorrections(bil11.getId());
        assertNotNull(corrections);
        assertFalse(corrections.isEmpty());

        BillingCorrectionPOJO c = corrections.get(0);
        assertNotNull(c.getOldValues());
        assertNotNull(c.getNewValues());
        assertTrue(c.getReason().contains("19 days instead of 20"));
    }

    @Test
    @DisplayName("Case 13: Pending and incomplete billing shows days pending and incomplete flag")
    public void testPendingBillingList() {
        loginAsFinance();
        List<PendingBillingPOJO> pending = billingService.listPending(20, 0);
        assertNotNull(pending);
        assertFalse(pending.isEmpty());

        boolean foundIncomplete = false;
        for (PendingBillingPOJO p : pending) {
            assertTrue(p.getDaysPending() >= 0);
            if (p.isIncomplete()) {
                foundIncomplete = true;
            }
        }
        assertTrue(foundIncomplete, "Pending billing list should contain incomplete draft records");
    }

    @Test
    @DisplayName("Cancellation requires mandatory reason")
    public void testCancellationRequiresReason() {
        loginAsFinance();
        // BIL-0007 is in Draft
        BillingPOJO bil7 = billingService.findByCode("BIL-0007");
        assertNotNull(bil7);

        assertThrows(BusinessRuleException.class, () -> {
            billingService.updateStatus(bil7.getId(), "Cancelled", "   ");
        });
    }

    @Test
    @DisplayName("Case 12: Cancelled billing allows re-billing the same period (BIL-0013 was cancelled and BIL-0014 re-bills)")
    public void testCancelledPeriodRebillAllowed() {
        loginAsFinance();
        BillingPOJO bil13 = billingService.findByCode("BIL-0013");
        BillingPOJO bil14 = billingService.findByCode("BIL-0014");
        assertNotNull(bil13);
        assertNotNull(bil14);

        assertEquals("Cancelled", bil13.getStatus());
        assertEquals("Closed", bil14.getStatus());
        assertEquals(bil13.getPeriodStart(), bil14.getPeriodStart());
        assertEquals(bil13.getPeriodEnd(), bil14.getPeriodEnd());
    }

    @Test
    @DisplayName("Billing period outside lease dates is rejected")
    public void testBillingPeriodOutsideLeaseFails() {
        loginAsFinance();
        // LSE-0001
        BillingPOJO b = new BillingPOJO();
        b.setLeaseId(1L);
        b.setPeriodStart(LocalDate.of(2020, 1, 1));
        b.setPeriodEnd(LocalDate.of(2020, 1, 31));

        assertThrows(Exception.class, () -> billingService.create(b));
    }

    @Test
    @DisplayName("Closed billing record cannot change status")
    public void testClosedBillingStatusCannotChange() {
        loginAsFinance();
        BillingPOJO bil1 = billingService.findByCode("BIL-0001");
        assertNotNull(bil1);
        assertEquals("Closed", bil1.getStatus());

        assertThrows(BusinessRuleException.class, () -> {
            billingService.updateStatus(bil1.getId(), "Pending", "Reopening closed");
        });
    }

    @Test
    @DisplayName("Correction on Closed billing is refused")
    public void testCorrectionOnClosedBillingRefused() {
        loginAsFinance();
        BillingPOJO bil1 = billingService.findByCode("BIL-0001");
        assertNotNull(bil1);
        assertEquals("Closed", bil1.getStatus());

        assertThrows(BusinessRuleException.class, () -> {
            billingService.correct(bil1.getId(), new BigDecimal("9999.00"), LocalDate.now(), "Unauthorized correction");
        });
    }
}
