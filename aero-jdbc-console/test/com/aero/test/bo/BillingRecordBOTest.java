package com.aero.test.bo;

import com.aero.bo.BillingRecordBO;
import com.aero.enums.BillingStatus;
import com.aero.exception.ValidationException;
import com.aero.pojo.BillingPOJO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

public class BillingRecordBOTest {

    @Test
    @DisplayName("BillingRecordBO: Valid draft record passes validation")
    public void testValidDraftRecord() {
        BillingRecordBO bo = new BillingRecordBO();
        bo.setLeaseId(1L);
        bo.setPeriodStart(LocalDate.of(2026, 1, 1));
        bo.setPeriodEnd(LocalDate.of(2026, 1, 31));
        bo.setStatus(BillingStatus.DRAFT);

        assertDoesNotThrow(bo::validate);
    }

    @Test
    @DisplayName("BillingRecordBO: Period end before period start fails validation")
    public void testPeriodEndBeforeStartFails() {
        BillingRecordBO bo = new BillingRecordBO();
        bo.setLeaseId(1L);
        bo.setPeriodStart(LocalDate.of(2026, 2, 1));
        bo.setPeriodEnd(LocalDate.of(2026, 1, 31));

        assertThrows(ValidationException.class, bo::validate);
    }

    @Test
    @DisplayName("BillingRecordBO: Negative amount fails validation")
    public void testNegativeAmountFails() {
        BillingRecordBO bo = new BillingRecordBO();
        bo.setLeaseId(1L);
        bo.setPeriodStart(LocalDate.of(2026, 1, 1));
        bo.setPeriodEnd(LocalDate.of(2026, 1, 31));
        bo.setAmount(new BigDecimal("-100.00"));

        assertThrows(ValidationException.class, bo::validate);
    }

    @Test
    @DisplayName("BillingRecordBO: Zero amount fails validation")
    public void testZeroAmountFails() {
        BillingRecordBO bo = new BillingRecordBO();
        bo.setLeaseId(1L);
        bo.setPeriodStart(LocalDate.of(2026, 1, 1));
        bo.setPeriodEnd(LocalDate.of(2026, 1, 31));
        bo.setAmount(BigDecimal.ZERO);

        assertThrows(ValidationException.class, bo::validate);
    }

    @Test
    @DisplayName("BillingRecordBO: Amount with > 2 decimal places fails validation")
    public void testThreeDecimalsAmountFails() {
        BillingRecordBO bo = new BillingRecordBO();
        bo.setLeaseId(1L);
        bo.setPeriodStart(LocalDate.of(2026, 1, 1));
        bo.setPeriodEnd(LocalDate.of(2026, 1, 31));
        bo.setAmount(new BigDecimal("100.555"));

        assertThrows(ValidationException.class, bo::validate);
    }

    @Test
    @DisplayName("BillingRecordBO: Non-draft status requires amount and billing date")
    public void testNonDraftRequiresAmountAndDate() {
        BillingRecordBO bo = new BillingRecordBO();
        bo.setLeaseId(1L);
        bo.setPeriodStart(LocalDate.of(2026, 1, 1));
        bo.setPeriodEnd(LocalDate.of(2026, 1, 31));
        bo.setStatus(BillingStatus.PENDING);
        bo.setAmount(null);
        bo.setBillingDate(null);

        assertThrows(ValidationException.class, bo::validate);

        bo.setAmount(new BigDecimal("1500.00"));
        bo.setBillingDate(LocalDate.now());
        assertDoesNotThrow(bo::validate);
    }

    @Test
    @DisplayName("BillingRecordBO: Cancelled status requires cancellation reason")
    public void testCancelledRequiresReason() {
        BillingRecordBO bo = new BillingRecordBO();
        bo.setLeaseId(1L);
        bo.setPeriodStart(LocalDate.of(2026, 1, 1));
        bo.setPeriodEnd(LocalDate.of(2026, 1, 31));
        bo.setStatus(BillingStatus.CANCELLED);
        bo.setCancellationReason("   ");

        assertThrows(ValidationException.class, bo::validate);

        bo.setCancellationReason("Customer dispute");
        assertDoesNotThrow(bo::validate);
    }

    @Test
    @DisplayName("BillingRecordBO: canMoveTo status machine progression")
    public void testCanMoveToProgression() {
        BillingRecordBO bo = new BillingRecordBO();

        // From Draft
        bo.setStatus(BillingStatus.DRAFT);
        assertTrue(bo.canMoveTo(BillingStatus.PENDING));
        assertTrue(bo.canMoveTo(BillingStatus.CANCELLED));
        assertFalse(bo.canMoveTo(BillingStatus.INVOICED));
        assertFalse(bo.canMoveTo(BillingStatus.CLOSED));

        // From Pending
        bo.setStatus(BillingStatus.PENDING);
        assertTrue(bo.canMoveTo(BillingStatus.INVOICED));
        assertTrue(bo.canMoveTo(BillingStatus.CANCELLED));
        assertFalse(bo.canMoveTo(BillingStatus.DRAFT));

        // From Invoiced
        bo.setStatus(BillingStatus.INVOICED);
        assertTrue(bo.canMoveTo(BillingStatus.CLOSED));
        assertFalse(bo.canMoveTo(BillingStatus.CANCELLED));
        assertFalse(bo.canMoveTo(BillingStatus.DRAFT));

        // From Closed (Final)
        bo.setStatus(BillingStatus.CLOSED);
        assertFalse(bo.canMoveTo(BillingStatus.CANCELLED));
        assertFalse(bo.canMoveTo(BillingStatus.DRAFT));

        // From Cancelled (Final)
        bo.setStatus(BillingStatus.CANCELLED);
        assertFalse(bo.canMoveTo(BillingStatus.DRAFT));
    }

    @Test
    @DisplayName("BillingRecordBO: toPojo and fromPojo bidirectional conversion")
    public void testToAndFromPojo() {
        BillingRecordBO bo = new BillingRecordBO();
        bo.setId(50L);
        bo.setCode("BIL-0050");
        bo.setLeaseId(3L);
        bo.setPeriodStart(LocalDate.of(2026, 2, 1));
        bo.setPeriodEnd(LocalDate.of(2026, 2, 28));
        bo.setAmount(new BigDecimal("2500.00"));
        bo.setStatus(BillingStatus.INVOICED);

        BillingPOJO pojo = bo.toPojo();
        assertEquals("BIL-0050", pojo.getCode());
        assertEquals("Invoiced", pojo.getStatus());
        assertEquals(new BigDecimal("2500.00"), pojo.getAmount());

        BillingRecordBO restored = BillingRecordBO.fromPojo(pojo);
        assertEquals(bo.getId(), restored.getId());
        assertEquals(bo.getCode(), restored.getCode());
        assertEquals(bo.getStatus(), restored.getStatus());
    }
}
