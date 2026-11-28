package com.aero.enums;

public enum ChargeType {
    BASE_LEASE_RATE("Base Lease Rate"),
    MAINTENANCE("Maintenance"),
    INSURANCE("Insurance"),
    OTHER("Other");

    private final String value;

    ChargeType(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static ChargeType fromString(String text) {
        if (text == null) return null;
        for (ChargeType t : values()) {
            if (t.value.equalsIgnoreCase(text.trim()) || t.name().equalsIgnoreCase(text.trim())) {
                return t;
            }
        }
        throw new IllegalArgumentException("Unknown ChargeType: " + text);
    }
}
