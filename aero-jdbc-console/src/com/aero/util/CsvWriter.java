package com.aero.util;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class CsvWriter {
    private static final DateTimeFormatter FILE_TS = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    public static File writeCsv(String baseName, List<String> headers, List<List<String>> rows) throws IOException {
        File dir = new File(Config.getExportDir());
        if (!dir.exists()) {
            dir.mkdirs();
        }
        String fileName = baseName + "-" + LocalDateTime.now().format(FILE_TS) + ".csv";
        File file = new File(dir, fileName);

        try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            if (headers != null && !headers.isEmpty()) {
                writeRow(writer, headers);
            }
            if (rows != null) {
                for (List<String> row : rows) {
                    writeRow(writer, row);
                }
            }
        }
        return file;
    }

    private static void writeRow(BufferedWriter writer, List<String> cells) throws IOException {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(escapeCell(cells.get(i)));
        }
        sb.append("\r\n");
        writer.write(sb.toString());
    }

    private static String escapeCell(String value) {
        if (value == null) return "";
        String cell = value;

        // Formula injection protection
        if (!cell.isEmpty()) {
            char first = cell.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@') {
                cell = "'" + cell;
            }
        }

        boolean mustQuote = cell.contains(",") || cell.contains("\"") || cell.contains("\n") || cell.contains("\r");
        if (mustQuote) {
            cell = "\"" + cell.replace("\"", "\"\"") + "\"";
        }
        return cell;
    }
}
