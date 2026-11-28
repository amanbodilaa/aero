package com.aero.enums;

public enum CustomerStatus {
    ACTIVE("Active"),
    INACTIVE("Inactive");

    private final String value;

    CustomerStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static CustomerStatus fromString(String text) {
        if (text == null) return null;
        for (CustomerStatus s : values()) {
            if (s.value.equalsIgnoreCase(text.trim()) || s.name().equalsIgnoreCase(text.trim())) {
                return s;
            }
        }
        throw new IllegalArgumentException("Unknown CustomerStatus: " + text);
    }
}
