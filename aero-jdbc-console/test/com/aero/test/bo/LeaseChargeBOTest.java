package com.aero.test.bo;

import com.aero.bo.LeaseChargeBO;
import com.aero.enums.ChargeType;
import com.aero.enums.Frequency;
import com.aero.exception.ValidationException;
import com.aero.pojo.LeaseChargePOJO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

public class LeaseChargeBOTest {

    @Test
    @DisplayName("LeaseChargeBO: Valid charge passes validation")
    public void testValidCharge() {
        LeaseChargeBO bo = new LeaseChargeBO();
        bo.setLeaseId(1L);
        bo.setChargeType(ChargeType.BASE_LEASE_RATE);
        bo.setRate(new BigDecimal("5000.00"));
        bo.setFrequency(Frequency.MONTHLY);
        bo.setEffectiveDate(LocalDate.now());

        assertDoesNotThrow(bo::validate);
    }

    @Test
    @DisplayName("LeaseChargeBO: Missing lease ID fails validation")
    public void testMissingLeaseIdFails() {
        LeaseChargeBO bo = new LeaseChargeBO();
        bo.setLeaseId(null);
        bo.setChargeType(ChargeType.BASE_LEASE_RATE);
        bo.setRate(new BigDecimal("500.00"));
        bo.setFrequency(Frequency.DAILY);
        bo.setEffectiveDate(LocalDate.now());

        assertThrows(ValidationException.class, bo::validate);
    }

    @Test
    @DisplayName("LeaseChargeBO: Zero or negative rate fails validation")
    public void testZeroOrNegativeRateFails() {
        LeaseChargeBO bo = new LeaseChargeBO();
        bo.setLeaseId(1L);
        bo.setChargeType(ChargeType.INSURANCE);
        bo.setRate(BigDecimal.ZERO);
        bo.setFrequency(Frequency.MONTHLY);
        bo.setEffectiveDate(LocalDate.now());

        assertThrows(ValidationException.class, bo::validate);

        bo.setRate(new BigDecimal("-50.00"));
        assertThrows(ValidationException.class, bo::validate);
    }

    @Test
    @DisplayName("LeaseChargeBO: Rate with more than 2 decimal places fails validation")
    public void testThreeDecimalRateFails() {
        LeaseChargeBO bo = new LeaseChargeBO();
        bo.setLeaseId(1L);
        bo.setChargeType(ChargeType.MAINTENANCE);
        bo.setRate(new BigDecimal("125.456"));
        bo.setFrequency(Frequency.MONTHLY);
        bo.setEffectiveDate(LocalDate.now());

        assertThrows(ValidationException.class, bo::validate);
    }

    @Test
    @DisplayName("LeaseChargeBO: Missing charge type fails validation")
    public void testMissingChargeTypeFails() {
        LeaseChargeBO bo = new LeaseChargeBO();
        bo.setLeaseId(1L);
        bo.setChargeType(null);
        bo.setRate(new BigDecimal("100.00"));
        bo.setFrequency(Frequency.DAILY);
        bo.setEffectiveDate(LocalDate.now());

        assertThrows(ValidationException.class, bo::validate);
    }

    @Test
    @DisplayName("LeaseChargeBO: toPojo and fromPojo conversion")
    public void testToAndFromPojo() {
        LeaseChargeBO bo = new LeaseChargeBO();
        bo.setId(7L);
        bo.setCode("CHG-0007");
        bo.setLeaseId(2L);
        bo.setChargeType(ChargeType.INSURANCE);
        bo.setRate(new BigDecimal("750.00"));
        bo.setFrequency(Frequency.MONTHLY);
        bo.setEffectiveDate(LocalDate.of(2026, 1, 1));

        LeaseChargePOJO pojo = bo.toPojo();
        assertEquals("CHG-0007", pojo.getCode());
        assertEquals("Insurance", pojo.getChargeType());
        assertEquals("Monthly", pojo.getFrequency());

        LeaseChargeBO restored = LeaseChargeBO.fromPojo(pojo);
        assertEquals(bo.getId(), restored.getId());
        assertEquals(bo.getChargeType(), restored.getChargeType());
        assertEquals(bo.getRate(), restored.getRate());
    }
}
