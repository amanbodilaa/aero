package com.aero.test.bo;

import com.aero.bo.UserBO;
import com.aero.enums.UserStatus;
import com.aero.exception.ValidationException;
import com.aero.pojo.UserPOJO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class UserBOTest {

    @Test
    @DisplayName("UserBO: Valid create passes validation")
    public void testValidUserCreate() {
        UserBO bo = new UserBO();
        bo.setName("John Doe");
        bo.setEmail("john.doe@example.com");
        bo.setRoleId((short) 1);
        bo.setPlainPassword("SecurePass@123");

        assertDoesNotThrow(() -> bo.validateForCreate(8));
    }

    @Test
    @DisplayName("UserBO: Blank name throws ValidationException")
    public void testBlankNameFails() {
        UserBO bo = new UserBO();
        bo.setName("   ");
        bo.setEmail("test@example.com");
        bo.setRoleId((short) 1);
        bo.setPlainPassword("SecurePass@123");

        ValidationException ex = assertThrows(ValidationException.class, () -> bo.validateForCreate(8));
        assertTrue(ex.getErrors().stream().anyMatch(e -> e.contains("Name is required")));
    }

    @Test
    @DisplayName("UserBO: Name exceeding 100 characters throws ValidationException")
    public void testNameTooLongFails() {
        UserBO bo = new UserBO();
        bo.setName("A".repeat(101));
        bo.setEmail("test@example.com");
        bo.setRoleId((short) 1);
        bo.setPlainPassword("SecurePass@123");

        ValidationException ex = assertThrows(ValidationException.class, () -> bo.validateForCreate(8));
        assertTrue(ex.getErrors().stream().anyMatch(e -> e.contains("100 characters")));
    }

    @Test
    @DisplayName("UserBO: Invalid email format throws ValidationException")
    public void testInvalidEmailFails() {
        UserBO bo = new UserBO();
        bo.setName("John Doe");
        bo.setEmail("invalid-email-no-at.com");
        bo.setRoleId((short) 1);
        bo.setPlainPassword("SecurePass@123");

        ValidationException ex = assertThrows(ValidationException.class, () -> bo.validateForCreate(8));
        assertTrue(ex.getErrors().stream().anyMatch(e -> e.contains("email format")));
    }

    @Test
    @DisplayName("UserBO: Missing role throws ValidationException")
    public void testMissingRoleFails() {
        UserBO bo = new UserBO();
        bo.setName("John Doe");
        bo.setEmail("john@example.com");
        bo.setRoleId(null);
        bo.setPlainPassword("SecurePass@123");

        ValidationException ex = assertThrows(ValidationException.class, () -> bo.validateForCreate(8));
        assertTrue(ex.getErrors().stream().anyMatch(e -> e.contains("Role is required")));
    }

    @Test
    @DisplayName("UserBO: Password shorter than min length fails")
    public void testPasswordTooShortFails() {
        UserBO bo = new UserBO();
        bo.setName("John Doe");
        bo.setEmail("john@example.com");
        bo.setRoleId((short) 1);
        bo.setPlainPassword("Pass1!");

        ValidationException ex = assertThrows(ValidationException.class, () -> bo.validateForCreate(8));
        assertTrue(ex.getErrors().stream().anyMatch(e -> e.contains("at least 8 characters")));
    }

    @Test
    @DisplayName("UserBO: Password missing uppercase fails")
    public void testPasswordMissingUpperFails() {
        UserBO bo = new UserBO();
        bo.setName("John");
        bo.setEmail("john@example.com");
        bo.setRoleId((short) 1);
        bo.setPlainPassword("lowercase1!");

        ValidationException ex = assertThrows(ValidationException.class, () -> bo.validateForCreate(8));
        assertTrue(ex.getErrors().stream().anyMatch(e -> e.contains("uppercase letter")));
    }

    @Test
    @DisplayName("UserBO: Password missing special char fails")
    public void testPasswordMissingSpecialFails() {
        UserBO bo = new UserBO();
        bo.setName("John");
        bo.setEmail("john@example.com");
        bo.setRoleId((short) 1);
        bo.setPlainPassword("NoSpecial1234");

        ValidationException ex = assertThrows(ValidationException.class, () -> bo.validateForCreate(8));
        assertTrue(ex.getErrors().stream().anyMatch(e -> e.contains("special character")));
    }

    @Test
    @DisplayName("UserBO: validateForUpdate requires name and role")
    public void testValidateForUpdate() {
        UserBO bo = new UserBO();
        bo.setName("Updated Name");
        bo.setRoleId((short) 2);
        assertDoesNotThrow(bo::validateForUpdate);

        bo.setName("");
        assertThrows(ValidationException.class, bo::validateForUpdate);
    }

    @Test
    @DisplayName("UserBO: toPojo and fromPojo bidirectional mapping")
    public void testToAndFromPojo() {
        UserBO bo = new UserBO();
        bo.setId(42L);
        bo.setName("Alice");
        bo.setEmail("alice@example.com");
        bo.setRoleId((short) 3);
        bo.setStatus(UserStatus.ACTIVE);

        UserPOJO pojo = bo.toPojo();
        assertEquals(42L, pojo.getId());
        assertEquals("Alice", pojo.getName());
        assertEquals("alice@example.com", pojo.getEmail());
        assertEquals((short) 3, pojo.getRoleId());
        assertEquals("Active", pojo.getStatus());

        UserBO restored = UserBO.fromPojo(pojo);
        assertEquals(bo.getId(), restored.getId());
        assertEquals(bo.getName(), restored.getName());
        assertEquals(bo.getEmail(), restored.getEmail());
        assertEquals(bo.getStatus(), restored.getStatus());
    }
}
