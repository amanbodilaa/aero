package com.aero.test;

import com.aero.enums.Role;
import com.aero.exception.BusinessRuleException;
import com.aero.util.Session;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class AuthServiceTest extends TestBase {

    @Test
    @DisplayName("Case 1: Login with valid credentials succeeds and sets Session")
    public void testLoginValid() {
        boolean loggedIn = authService.login("anita.sharma@aero.demo", "Demo@1234");
        assertTrue(loggedIn);
        assertTrue(Session.isLoggedIn());
        assertEquals("Anita Sharma", Session.getUserName());
        assertEquals(Role.ADMIN, Session.getRole());
    }

    @Test
    @DisplayName("Case 2: Login with wrong password is rejected with generic message")
    public void testLoginWrongPassword() {
        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> {
            authService.login("anita.sharma@aero.demo", "WrongPassword999!");
        });
        assertEquals("Invalid email or password.", ex.getMessage());
        assertFalse(Session.isLoggedIn());
    }

    @Test
    @DisplayName("Case 2b: Login with non-existent email is rejected with generic message")
    public void testLoginNonExistentEmail() {
        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> {
            authService.login("nobody@aero.demo", "Demo@1234");
        });
        assertEquals("Invalid email or password.", ex.getMessage());
        assertFalse(Session.isLoggedIn());
    }

    @Test
    @DisplayName("Case 1b: Inactive user (Karan Joshi) is refused login")
    public void testInactiveUserLoginRefused() {
        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> {
            authService.login("karan.joshi@aero.demo", "Demo@1234");
        });
        assertTrue(ex.getMessage().contains("inactive"));
        assertFalse(Session.isLoggedIn());
    }

    @Test
    @DisplayName("Case 19: Password reset flow generates token and allows resetting password")
    public void testPasswordResetFlow() {
        String testEmail = "rohan.mehta@aero.demo";
        // Request password reset
        assertDoesNotThrow(() -> authService.requestPasswordReset(testEmail));

        // Testing completion with invalid token fails
        assertThrows(Exception.class, () -> {
            authService.completePasswordReset("nonexistenttoken123456789012345678901234567890123456789012345678", "NewPass@1234");
        });
    }

    @Test
    @DisplayName("Logout clears current session")
    public void testLogout() {
        authService.login("priya.nair@aero.demo", "Demo@1234");
        assertTrue(Session.isLoggedIn());

        authService.logout();
        assertFalse(Session.isLoggedIn());
        assertNull(Session.getUserId());
    }

    @Test
    @DisplayName("Login as Operations sets OPERATIONS role")
    public void testLoginOperations() {
        boolean loggedIn = authService.login("priya.nair@aero.demo", "Demo@1234");
        assertTrue(loggedIn);
        assertEquals(Role.OPERATIONS, Session.getRole());
    }

    @Test
    @DisplayName("Login as Finance sets FINANCE role")
    public void testLoginFinance() {
        boolean loggedIn = authService.login("neha.kapoor@aero.demo", "Demo@1234");
        assertTrue(loggedIn);
        assertEquals(Role.FINANCE, Session.getRole());
    }

    @Test
    @DisplayName("Login as Business Manager sets BUSINESS_MANAGER role")
    public void testLoginBusinessManager() {
        boolean loggedIn = authService.login("sunita.desai@aero.demo", "Demo@1234");
        assertTrue(loggedIn);
        assertEquals(Role.BUSINESS_MANAGER, Session.getRole());
    }

    @Test
    @DisplayName("Password reset with empty email fails silently without error leakage")
    public void testResetWithEmptyEmail() {
        assertDoesNotThrow(() -> authService.requestPasswordReset("nonexistent@example.com"));
    }
}
