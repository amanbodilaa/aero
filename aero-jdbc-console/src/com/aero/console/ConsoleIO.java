package com.aero.console;

import java.io.Console;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

public class ConsoleIO {
    public static class CancelException extends RuntimeException {
        public CancelException() {
            super("Action cancelled by user.");
        }
    }

    private static final Scanner scanner = new Scanner(System.in);
    private static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public static String readLine(String prompt, String defaultValue) {
        if (defaultValue != null && !defaultValue.isEmpty()) {
            System.out.print(prompt + " [" + defaultValue + "]: ");
        } else {
            System.out.print(prompt + ": ");
        }
        String line = scanner.nextLine();
        if (line == null) {
            return defaultValue != null ? defaultValue : "";
        }
        line = line.trim();
        if ("/cancel".equalsIgnoreCase(line)) {
            throw new CancelException();
        }
        if (line.isEmpty() && defaultValue != null) {
            return defaultValue;
        }
        return line;
    }

    public static String readMandatoryLine(String prompt) {
        while (true) {
            String val = readLine(prompt, null);
            if (!val.isEmpty()) {
                return val;
            }
            printError("This field is required. Type /cancel to abort.");
        }
    }

    public static String readPassword(String prompt) {
        Console console = System.console();
        if (console != null) {
            System.out.print(prompt + ": ");
            char[] chars = console.readPassword();
            if (chars == null) return "";
            String pass = new String(chars);
            if ("/cancel".equalsIgnoreCase(pass.trim())) {
                throw new CancelException();
            }
            return pass;
        } else {
            printWarn("No secure console detected; password entry will be echoed.");
            return readMandatoryLine(prompt);
        }
    }

    public static Integer readInt(String prompt, Integer defaultValue) {
        while (true) {
            String val = readLine(prompt, defaultValue != null ? defaultValue.toString() : null);
            if (val.isEmpty()) return defaultValue;
            try {
                return Integer.parseInt(val);
            } catch (NumberFormatException e) {
                printError("Please enter a valid integer (or /cancel).");
            }
        }
    }

    public static LocalDate readDate(String prompt, LocalDate defaultValue) {
        String defStr = defaultValue != null ? defaultValue.format(ISO_DATE) : null;
        while (true) {
            String val = readLine(prompt + " (yyyy-MM-dd)", defStr);
            if (val.isEmpty()) return defaultValue;
            try {
                return LocalDate.parse(val, ISO_DATE);
            } catch (DateTimeParseException e) {
                printError("Invalid date format. Expected yyyy-MM-dd (or /cancel).");
            }
        }
    }

    public static boolean confirm(String prompt) {
        while (true) {
            System.out.print(prompt + " (y/n): ");
            String line = scanner.nextLine();
            if (line == null) return false;
            line = line.trim().toLowerCase();
            if ("y".equals(line) || "yes".equals(line)) return true;
            if ("n".equals(line) || "no".equals(line)) return false;
            printError("Please enter 'y' or 'n'.");
        }
    }

    public static void printOk(String message) {
        System.out.println("[OK] " + message);
    }

    public static void printError(String message) {
        System.out.println("[ERROR] " + message);
    }

    public static void printWarn(String message) {
        System.out.println("[WARN] " + message);
    }

    public static void pressEnterToContinue() {
        System.out.print("\nPress [Enter] to continue...");
        scanner.nextLine();
    }
}
