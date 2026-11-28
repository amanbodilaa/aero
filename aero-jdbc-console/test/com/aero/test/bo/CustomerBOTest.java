package com.aero.test.bo;

import com.aero.bo.CustomerBO;
import com.aero.enums.CustomerStatus;
import com.aero.exception.ValidationException;
import com.aero.pojo.CustomerPOJO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class CustomerBOTest {

    @Test
    @DisplayName("CustomerBO: Valid customer passes validation")
    public void testValidCustomer() {
        CustomerBO bo = new CustomerBO();
        bo.setName("Global Airways Inc");
        bo.setContactPerson("Sarah Connor");
        bo.setEmail("sarah@globalair.example");
        bo.setPhone("9876543210");
        bo.setAddress("Hangar 12, SFO Airport, California");

        assertDoesNotThrow(bo::validate);
    }

    @Test
    @DisplayName("CustomerBO: Missing name throws ValidationException")
    public void testMissingNameFails() {
        CustomerBO bo = new CustomerBO();
        bo.setName("");
        bo.setContactPerson("Sarah");
        bo.setEmail("sarah@example.com");
        bo.setPhone("9876543210");
        bo.setAddress("Address 1");

        assertThrows(ValidationException.class, bo::validate);
    }

    @Test
    @DisplayName("CustomerBO: Missing contact person throws ValidationException")
    public void testMissingContactPersonFails() {
        CustomerBO bo = new CustomerBO();
        bo.setName("Aero Co");
        bo.setContactPerson("   ");
        bo.setEmail("aero@example.com");
        bo.setPhone("9876543210");
        bo.setAddress("Address 1");

        assertThrows(ValidationException.class, bo::validate);
    }

    @Test
    @DisplayName("CustomerBO: Valid international phone with plus sign passes")
    public void testInternationalPhonePasses() {
        CustomerBO bo = new CustomerBO();
        bo.setName("Aero Co");
        bo.setContactPerson("Sarah");
        bo.setEmail("aero@example.com");
        bo.setPhone("+919876543210");
        bo.setAddress("Mumbai Airport");

        assertDoesNotThrow(bo::validate);
    }

    @Test
    @DisplayName("CustomerBO: Valid 10-digit phone passes")
    public void testTenDigitPhonePasses() {
        CustomerBO bo = new CustomerBO();
        bo.setName("Aero Co");
        bo.setContactPerson("Sarah");
        bo.setEmail("aero@example.com");
        bo.setPhone("9812345678");
        bo.setAddress("Delhi Airport");

        assertDoesNotThrow(bo::validate);
    }

    @Test
    @DisplayName("CustomerBO: Phone with letters throws ValidationException")
    public void testAlphaPhoneFails() {
        CustomerBO bo = new CustomerBO();
        bo.setName("Aero Co");
        bo.setContactPerson("Sarah");
        bo.setEmail("aero@example.com");
        bo.setPhone("98765abcd0");
        bo.setAddress("Delhi Airport");

        assertThrows(ValidationException.class, bo::validate);
    }

    @Test
    @DisplayName("CustomerBO: Phone too short (<7 digits) throws ValidationException")
    public void testShortPhoneFails() {
        CustomerBO bo = new CustomerBO();
        bo.setName("Aero Co");
        bo.setContactPerson("Sarah");
        bo.setEmail("aero@example.com");
        bo.setPhone("+12345");
        bo.setAddress("Address");

        assertThrows(ValidationException.class, bo::validate);
    }

    @Test
    @DisplayName("CustomerBO: Address exceeding 250 characters throws ValidationException")
    public void testAddressTooLongFails() {
        CustomerBO bo = new CustomerBO();
        bo.setName("Aero Co");
        bo.setContactPerson("Sarah");
        bo.setEmail("aero@example.com");
        bo.setPhone("9876543210");
        bo.setAddress("A".repeat(251));

        assertThrows(ValidationException.class, bo::validate);
    }

    @Test
    @DisplayName("CustomerBO: Invalid email format throws ValidationException")
    public void testInvalidEmailFails() {
        CustomerBO bo = new CustomerBO();
        bo.setName("Aero Co");
        bo.setContactPerson("Sarah");
        bo.setEmail("bad-email@");
        bo.setPhone("9876543210");
        bo.setAddress("Address");

        assertThrows(ValidationException.class, bo::validate);
    }

    @Test
    @DisplayName("CustomerBO: toPojo and fromPojo conversion")
    public void testToAndFromPojo() {
        CustomerBO bo = new CustomerBO();
        bo.setId(10L);
        bo.setCode("CUS-0010");
        bo.setName("Jetways");
        bo.setContactPerson("Bob");
        bo.setEmail("bob@jetways.com");
        bo.setPhone("9876543210");
        bo.setAddress("Terminal 3");
        bo.setStatus(CustomerStatus.ACTIVE);

        CustomerPOJO pojo = bo.toPojo();
        assertEquals(10L, pojo.getId());
        assertEquals("CUS-0010", pojo.getCode());
        assertEquals("Jetways", pojo.getName());
        assertEquals("Active", pojo.getStatus());

        CustomerBO restored = CustomerBO.fromPojo(pojo);
        assertEquals(bo.getId(), restored.getId());
        assertEquals(bo.getCode(), restored.getCode());
        assertEquals(bo.getName(), restored.getName());
        assertEquals(bo.getStatus(), restored.getStatus());
    }
}
