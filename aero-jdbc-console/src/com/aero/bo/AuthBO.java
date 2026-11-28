package com.aero.bo;

import com.aero.exception.ValidationException;
import com.aero.util.PasswordPolicy;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class AuthBO {
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private String email;
    private String password;
    private String resetToken;
    private String newPassword;
    private String confirmPassword;

    public void validateLogin() {
        List<String> errors = new ArrayList<>();
        if (email == null || email.trim().isEmpty()) {
            errors.add("Email is required.");
        }
        if (password == null || password.isEmpty()) {
            errors.add("Password is required.");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    public void validateResetRequest() {
        if (email == null || email.trim().isEmpty()) {
            throw new ValidationException("Email is required.");
        }
        if (!EMAIL_PATTERN.matcher(email.trim()).matches()) {
            throw new ValidationException("Invalid email format.");
        }
    }

    public void validateResetCompletion(int minPasswordLength) {
        List<String> errors = new ArrayList<>();
        if (resetToken == null || resetToken.trim().isEmpty()) {
            errors.add("Reset token is required.");
        }
        if (newPassword == null || newPassword.isEmpty()) {
            errors.add("New password is required.");
        } else {
            errors.addAll(PasswordPolicy.validate(newPassword, minPasswordLength));
        }
        if (confirmPassword == null || !confirmPassword.equals(newPassword)) {
            errors.add("Password confirmation does not match new password.");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getResetToken() { return resetToken; }
    public void setResetToken(String resetToken) { this.resetToken = resetToken; }
    public String getNewPassword() { return newPassword; }
    public void setNewPassword(String newPassword) { this.newPassword = newPassword; }
    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
}
