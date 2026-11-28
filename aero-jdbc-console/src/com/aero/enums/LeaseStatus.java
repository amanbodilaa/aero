package com.aero.enums;

public enum LeaseStatus {
    DRAFT("Draft"),
    ACTIVE("Active"),
    DUE_FOR_RETURN("Due for Return"),
    OVERDUE("Overdue"),
    CLOSED("Closed");

    private final String value;

    LeaseStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static LeaseStatus fromString(String text) {
        if (text == null) return null;
        for (LeaseStatus s : values()) {
            if (s.value.equalsIgnoreCase(text.trim()) || s.name().equalsIgnoreCase(text.trim())) {
                return s;
            }
        }
        throw new IllegalArgumentException("Unknown LeaseStatus: " + text);
    }
}
