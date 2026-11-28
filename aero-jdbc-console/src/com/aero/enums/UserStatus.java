package com.aero.enums;

public enum UserStatus {
    ACTIVE("Active"),
    INACTIVE("Inactive");

    private final String value;

    UserStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static UserStatus fromString(String text) {
        if (text == null) return null;
        for (UserStatus s : values()) {
            if (s.value.equalsIgnoreCase(text.trim()) || s.name().equalsIgnoreCase(text.trim())) {
                return s;
            }
        }
        throw new IllegalArgumentException("Unknown UserStatus: " + text);
    }
}
