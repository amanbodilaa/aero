package com.aero.test;

import com.aero.exception.BusinessRuleException;
import com.aero.pojo.LeaseChargePOJO;
import com.aero.pojo.LeasePOJO;
import com.aero.service.ChargeService;
import com.aero.service.LeaseService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ChargeServiceTest extends TestBase {
    private final ChargeService chargeService = new ChargeService();
    private final LeaseService leaseService = new LeaseService();

    @Test
    @DisplayName("ChargeService: List charges for existing lease returns charges")
    public void testListCharges() {
        loginAsFinance();
        LeasePOJO lse1 = leaseService.findByCode("LSE-0001");
        assertNotNull(lse1);

        List<LeaseChargePOJO> charges = chargeService.listByLease(lse1.getId());
        assertNotNull(charges);
        assertFalse(charges.isEmpty());
        assertTrue(charges.stream().anyMatch(c -> "Base Lease Rate".equals(c.getChargeType())));
    }

    @Test
    @DisplayName("ChargeService: Expected billing calculation returns positive amount")
    public void testCalculateExpected() {
        loginAsFinance();
        LeasePOJO lse1 = leaseService.findByCode("LSE-0001");
        assertNotNull(lse1);

        BigDecimal expected = chargeService.calculateExpected(lse1.getId(), lse1.getStartDate(), lse1.getStartDate().plusDays(30));
        assertNotNull(expected);
        assertTrue(expected.compareTo(BigDecimal.ZERO) > 0);
    }

    @Test
    @DisplayName("ChargeService: Effective date before lease start date is rejected")
    public void testEffectiveDateBeforeStartFails() {
        loginAsFinance();
        LeasePOJO lse1 = leaseService.findByCode("LSE-0001");
        assertNotNull(lse1);

        LeaseChargePOJO c = new LeaseChargePOJO();
        c.setLeaseId(lse1.getId());
        c.setChargeType("Other");
        c.setRate(new BigDecimal("100.00"));
        c.setFrequency("Daily");
        c.setEffectiveDate(lse1.getStartDate().minusDays(10)); // Before lease start

        assertThrows(BusinessRuleException.class, () -> chargeService.saveCharge(c));
    }

    @Test
    @DisplayName("ChargeService: Save charge of existing type updates in place when no billing exists")
    public void testSaveChargeUpdatesInPlaceWhenNoBilling() {
        loginAsFinance();
        // LSE-0013 is Draft with no billing records
        LeasePOJO lse13 = leaseService.findByCode("LSE-0013");
        assertNotNull(lse13);

        LeaseChargePOJO c = new LeaseChargePOJO();
        c.setLeaseId(lse13.getId());
        c.setChargeType("Base Lease Rate");
        c.setRate(new BigDecimal("5000.00"));
        c.setFrequency("Monthly");
        c.setEffectiveDate(lse13.getStartDate());

        String code1 = chargeService.saveCharge(c);
        assertNotNull(code1);

        // Update in place
        c.setRate(new BigDecimal("5500.00"));
        String code2 = chargeService.saveCharge(c);
        assertEquals(code1, code2);

        List<LeaseChargePOJO> list = chargeService.listByLease(lse13.getId());
        assertTrue(list.stream().anyMatch(chg -> "Base Lease Rate".equals(chg.getChargeType()) && new BigDecimal("5500.00").compareTo(chg.getRate()) == 0));
    }

    @Test
    @DisplayName("ChargeService: Modifying existing charge fails when billing records exist for lease")
    public void testModifyChargeFailsWhenBillingExists() {
        loginAsFinance();
        // LSE-0001 has existing billing records
        LeasePOJO lse1 = leaseService.findByCode("LSE-0001");
        assertNotNull(lse1);

        LeaseChargePOJO c = new LeaseChargePOJO();
        c.setLeaseId(lse1.getId());
        c.setChargeType("Insurance"); // already exists on LSE-0001
        c.setRate(new BigDecimal("999.00"));
        c.setFrequency("Monthly");
        c.setEffectiveDate(lse1.getStartDate());

        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> chargeService.saveCharge(c));
        assertTrue(ex.getMessage().contains("billing records exist"));
    }
}
