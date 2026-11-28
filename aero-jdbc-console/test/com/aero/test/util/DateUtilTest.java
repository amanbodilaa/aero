package com.aero.test.util;

import com.aero.util.DateUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

public class DateUtilTest {

    @Test
    @DisplayName("DateUtil: parseDate parses standard ISO format")
    public void testParseDateValid() {
        LocalDate date = DateUtil.parseDate("2026-11-28");
        assertNotNull(date);
        assertEquals(2026, date.getYear());
        assertEquals(11, date.getMonthValue());
        assertEquals(28, date.getDayOfMonth());
    }

    @Test
    @DisplayName("DateUtil: parseDate returns null for null or empty string")
    public void testParseDateEmpty() {
        assertNull(DateUtil.parseDate(null));
        assertNull(DateUtil.parseDate("   "));
    }

    @Test
    @DisplayName("DateUtil: parseDate throws exception for invalid format")
    public void testParseDateInvalid() {
        assertThrows(IllegalArgumentException.class, () -> DateUtil.parseDate("28-11-2026"));
        assertThrows(IllegalArgumentException.class, () -> DateUtil.parseDate("invalid"));
    }

    @Test
    @DisplayName("DateUtil: formatDate formats properly or returns empty for null")
    public void testFormatDate() {
        assertEquals("2026-05-15", DateUtil.formatDate(LocalDate.of(2026, 5, 15)));
        assertEquals("", DateUtil.formatDate(null));
    }

    @Test
    @DisplayName("DateUtil: formatDateTime formats properly or returns empty for null")
    public void testFormatDateTime() {
        LocalDateTime dt = LocalDateTime.of(2026, 11, 28, 14, 30, 0);
        assertEquals("2026-11-28 14:30:00", DateUtil.formatDateTime(dt));
        assertEquals("", DateUtil.formatDateTime(null));
    }

    @Test
    @DisplayName("DateUtil: isValidDate verifies date correctness including leap years")
    public void testIsValidDate() {
        assertTrue(DateUtil.isValidDate("2026-02-28"));
        assertFalse(DateUtil.isValidDate("2026-02-29")); // 2026 not a leap year
        assertTrue(DateUtil.isValidDate("2024-02-29"));  // 2024 is a leap year
        assertFalse(DateUtil.isValidDate("not-a-date"));
        assertFalse(DateUtil.isValidDate(""));
        assertFalse(DateUtil.isValidDate(null));
    }
}
