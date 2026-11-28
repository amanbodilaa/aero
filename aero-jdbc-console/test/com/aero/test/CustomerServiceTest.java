package com.aero.test;

import com.aero.exception.BusinessRuleException;
import com.aero.exception.DuplicateException;
import com.aero.pojo.CustomerPOJO;
import com.aero.service.CustomerService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class CustomerServiceTest extends TestBase {
    private final CustomerService customerService = new CustomerService();

    @Test
    @DisplayName("Case 4: Duplicate customer with different letter case is refused")
    public void testDuplicateCustomerRefused() {
        loginAsOperations();
        CustomerPOJO c = new CustomerPOJO();
        // Seed customer: Skyline Charters Pvt Ltd / meera.iyer@skylinecharters.example
        c.setName("SKYLINE CHARTERS PVT LTD");
        c.setContactPerson("Meera Iyer");
        c.setEmail("meera.iyer@skylinecharters.example");
        c.setPhone("9876543210");
        c.setAddress("Hangar 4, Ahmedabad");

        assertThrows(DuplicateException.class, () -> {
            customerService.create(c);
        });
    }

    @Test
    @DisplayName("Case 5: Deactivate customer with open lease (Skyline Charters) is refused")
    public void testDeactivateCustomerWithOpenLeaseRefused() {
        loginAsOperations();
        CustomerPOJO skyline = customerService.findByCode("CUS-0001");
        assertNotNull(skyline);

        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> {
            customerService.deactivate(skyline.getId(), "Trying to deactivate customer with lease");
        });
        assertTrue(ex.getMessage().contains("open lease"));
    }

    @Test
    @DisplayName("Case 21: Customer search supports partial, case-insensitive match")
    public void testCustomerSearch() {
        loginAsOperations();
        List<CustomerPOJO> list = customerService.search("skyline", 10, 0);
        assertNotNull(list);
        assertFalse(list.isEmpty());
        assertEquals("CUS-0001", list.get(0).getCode());
    }

    @Test
    @DisplayName("Create valid customer succeeds")
    public void testCreateCustomer() {
        loginAsOperations();
        CustomerPOJO c = new CustomerPOJO();
        String uniqueSuffix = String.valueOf(System.currentTimeMillis() % 100000);
        c.setName("Aero Cargo Logistics " + uniqueSuffix);
        c.setContactPerson("Anil Deshmukh");
        c.setEmail("cargo." + uniqueSuffix + "@example.com");
        c.setPhone("+919876543210");
        c.setAddress("Air Cargo Terminal, Mumbai Airport");

        String code = customerService.create(c);
        assertNotNull(code);
        assertTrue(code.startsWith("CUS-"));
    }
}
