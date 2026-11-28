package com.aero.test.util;

import com.aero.util.PasswordPolicy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class PasswordPolicyTest {

    @Test
    @DisplayName("PasswordPolicy: Valid password returns no errors")
    public void testValidPassword() {
        List<String> errors = PasswordPolicy.validate("AeroSecure@2026", 8);
        assertTrue(errors.isEmpty(), "Should have no policy violations");
    }

    @Test
    @DisplayName("PasswordPolicy: Null or short password is rejected")
    public void testShortPassword() {
        List<String> errorsNull = PasswordPolicy.validate(null, 8);
        assertFalse(errorsNull.isEmpty());

        List<String> errorsShort = PasswordPolicy.validate("Pass1!", 8);
        assertTrue(errorsShort.stream().anyMatch(e -> e.contains("at least 8 characters")));
    }

    @Test
    @DisplayName("PasswordPolicy: Missing uppercase is rejected")
    public void testMissingUpper() {
        List<String> errors = PasswordPolicy.validate("aerosecure@2026", 8);
        assertTrue(errors.stream().anyMatch(e -> e.contains("uppercase letter")));
    }

    @Test
    @DisplayName("PasswordPolicy: Missing lowercase is rejected")
    public void testMissingLower() {
        List<String> errors = PasswordPolicy.validate("AEROSECURE@2026", 8);
        assertTrue(errors.stream().anyMatch(e -> e.contains("lowercase letter")));
    }

    @Test
    @DisplayName("PasswordPolicy: Missing digit is rejected")
    public void testMissingDigit() {
        List<String> errors = PasswordPolicy.validate("AeroSecure@Password", 8);
        assertTrue(errors.stream().anyMatch(e -> e.contains("digit")));
    }

    @Test
    @DisplayName("PasswordPolicy: Missing special character is rejected")
    public void testMissingSpecial() {
        List<String> errors = PasswordPolicy.validate("AeroSecure2026", 8);
        assertTrue(errors.stream().anyMatch(e -> e.contains("special character")));
    }

    @Test
    @DisplayName("PasswordPolicy: Supports variable minimum length constraint (e.g. 10 chars)")
    public void testCustomMinLength() {
        List<String> errors8 = PasswordPolicy.validate("Pass@123", 8);
        assertTrue(errors8.isEmpty());

        List<String> errors10 = PasswordPolicy.validate("Pass@123", 10);
        assertTrue(errors10.stream().anyMatch(e -> e.contains("at least 10 characters")));
    }

    @Test
    @DisplayName("PasswordPolicy: Multiple violations detected at once")
    public void testMultipleViolations() {
        List<String> errors = PasswordPolicy.validate("simple", 8);
        assertTrue(errors.size() >= 3, "Should report length, uppercase, digit, and special char violations");
    }
}
