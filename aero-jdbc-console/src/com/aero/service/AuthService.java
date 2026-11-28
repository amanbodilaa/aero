package com.aero.service;

import com.aero.dao.ResetTokenDAO;
import com.aero.dao.SettingsDAO;
import com.aero.dao.UserDAO;
import com.aero.dao.impl.ResetTokenDAOImpl;
import com.aero.dao.impl.SettingsDAOImpl;
import com.aero.dao.impl.UserDAOImpl;
import com.aero.enums.Role;
import com.aero.exception.AeroException;
import com.aero.exception.BusinessRuleException;
import com.aero.exception.ValidationException;
import com.aero.pojo.ResetTokenPOJO;
import com.aero.pojo.UserPOJO;
import com.aero.util.Config;
import com.aero.util.JsonLite;
import com.aero.util.Session;
import com.aero.util.TransactionManager;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;

public class AuthService {
    private final UserDAO userDAO = new UserDAOImpl();
    private final ResetTokenDAO resetTokenDAO = new ResetTokenDAOImpl();
    private final SettingsDAO settingsDAO = new SettingsDAOImpl();
    private final AuditService auditService = new AuditService();

    public boolean login(String email, String plainPassword) {
        return TransactionManager.run(conn -> {
            UserPOJO user = userDAO.findByEmail(conn, email);
            if (user == null) {
                // Unknown email: generic error, audit login failed with typed email and role Unknown
                auditService.record(conn, "Login Failed", "Session", null, null, null,
                    JsonLite.create().put("email", email).put("role", "Unknown").toJson(), "User does not exist");
                throw new BusinessRuleException("Invalid email or password.");
            }

            if (!"Active".equalsIgnoreCase(user.getStatus())) {
                auditService.record(conn, "Login Failed", "Session", user.getId(), null, null,
                    JsonLite.create().put("email", email).put("status", user.getStatus()).toJson(), "Account is inactive");
                throw new BusinessRuleException("Your account is inactive. Please contact an administrator.");
            }

            boolean valid = userDAO.verifyPassword(conn, email, plainPassword);
            if (!valid) {
                auditService.record(conn, "Login Failed", "Session", user.getId(), null, null,
                    JsonLite.create().put("email", email).toJson(), "Incorrect password");
                throw new BusinessRuleException("Invalid email or password.");
            }

            // Success
            userDAO.updateLastLogin(conn, user.getId());
            Role role = Role.fromString(user.getRoleName());
            Session.login(user.getId(), user.getName(), user.getEmail(), role);

            auditService.record(conn, "Login", "Session", user.getId(), null, null, null, "Successful login");
            return true;
        });
    }

    public void logout() {
        if (Session.isLoggedIn()) {
            TransactionManager.runVoid(conn -> {
                auditService.record(conn, "Logout", "Session", Session.getUserId(), null, null, null, "User logged out");
            });
            Session.logout();
        }
    }

    public void requestPasswordReset(String email) {
        TransactionManager.runVoid(conn -> {
            UserPOJO user = userDAO.findByEmail(conn, email);
            // Always return silently to console so email enumeration is not exposed
            if (user != null && "Active".equalsIgnoreCase(user.getStatus())) {
                int expireMinutes = settingsDAO.getInt(conn, "reset_token_minutes", 30);

                // Generate 32-byte secure token
                byte[] bytes = new byte[32];
                new SecureRandom().nextBytes(bytes);
                StringBuilder hexToken = new StringBuilder();
                for (byte b : bytes) {
                    hexToken.append(String.format("%02x", b));
                }
                String rawToken = hexToken.toString();
                String tokenHash = sha256(rawToken);

                resetTokenDAO.insert(conn, user.getId(), tokenHash, expireMinutes);

                // Write outbox simulated email file
                writeOutboxEmail(user.getEmail(), rawToken, expireMinutes);

                auditService.record(conn, "Password Reset", "User", user.getId(), null, null,
                    JsonLite.create().put("email", user.getEmail()).toJson(), "Password reset link generated and sent to outbox");
            }
        });
    }

    public void completePasswordReset(String rawToken, String newPassword) {
        TransactionManager.runVoid(conn -> {
            String tokenHash = sha256(rawToken);
            ResetTokenPOJO token = resetTokenDAO.findValidByHash(conn, tokenHash);
            if (token == null) {
                throw new ValidationException("Invalid or expired password reset token.");
            }

            userDAO.setPassword(conn, token.getUserId(), newPassword, token.getUserId());
            resetTokenDAO.markUsed(conn, token.getId());

            auditService.record(conn, "Password Reset", "User", token.getUserId(), null, null, null, "Password reset successfully completed");
        });
    }

    private void writeOutboxEmail(String toEmail, String rawToken, int expireMinutes) {
        File outboxDir = new File(Config.getOutboxDir());
        if (!outboxDir.exists()) outboxDir.mkdirs();
        File emailFile = new File(outboxDir, "reset-" + System.currentTimeMillis() + ".txt");
        try (FileWriter fw = new FileWriter(emailFile)) {
            fw.write("To: " + toEmail + "\n");
            fw.write("Subject: Password Reset Request\n");
            fw.write("Date: " + LocalDateTime.now() + "\n\n");
            fw.write("Hello,\n\n");
            fw.write("You requested a password reset. Use the following token to reset your password:\n");
            fw.write(rawToken + "\n\n");
            fw.write("This token will expire in " + expireMinutes + " minutes.\n");
        } catch (IOException e) {
            System.err.println("Warning: could not write to outbox: " + e.getMessage());
        }
    }

    private String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(input.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm missing", e);
        }
    }
}
