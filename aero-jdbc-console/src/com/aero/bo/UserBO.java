package com.aero.bo;

import com.aero.enums.Role;
import com.aero.enums.UserStatus;
import com.aero.exception.ValidationException;
import com.aero.pojo.UserPOJO;
import com.aero.util.PasswordPolicy;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class UserBO {
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private Long id;
    private String name;
    private String email;
    private String plainPassword;
    private Short roleId;
    private String roleName;
    private UserStatus status;
    private LocalDateTime lastLoginAt;
    private LocalDateTime createdAt;
    private Long createdBy;
    private LocalDateTime updatedAt;
    private Long updatedBy;

    public void validateForCreate(int minPasswordLength) {
        List<String> errors = new ArrayList<>();
        if (name == null || name.trim().isEmpty()) {
            errors.add("Name is required and cannot be blank.");
        } else if (name.trim().length() > 100) {
            errors.add("Name cannot exceed 100 characters.");
        }

        if (email == null || email.trim().isEmpty()) {
            errors.add("Email is required.");
        } else if (!EMAIL_PATTERN.matcher(email.trim()).matches()) {
            errors.add("Invalid email format.");
        }

        if (roleId == null && roleName == null) {
            errors.add("Role is required.");
        }

        if (plainPassword == null || plainPassword.isEmpty()) {
            errors.add("Password is required.");
        } else {
            errors.addAll(PasswordPolicy.validate(plainPassword, minPasswordLength));
        }

        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    public void validateForUpdate() {
        List<String> errors = new ArrayList<>();
        if (name == null || name.trim().isEmpty()) {
            errors.add("Name is required and cannot be blank.");
        } else if (name.trim().length() > 100) {
            errors.add("Name cannot exceed 100 characters.");
        }
        if (roleId == null && roleName == null) {
            errors.add("Role is required.");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    public UserPOJO toPojo() {
        UserPOJO pojo = new UserPOJO();
        pojo.setId(this.id);
        pojo.setName(this.name != null ? this.name.trim() : null);
        pojo.setEmail(this.email != null ? this.email.trim() : null);
        pojo.setRoleId(this.roleId);
        pojo.setRoleName(this.roleName);
        pojo.setStatus(this.status != null ? this.status.getValue() : "Active");
        pojo.setLastLoginAt(this.lastLoginAt);
        pojo.setCreatedAt(this.createdAt);
        pojo.setCreatedBy(this.createdBy);
        pojo.setUpdatedAt(this.updatedAt);
        pojo.setUpdatedBy(this.updatedBy);
        return pojo;
    }

    public static UserBO fromPojo(UserPOJO pojo) {
        if (pojo == null) return null;
        UserBO bo = new UserBO();
        bo.setId(pojo.getId());
        bo.setName(pojo.getName());
        bo.setEmail(pojo.getEmail());
        bo.setRoleId(pojo.getRoleId());
        bo.setRoleName(pojo.getRoleName());
        bo.setStatus(pojo.getStatus() != null ? UserStatus.fromString(pojo.getStatus()) : UserStatus.ACTIVE);
        bo.setLastLoginAt(pojo.getLastLoginAt());
        bo.setCreatedAt(pojo.getCreatedAt());
        bo.setCreatedBy(pojo.getCreatedBy());
        bo.setUpdatedAt(pojo.getUpdatedAt());
        bo.setUpdatedBy(pojo.getUpdatedBy());
        return bo;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPlainPassword() { return plainPassword; }
    public void setPlainPassword(String plainPassword) { this.plainPassword = plainPassword; }
    public Short getRoleId() { return roleId; }
    public void setRoleId(Short roleId) { this.roleId = roleId; }
    public String getRoleName() { return roleName; }
    public void setRoleName(String roleName) { this.roleName = roleName; }
    public UserStatus getStatus() { return status; }
    public void setStatus(UserStatus status) { this.status = status; }
    public LocalDateTime getLastLoginAt() { return lastLoginAt; }
    public void setLastLoginAt(LocalDateTime lastLoginAt) { this.lastLoginAt = lastLoginAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long createdBy) { this.createdBy = createdBy; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public Long getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(Long updatedBy) { this.updatedBy = updatedBy; }
}
