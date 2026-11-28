package com.aero.enums;

public enum BillingStatus {
    DRAFT("Draft"),
    PENDING("Pending"),
    INVOICED("Invoiced"),
    CLOSED("Closed"),
    CANCELLED("Cancelled");

    private final String value;

    BillingStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static BillingStatus fromString(String text) {
        if (text == null) return null;
        for (BillingStatus s : values()) {
            if (s.value.equalsIgnoreCase(text.trim()) || s.name().equalsIgnoreCase(text.trim())) {
                return s;
            }
        }
        throw new IllegalArgumentException("Unknown BillingStatus: " + text);
    }
}
