package com.aero.console;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class TablePrinter {

    public static void printTable(List<String> headers, List<List<String>> rows) {
        if (headers == null || headers.isEmpty()) return;
        if (rows == null) rows = new ArrayList<>();

        int colCount = headers.size();
        int[] widths = new int[colCount];

        for (int i = 0; i < colCount; i++) {
            widths[i] = headers.get(i) != null ? headers.get(i).length() : 0;
        }

        for (List<String> row : rows) {
            for (int i = 0; i < colCount && i < row.size(); i++) {
                String val = row.get(i);
                int len = val != null ? val.length() : 0;
                if (len > widths[i]) {
                    widths[i] = len;
                }
            }
        }

        // Cap column width to 45 chars for table neatness
        for (int i = 0; i < colCount; i++) {
            if (widths[i] > 45) {
                widths[i] = 45;
            }
            if (widths[i] < 4) {
                widths[i] = 4;
            }
        }

        // Horizontal separator
        StringBuilder sep = new StringBuilder("+");
        for (int w : widths) {
            char[] hyphens = new char[w + 2];
            Arrays.fill(hyphens, '-');
            sep.append(new String(hyphens)).append("+");
        }

        System.out.println(sep);

        // Header row
        StringBuilder headerLine = new StringBuilder("|");
        for (int i = 0; i < colCount; i++) {
            headerLine.append(" ").append(padRight(truncate(headers.get(i), widths[i]), widths[i])).append(" |");
        }
        System.out.println(headerLine);
        System.out.println(sep);

        // Data rows
        if (rows.isEmpty()) {
            System.out.println("| " + padRight("No records found.", sep.length() - 4) + " |");
            System.out.println(sep);
            return;
        }

        for (List<String> row : rows) {
            StringBuilder rowLine = new StringBuilder("|");
            for (int i = 0; i < colCount; i++) {
                String val = (i < row.size() && row.get(i) != null) ? row.get(i) : "";
                rowLine.append(" ").append(padRight(truncate(val, widths[i]), widths[i])).append(" |");
            }
            System.out.println(rowLine);
        }
        System.out.println(sep);
    }

    public static String renderPagingPrompt(int page, int totalPages, int totalRecords) {
        return String.format("Page %d of %d (%d records)  [N]ext [P]revious [Q]uit",
            page, totalPages > 0 ? totalPages : 1, totalRecords);
    }

    private static String truncate(String s, int maxLen) {
        if (s == null) return "";
        if (s.length() <= maxLen) return s;
        if (maxLen <= 3) return s.substring(0, maxLen);
        return s.substring(0, maxLen - 3) + "...";
    }

    private static String padRight(String s, int n) {
        return String.format("%-" + n + "s", s);
    }
}
