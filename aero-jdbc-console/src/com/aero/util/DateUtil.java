package com.aero.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public class DateUtil {
    public static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    public static final DateTimeFormatter ISO_DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static LocalDate parseDate(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(text.trim(), ISO_DATE);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid date format (must be yyyy-MM-dd): " + text);
        }
    }

    public static String formatDate(LocalDate date) {
        if (date == null) return "";
        return date.format(ISO_DATE);
    }

    public static String formatDateTime(LocalDateTime dateTime) {
        if (dateTime == null) return "";
        return dateTime.format(ISO_DATE_TIME);
    }

    public static boolean isValidDate(String text) {
        if (text == null || text.trim().isEmpty()) return false;
        try {
            LocalDate.parse(text.trim(), ISO_DATE);
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }
}
