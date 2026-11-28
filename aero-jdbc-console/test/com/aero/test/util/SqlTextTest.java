package com.aero.test.util;

import com.aero.util.SqlText;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class SqlTextTest {

    @Test
    @DisplayName("SqlText: Escapes percent wildcard")
    public void testEscapePercent() {
        assertEquals("50\\% off", SqlText.escapeLike("50% off"));
    }

    @Test
    @DisplayName("SqlText: Escapes underscore wildcard")
    public void testEscapeUnderscore() {
        assertEquals("user\\_name", SqlText.escapeLike("user_name"));
    }

    @Test
    @DisplayName("SqlText: Escapes backslash")
    public void testEscapeBackslash() {
        assertEquals("path\\\\folder", SqlText.escapeLike("path\\folder"));
    }

    @Test
    @DisplayName("SqlText: Handles empty or null strings")
    public void testEmptyAndNull() {
        assertEquals("", SqlText.escapeLike(""));
        assertEquals("", SqlText.escapeLike(null));
    }
}
