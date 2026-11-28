package com.aero.test.util;

import com.aero.util.CsvWriter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class CsvWriterTest {

    @Test
    @DisplayName("CsvWriter: Generates CSV with RFC 4180 quoting and header")
    public void testStandardCsv() throws Exception {
        List<String> headers = Arrays.asList("ID", "Name", "City");
        List<List<String>> rows = Arrays.asList(
            Arrays.asList("1", "John Doe", "New York"),
            Arrays.asList("2", "Jane Smith", "London")
        );

        File f = CsvWriter.writeCsv("test-standard", headers, rows);
        assertNotNull(f);
        assertTrue(f.exists());

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            assertEquals("ID,Name,City", reader.readLine());
            assertEquals("1,John Doe,New York", reader.readLine());
        } finally {
            f.delete();
        }
    }

    @Test
    @DisplayName("CsvWriter: Quotes cells containing commas")
    public void testCommaEscaping() throws Exception {
        List<String> headers = Arrays.asList("Name", "Address");
        List<List<String>> rows = Arrays.asList(
            Arrays.asList("Skyline Charters", "Hangar 4, Sardar Patel Airport, Ahmedabad")
        );

        File f = CsvWriter.writeCsv("test-comma", headers, rows);
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            reader.readLine(); // skip header
            String line = reader.readLine();
            assertTrue(line.contains("\"Hangar 4, Sardar Patel Airport, Ahmedabad\""));
        } finally {
            f.delete();
        }
    }

    @Test
    @DisplayName("CsvWriter: Doubles quotes inside quoted cells")
    public void testQuoteEscaping() throws Exception {
        List<String> headers = Arrays.asList("Title");
        List<List<String>> rows = Arrays.asList(
            Arrays.asList("The \"Fast\" Carrier")
        );

        File f = CsvWriter.writeCsv("test-quotes", headers, rows);
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            reader.readLine();
            String line = reader.readLine();
            assertEquals("\"The \"\"Fast\"\" Carrier\"", line);
        } finally {
            f.delete();
        }
    }

    @Test
    @DisplayName("CsvWriter: Formula injection protection prepends apostrophe to =, +, -, @")
    public void testFormulaInjectionProtection() throws Exception {
        List<String> headers = Arrays.asList("Formula");
        List<List<String>> rows = Arrays.asList(
            Arrays.asList("=SUM(A1:A10)"),
            Arrays.asList("+cmd|' /C calc'!A0"),
            Arrays.asList("-100"),
            Arrays.asList("@SUM")
        );

        File f = CsvWriter.writeCsv("test-formula", headers, rows);
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            reader.readLine();
            assertEquals("'=SUM(A1:A10)", reader.readLine());
            assertEquals("'+cmd|' /C calc'!A0", reader.readLine());
            assertEquals("'-100", reader.readLine());
            assertEquals("'@SUM", reader.readLine());
        } finally {
            f.delete();
        }
    }
}
