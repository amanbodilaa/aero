package com.aero.test.util;

import com.aero.util.JsonLite;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class JsonLiteTest {

    @Test
    @DisplayName("JsonLite: Constructs valid JSON with strings and numbers")
    public void testJsonCreation() {
        String json = JsonLite.create()
            .put("name", "Anita Sharma")
            .put("role_id", 1)
            .put("active", true)
            .toJson();

        assertEquals("{\"name\":\"Anita Sharma\",\"role_id\":1,\"active\":true}", json);
    }

    @Test
    @DisplayName("JsonLite: Escapes quotes, backslashes, and control characters")
    public void testJsonEscaping() {
        String json = JsonLite.create()
            .put("note", "Line 1\nLine 2 with \"quotes\" and \\backslash\\")
            .toJson();

        assertTrue(json.contains("\\\"quotes\\\""));
        assertTrue(json.contains("\\\\backslash\\\\"));
        assertTrue(json.contains("\\n"));
    }

    @Test
    @DisplayName("JsonLite: Handles null values properly")
    public void testNullValues() {
        String json = JsonLite.create()
            .put("status", null)
            .toJson();

        assertEquals("{\"status\":null}", json);
    }

    @Test
    @DisplayName("JsonLite: Empty json returns {}")
    public void testEmptyJson() {
        String json = JsonLite.create().toJson();
        assertEquals("{}", json);
    }
}
