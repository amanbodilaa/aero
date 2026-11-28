package com.aero.enums;

public enum Frequency {
    DAILY("Daily"),
    MONTHLY("Monthly");

    private final String value;

    Frequency(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static Frequency fromString(String text) {
        if (text == null) return null;
        for (Frequency f : values()) {
            if (f.value.equalsIgnoreCase(text.trim()) || f.name().equalsIgnoreCase(text.trim())) {
                return f;
            }
        }
        throw new IllegalArgumentException("Unknown Frequency: " + text);
    }
}
