package com.aero.enums;

public enum Role {
    ADMIN("Admin"),
    OPERATIONS("Operations"),
    FINANCE("Finance"),
    BUSINESS_MANAGER("Business Manager");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static Role fromString(String text) {
        if (text == null) return null;
        for (Role r : Role.values()) {
            if (r.displayName.equalsIgnoreCase(text.trim()) || r.name().equalsIgnoreCase(text.trim())) {
                return r;
            }
        }
        throw new IllegalArgumentException("Unknown role: " + text);
    }
}
