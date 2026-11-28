package com.aero.enums;

public enum ReturnCondition {
    GOOD("Good"),
    MINOR_DAMAGE("Minor Damage"),
    MAJOR_DAMAGE("Major Damage");

    private final String value;

    ReturnCondition(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static ReturnCondition fromString(String text) {
        if (text == null) return null;
        for (ReturnCondition c : values()) {
            if (c.value.equalsIgnoreCase(text.trim()) || c.name().equalsIgnoreCase(text.trim())) {
                return c;
            }
        }
        throw new IllegalArgumentException("Unknown ReturnCondition: " + text);
    }
}
