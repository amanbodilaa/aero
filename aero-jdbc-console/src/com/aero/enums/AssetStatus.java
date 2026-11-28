package com.aero.enums;

public enum AssetStatus {
    AVAILABLE("Available"),
    LEASED("Leased"),
    UNDER_MAINTENANCE("Under Maintenance"),
    RETIRED("Retired");

    private final String value;

    AssetStatus(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static AssetStatus fromString(String text) {
        if (text == null) return null;
        for (AssetStatus s : values()) {
            if (s.value.equalsIgnoreCase(text.trim()) || s.name().equalsIgnoreCase(text.trim())) {
                return s;
            }
        }
        throw new IllegalArgumentException("Unknown AssetStatus: " + text);
    }
}
