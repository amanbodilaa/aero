package com.aero.util;

import java.util.ArrayList;
import java.util.List;

public class PasswordPolicy {
    public static List<String> validate(String password, int minLength) {
        List<String> errors = new ArrayList<>();
        if (password == null || password.length() < minLength) {
            errors.add("Password must be at least " + minLength + " characters long.");
            return errors;
        }
        boolean hasUpper = false;
        boolean hasLower = false;
        boolean hasDigit = false;
        boolean hasSpecial = false;

        for (char c : password.toCharArray()) {
            if (Character.isUpperCase(c)) hasUpper = true;
            else if (Character.isLowerCase(c)) hasLower = true;
            else if (Character.isDigit(c)) hasDigit = true;
            else hasSpecial = true;
        }

        if (!hasUpper) errors.add("Password must contain at least one uppercase letter.");
        if (!hasLower) errors.add("Password must contain at least one lowercase letter.");
        if (!hasDigit) errors.add("Password must contain at least one digit.");
        if (!hasSpecial) errors.add("Password must contain at least one special character.");

        return errors;
    }
}
