package com.aero.enums;

public enum AssetType {
    AIRCRAFT("Aircraft"),
    ENGINE("Engine"),
    AVIONICS("Avionics"),
    GROUND_EQUIPMENT("Ground Equipment"),
    OTHER("Other");

    private final String value;

    AssetType(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static AssetType fromString(String text) {
        if (text == null) return null;
        for (AssetType t : values()) {
            if (t.value.equalsIgnoreCase(text.trim()) || t.name().equalsIgnoreCase(text.trim())) {
                return t;
            }
        }
        throw new IllegalArgumentException("Unknown AssetType: " + text);
    }
}
