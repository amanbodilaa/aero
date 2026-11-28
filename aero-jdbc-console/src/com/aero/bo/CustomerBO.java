package com.aero.bo;

import com.aero.enums.CustomerStatus;
import com.aero.exception.ValidationException;
import com.aero.pojo.CustomerPOJO;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class CustomerBO {
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^(\\+[0-9]{7,15}|[0-9]{10})$");

    private Long id;
    private String code;
    private String name;
    private String contactPerson;
    private String email;
    private String phone;
    private String address;
    private CustomerStatus status;
    private LocalDateTime createdAt;
    private Long createdBy;
    private LocalDateTime updatedAt;
    private Long updatedBy;

    public void validate() {
        List<String> errors = new ArrayList<>();
        if (name == null || name.trim().isEmpty()) {
            errors.add("Customer name is required.");
        } else if (name.trim().length() > 100) {
            errors.add("Customer name cannot exceed 100 characters.");
        }

        if (contactPerson == null || contactPerson.trim().isEmpty()) {
            errors.add("Contact person is required.");
        } else if (contactPerson.trim().length() > 80) {
            errors.add("Contact person cannot exceed 80 characters.");
        }

        if (email == null || email.trim().isEmpty()) {
            errors.add("Email is required.");
        } else if (!EMAIL_PATTERN.matcher(email.trim()).matches()) {
            errors.add("Invalid email format.");
        }

        if (phone == null || phone.trim().isEmpty()) {
            errors.add("Phone number is required.");
        } else if (!PHONE_PATTERN.matcher(phone.trim()).matches()) {
            errors.add("Phone number must be 10 digits or start with + followed by 7 to 15 digits.");
        }

        if (address == null || address.trim().isEmpty()) {
            errors.add("Address is required.");
        } else if (address.trim().length() > 250) {
            errors.add("Address cannot exceed 250 characters.");
        }

        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    public CustomerPOJO toPojo() {
        CustomerPOJO p = new CustomerPOJO();
        p.setId(id);
        p.setCode(code);
        p.setName(name != null ? name.trim() : null);
        p.setContactPerson(contactPerson != null ? contactPerson.trim() : null);
        p.setEmail(email != null ? email.trim() : null);
        p.setPhone(phone != null ? phone.trim() : null);
        p.setAddress(address != null ? address.trim() : null);
        p.setStatus(status != null ? status.getValue() : "Active");
        p.setCreatedAt(createdAt);
        p.setCreatedBy(createdBy);
        p.setUpdatedAt(updatedAt);
        p.setUpdatedBy(updatedBy);
        return p;
    }

    public static CustomerBO fromPojo(CustomerPOJO p) {
        if (p == null) return null;
        CustomerBO bo = new CustomerBO();
        bo.setId(p.getId());
        bo.setCode(p.getCode());
        bo.setName(p.getName());
        bo.setContactPerson(p.getContactPerson());
        bo.setEmail(p.getEmail());
        bo.setPhone(p.getPhone());
        bo.setAddress(p.getAddress());
        bo.setStatus(p.getStatus() != null ? CustomerStatus.fromString(p.getStatus()) : CustomerStatus.ACTIVE);
        bo.setCreatedAt(p.getCreatedAt());
        bo.setCreatedBy(p.getCreatedBy());
        bo.setUpdatedAt(p.getUpdatedAt());
        bo.setUpdatedBy(p.getUpdatedBy());
        return bo;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getContactPerson() { return contactPerson; }
    public void setContactPerson(String contactPerson) { this.contactPerson = contactPerson; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public CustomerStatus getStatus() { return status; }
    public void setStatus(CustomerStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long createdBy) { this.createdBy = createdBy; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public Long getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(Long updatedBy) { this.updatedBy = updatedBy; }
}
