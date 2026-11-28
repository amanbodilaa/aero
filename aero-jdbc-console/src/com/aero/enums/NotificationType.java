package com.aero.enums;

public enum NotificationType {
    UPCOMING_30("Upcoming-30"),
    UPCOMING_15("Upcoming-15"),
    UPCOMING_7("Upcoming-7"),
    OVERDUE("Overdue");

    private final String value;

    NotificationType(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static NotificationType fromString(String text) {
        if (text == null) return null;
        for (NotificationType t : values()) {
            if (t.value.equalsIgnoreCase(text.trim()) || t.name().equalsIgnoreCase(text.trim())) {
                return t;
            }
        }
        throw new IllegalArgumentException("Unknown NotificationType: " + text);
    }
}
