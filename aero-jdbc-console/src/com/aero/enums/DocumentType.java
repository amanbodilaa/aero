package com.aero.enums;

public enum DocumentType {
    CONTRACT("Contract"),
    AMENDMENT("Amendment"),
    OTHER("Other");

    private final String value;

    DocumentType(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static DocumentType fromString(String text) {
        if (text == null) return null;
        for (DocumentType t : values()) {
            if (t.value.equalsIgnoreCase(text.trim()) || t.name().equalsIgnoreCase(text.trim())) {
                return t;
            }
        }
        throw new IllegalArgumentException("Unknown DocumentType: " + text);
    }
}
