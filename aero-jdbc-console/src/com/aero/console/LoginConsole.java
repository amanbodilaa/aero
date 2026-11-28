package com.aero.console;

import com.aero.bo.AuthBO;
import com.aero.exception.AeroException;
import com.aero.service.AuthService;
import com.aero.service.UserService;

public class LoginConsole {
    private final AuthService authService = new AuthService();
    private final UserService userService = new UserService();

    public void start() {
        while (true) {
            System.out.println("\n========================================================");
            System.out.println("   Aero Service Cost Optimization Platform");
            System.out.println("========================================================");
            System.out.println(" 1. Login");
            System.out.println(" 2. Forgot / Reset Password");
            System.out.println(" 0. Exit");
            System.out.println("========================================================");

            String choice = ConsoleIO.readLine("Enter option", "1");
            if ("0".equals(choice)) {
                System.out.println("Exiting application. Goodbye!");
                break;
            } else if ("1".equals(choice)) {
                handleLogin();
            } else if ("2".equals(choice)) {
                handleReset();
            } else {
                ConsoleIO.printError("Invalid option.");
            }
        }
    }

    private void handleLogin() {
        try {
            System.out.println("\n--- User Login ---");
            AuthBO authBO = new AuthBO();
            authBO.setEmail(ConsoleIO.readMandatoryLine("Email"));
            authBO.setPassword(ConsoleIO.readPassword("Password"));
            authBO.validateLogin();

            if (authService.login(authBO.getEmail(), authBO.getPassword())) {
                ConsoleIO.printOk("Login successful!");
                new MainMenu().display();
            }
        } catch (ConsoleIO.CancelException e) {
            ConsoleIO.printWarn(e.getMessage());
        } catch (AeroException e) {
            ConsoleIO.printError(e.getMessage());
        } catch (Exception e) {
            ConsoleIO.printError("An unexpected error occurred: " + e.getMessage());
        }
    }

    private void handleReset() {
        try {
            System.out.println("\n--- Password Reset Flow ---");
            System.out.println("1. Request Reset Link (outbox)");
            System.out.println("2. Enter Reset Token & Set New Password");
            System.out.println("0. Back");
            String sub = ConsoleIO.readLine("Enter option", "1");

            if ("1".equals(sub)) {
                AuthBO authBO = new AuthBO();
                authBO.setEmail(ConsoleIO.readMandatoryLine("Enter your registered email"));
                authBO.validateResetRequest();
                authService.requestPasswordReset(authBO.getEmail());
                ConsoleIO.printOk("If the email exists and is active, a reset link has been dispatched to outbox/.");
            } else if ("2".equals(sub)) {
                AuthBO authBO = new AuthBO();
                authBO.setResetToken(ConsoleIO.readMandatoryLine("Enter 64-character token"));
                int minLen = userService.getMinPasswordLength();
                authBO.setNewPassword(ConsoleIO.readPassword("New Password"));
                authBO.setConfirmPassword(ConsoleIO.readPassword("Confirm New Password"));
                authBO.validateResetCompletion(minLen);

                authService.completePasswordReset(authBO.getResetToken(), authBO.getNewPassword());
                ConsoleIO.printOk("Password reset successfully! You may now login.");
            }
        } catch (ConsoleIO.CancelException e) {
            ConsoleIO.printWarn(e.getMessage());
        } catch (AeroException e) {
            ConsoleIO.printError(e.getMessage());
        } catch (Exception e) {
            ConsoleIO.printError("Password reset failed: " + e.getMessage());
        }
    }
}
