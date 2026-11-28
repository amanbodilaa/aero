package com.aero.test.bo;

import com.aero.bo.LeaseBO;
import com.aero.enums.LeaseStatus;
import com.aero.enums.ReturnCondition;
import com.aero.exception.ValidationException;
import com.aero.pojo.LeasePOJO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

public class LeaseBOTest {

    @Test
    @DisplayName("LeaseBO: Valid lease passes validation")
    public void testValidLease() {
        LeaseBO bo = new LeaseBO();
        bo.setCustomerId(1L);
        bo.setAssetId(2L);
        bo.setStartDate(LocalDate.of(2026, 1, 1));
        bo.setEndDate(LocalDate.of(2026, 12, 31));

        assertDoesNotThrow(bo::validate);
    }

    @Test
    @DisplayName("LeaseBO: End date equal to start date fails validation")
    public void testEndDateEqualToStartDateFails() {
        LeaseBO bo = new LeaseBO();
        bo.setCustomerId(1L);
        bo.setAssetId(2L);
        bo.setStartDate(LocalDate.of(2026, 5, 1));
        bo.setEndDate(LocalDate.of(2026, 5, 1));

        assertThrows(ValidationException.class, bo::validate);
    }

    @Test
    @DisplayName("LeaseBO: End date before start date fails validation")
    public void testEndDateBeforeStartDateFails() {
        LeaseBO bo = new LeaseBO();
        bo.setCustomerId(1L);
        bo.setAssetId(2L);
        bo.setStartDate(LocalDate.of(2026, 5, 10));
        bo.setEndDate(LocalDate.of(2026, 5, 1));

        assertThrows(ValidationException.class, bo::validate);
    }

    @Test
    @DisplayName("LeaseBO: Missing customer or asset fails validation")
    public void testMissingCustomerOrAssetFails() {
        LeaseBO bo = new LeaseBO();
        bo.setCustomerId(null);
        bo.setAssetId(2L);
        bo.setStartDate(LocalDate.of(2026, 1, 1));
        bo.setEndDate(LocalDate.of(2026, 2, 1));

        assertThrows(ValidationException.class, bo::validate);

        bo.setCustomerId(1L);
        bo.setAssetId(null);
        assertThrows(ValidationException.class, bo::validate);
    }

    @Test
    @DisplayName("LeaseBO: durationDays computes inclusive and non-inclusive day counts")
    public void testDurationDays() {
        LeaseBO bo = new LeaseBO();
        bo.setStartDate(LocalDate.of(2026, 1, 1));
        bo.setEndDate(LocalDate.of(2026, 1, 10));

        assertEquals(10, bo.durationDays(true));
        assertEquals(9, bo.durationDays(false));
    }

    @Test
    @DisplayName("LeaseBO: durationDays with leap year range")
    public void testDurationDaysLeapYear() {
        LeaseBO bo = new LeaseBO();
        bo.setStartDate(LocalDate.of(2024, 2, 1));
        bo.setEndDate(LocalDate.of(2024, 2, 29));

        assertEquals(29, bo.durationDays(true));
    }

    @Test
    @DisplayName("LeaseBO: durationMonths across calendar year")
    public void testDurationMonths() {
        LeaseBO bo = new LeaseBO();
        bo.setStartDate(LocalDate.of(2026, 1, 1));
        bo.setEndDate(LocalDate.of(2027, 7, 1));

        assertEquals(18, bo.durationMonths());
    }

    @Test
    @DisplayName("LeaseBO: canMoveTo allows only CLOSED as manual transition")
    public void testCanMoveTo() {
        LeaseBO bo = new LeaseBO();
        bo.setStatus(LeaseStatus.ACTIVE);

        assertTrue(bo.canMoveTo(LeaseStatus.CLOSED));
        assertFalse(bo.canMoveTo(LeaseStatus.OVERDUE));
        assertFalse(bo.canMoveTo(LeaseStatus.DRAFT));

        bo.setStatus(LeaseStatus.CLOSED);
        assertFalse(bo.canMoveTo(LeaseStatus.CLOSED), "Cannot close already closed lease");
    }

    @Test
    @DisplayName("LeaseBO: validateClose requires return date and condition")
    public void testValidateClose() {
        LeaseBO bo = new LeaseBO();
        bo.setStartDate(LocalDate.of(2026, 1, 1));
        bo.setEndDate(LocalDate.of(2026, 6, 1));

        bo.setActualReturnDate(LocalDate.now());
        bo.setReturnCondition(null);
        assertThrows(ValidationException.class, bo::validateClose);

        bo.setReturnCondition(ReturnCondition.GOOD);
        assertDoesNotThrow(bo::validateClose);
    }

    @Test
    @DisplayName("LeaseBO: validateClose rejects return date before lease start date")
    public void testValidateCloseReturnBeforeStart() {
        LeaseBO bo = new LeaseBO();
        bo.setStartDate(LocalDate.of(2026, 5, 1));
        bo.setEndDate(LocalDate.of(2026, 10, 1));
        bo.setActualReturnDate(LocalDate.of(2026, 4, 15));
        bo.setReturnCondition(ReturnCondition.GOOD);

        assertThrows(ValidationException.class, bo::validateClose);
    }

    @Test
    @DisplayName("LeaseBO: validateClose rejects future return date")
    public void testValidateCloseFutureReturn() {
        LeaseBO bo = new LeaseBO();
        bo.setStartDate(LocalDate.of(2026, 1, 1));
        bo.setEndDate(LocalDate.of(2026, 12, 1));
        bo.setActualReturnDate(LocalDate.now().plusDays(5));
        bo.setReturnCondition(ReturnCondition.GOOD);

        assertThrows(ValidationException.class, bo::validateClose);
    }

    @Test
    @DisplayName("LeaseBO: toPojo and fromPojo conversion")
    public void testToAndFromPojo() {
        LeaseBO bo = new LeaseBO();
        bo.setId(100L);
        bo.setCode("LSE-0100");
        bo.setCustomerId(1L);
        bo.setAssetId(2L);
        bo.setStartDate(LocalDate.of(2026, 3, 1));
        bo.setEndDate(LocalDate.of(2026, 9, 1));
        bo.setCurrency("EUR");
        bo.setStatus(LeaseStatus.ACTIVE);

        LeasePOJO pojo = bo.toPojo();
        assertEquals("LSE-0100", pojo.getCode());
        assertEquals("EUR", pojo.getCurrency());
        assertEquals("Active", pojo.getStatus());

        LeaseBO restored = LeaseBO.fromPojo(pojo);
        assertEquals(bo.getId(), restored.getId());
        assertEquals(bo.getCode(), restored.getCode());
        assertEquals(bo.getStatus(), restored.getStatus());
        assertEquals(bo.getCurrency(), restored.getCurrency());
    }
}
