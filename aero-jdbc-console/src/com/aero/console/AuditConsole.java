package com.aero.console;

import com.aero.exception.AeroException;
import com.aero.pojo.AuditPOJO;
import com.aero.service.AuditService;

import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class AuditConsole {
    private final AuditService auditService = new AuditService();

    public void display() {
        while (true) {
            System.out.println("\n--- System Audit Trail (US-31) ---");
            System.out.println(" 1. View / Search Audit Logs");
            System.out.println(" 2. Export Audit Log to CSV");
            System.out.println(" 0. Back to Main Menu");
            System.out.println("----------------------------------");

            String choice = ConsoleIO.readLine("Enter option", "0");
            if ("0".equals(choice)) break;
            switch (choice) {
                case "1": handleSearch(); break;
                case "2": handleExport(); break;
                default: ConsoleIO.printError("Invalid option."); break;
            }
        }
    }

    private void handleSearch() {
        try {
            String entityType = ConsoleIO.readLine("Filter by Entity Type (User, Customer, Asset, Lease, Document, Billing, Session)", "");
            String action = ConsoleIO.readLine("Filter by Action (Create, Update, Deactivate, Status Change, Upload, Download, Correction, Login, Access Denied)", "");
            LocalDate fromDate = ConsoleIO.readDate("From Date (or empty)", null);
            LocalDate toDate = ConsoleIO.readDate("To Date (or empty)", null);

            int pageSize = 10;
            int page = 1;

            while (true) {
                int total = auditService.countSearch(null, entityType, action, fromDate, toDate);
                int totalPages = (int) Math.ceil((double) total / pageSize);
                int offset = (page - 1) * pageSize;

                List<AuditPOJO> list = auditService.search(null, entityType, action, fromDate, toDate, pageSize, offset);
                List<String> headers = Arrays.asList("ID", "Timestamp", "User", "Role", "Action", "Entity", "Code", "Reason");
                List<List<String>> rows = new ArrayList<>();
                DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

                for (AuditPOJO a : list) {
                    rows.add(Arrays.asList(
                        String.valueOf(a.getId()),
                        a.getOccurredAt() != null ? a.getOccurredAt().format(fmt) : "",
                        a.getUserName(),
                        a.getRoleName(),
                        a.getAction(),
                        a.getEntityType(),
                        a.getEntityCode() != null ? a.getEntityCode() : "",
                        a.getReason() != null ? a.getReason() : ""
                    ));
                }

                TablePrinter.printTable(headers, rows);
                System.out.println(TablePrinter.renderPagingPrompt(page, totalPages, total));

                String nav = ConsoleIO.readLine("Navigation", "Q").toUpperCase();
                if ("N".equals(nav) && page < totalPages) {
                    page++;
                } else if ("P".equals(nav) && page > 1) {
                    page--;
                } else {
                    break;
                }
            }
        } catch (ConsoleIO.CancelException e) {
            ConsoleIO.printWarn(e.getMessage());
        } catch (AeroException e) {
            ConsoleIO.printError(e.getMessage());
        }
    }

    private void handleExport() {
        try {
            String entityType = ConsoleIO.readLine("Filter by Entity Type (empty for all)", "");
            String action = ConsoleIO.readLine("Filter by Action (empty for all)", "");
            LocalDate fromDate = ConsoleIO.readDate("From Date (empty for all)", null);
            LocalDate toDate = ConsoleIO.readDate("To Date (empty for all)", null);

            File f = auditService.exportCsv(null, entityType, action, fromDate, toDate);
            ConsoleIO.printOk("Audit trail exported successfully to: " + f.getAbsolutePath());
        } catch (ConsoleIO.CancelException e) {
            ConsoleIO.printWarn(e.getMessage());
        } catch (Exception e) {
            ConsoleIO.printError("Export failed: " + e.getMessage());
        }
    }
}
