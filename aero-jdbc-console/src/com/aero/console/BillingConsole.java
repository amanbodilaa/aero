package com.aero.console;

import com.aero.bo.BillingRecordBO;
import com.aero.enums.BillingStatus;
import com.aero.enums.Permission;
import com.aero.exception.AeroException;
import com.aero.pojo.BillingCorrectionPOJO;
import com.aero.pojo.BillingPOJO;
import com.aero.pojo.BillingStatusHistoryPOJO;
import com.aero.pojo.LeasePOJO;
import com.aero.pojo.PendingBillingPOJO;
import com.aero.service.BillingService;
import com.aero.service.LeaseService;
import com.aero.util.Session;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class BillingConsole {
    private final BillingService billingService = new BillingService();
    private final LeaseService leaseService = new LeaseService();

    public void display() {
        while (true) {
            boolean canWrite = Permission.isAllowed(Session.getRole(), Permission.BILLING_CREATE);
            System.out.println("\n--- Billing Management ---");
            System.out.println(" 1. Search / View Billing Records (US-24, 25)");
            System.out.println(" 2. Pending & Incomplete Billing List (US-27)");
            if (canWrite) {
                System.out.println(" 3. Create Billing Record (US-24)");
                System.out.println(" 4. Update Billing Status / Cancel (US-25)");
                System.out.println(" 5. Correct Billing Record (US-26)");
            }
            System.out.println(" 0. Back to Main Menu");
            System.out.println("--------------------------");

            String choice = ConsoleIO.readLine("Enter option", "0");
            if ("0".equals(choice)) break;
            switch (choice) {
                case "1": handleSearch(); break;
                case "2": handlePending(); break;
                case "3": if (canWrite) handleCreate(); else ConsoleIO.printError("Permission denied."); break;
                case "4": if (canWrite) handleUpdateStatus(); else ConsoleIO.printError("Permission denied."); break;
                case "5": if (canWrite) handleCorrect(); else ConsoleIO.printError("Permission denied."); break;
                default: ConsoleIO.printError("Invalid option."); break;
            }
        }
    }

    private void handleSearch() {
        try {
            String leaseCode = ConsoleIO.readLine("Filter by Lease Code", "");
            String status = ConsoleIO.readLine("Filter by Status (Draft, Pending, Invoiced, Closed, Cancelled)", "");
            int pageSize = 10;
            int page = 1;

            while (true) {
                int total = billingService.countSearch(leaseCode, status);
                int totalPages = (int) Math.ceil((double) total / pageSize);
                int offset = (page - 1) * pageSize;

                List<BillingPOJO> list = billingService.search(leaseCode, status, pageSize, offset);
                List<String> headers = Arrays.asList("Code", "Lease", "Customer", "Period", "Amount", "Expected", "Variance", "Status");
                List<List<String>> rows = new ArrayList<>();

                for (BillingPOJO b : list) {
                    rows.add(Arrays.asList(
                        b.getCode(),
                        b.getLeaseCode(),
                        b.getCustomerName(),
                        (b.getPeriodStart() + " to " + b.getPeriodEnd()),
                        b.getAmount() != null ? b.getAmount().toPlainString() : "(Draft)",
                        b.getExpectedAmount() != null ? b.getExpectedAmount().toPlainString() : "-",
                        b.getVariance() != null ? b.getVariance().toPlainString() : "-",
                        b.getStatus()
                    ));
                }

                TablePrinter.printTable(headers, rows);
                System.out.println(TablePrinter.renderPagingPrompt(page, totalPages, total));
                System.out.println("Type 'V' to view record details, or N/P/Q.");

                String nav = ConsoleIO.readLine("Action", "Q").toUpperCase();
                if ("N".equals(nav) && page < totalPages) {
                    page++;
                } else if ("P".equals(nav) && page > 1) {
                    page--;
                } else if ("V".equals(nav)) {
                    handleViewDetail();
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

    private void handleViewDetail() {
        String code = ConsoleIO.readMandatoryLine("Enter Billing Code (e.g. BIL-0001)");
        BillingPOJO b = billingService.findByCode(code);
        if (b == null) {
            ConsoleIO.printError("Billing record not found.");
            return;
        }

        System.out.println("\n--- Billing Record Details: " + b.getCode() + " ---");
        System.out.println("Lease: " + b.getLeaseCode() + " | Customer: " + b.getCustomerName());
        System.out.println("Period: " + b.getPeriodStart() + " to " + b.getPeriodEnd());
        System.out.println("Status: " + b.getStatus());
        System.out.println("Billed Amount: " + (b.getAmount() != null ? b.getAmount().toPlainString() : "None"));
        System.out.println("Expected Amount: " + (b.getExpectedAmount() != null ? b.getExpectedAmount().toPlainString() : "None"));
        System.out.println("Billing Date: " + (b.getBillingDate() != null ? b.getBillingDate().toString() : "None"));
        System.out.println("Variance: " + (b.getVariance() != null ? b.getVariance().toPlainString() : "0.00"));
        if (b.getCancellationReason() != null) {
            System.out.println("Cancellation Reason: " + b.getCancellationReason());
        }

        List<BillingStatusHistoryPOJO> hist = billingService.getHistory(b.getId());
        System.out.println("\nStatus History:");
        List<String> headers = Arrays.asList("Changed At", "From", "To", "Changed By", "Reason");
        List<List<String>> rows = new ArrayList<>();
        for (BillingStatusHistoryPOJO h : hist) {
            rows.add(Arrays.asList(
                h.getChangedAt() != null ? h.getChangedAt().toString() : "",
                h.getFromStatus() != null ? h.getFromStatus() : "-",
                h.getToStatus(),
                h.getChangerName() != null ? h.getChangerName() : "System",
                h.getReason() != null ? h.getReason() : ""
            ));
        }
        TablePrinter.printTable(headers, rows);

        List<BillingCorrectionPOJO> corr = billingService.getCorrections(b.getId());
        if (!corr.isEmpty()) {
            System.out.println("\nCorrections Audit:");
            List<String> cHeaders = Arrays.asList("Corrected At", "By", "Reason", "Old Values", "New Values");
            List<List<String>> cRows = new ArrayList<>();
            for (BillingCorrectionPOJO c : corr) {
                cRows.add(Arrays.asList(
                    c.getCorrectedAt() != null ? c.getCorrectedAt().toString() : "",
                    c.getCorrectorName(),
                    c.getReason(),
                    c.getOldValues(),
                    c.getNewValues()
                ));
            }
            TablePrinter.printTable(cHeaders, cRows);
        }

        ConsoleIO.pressEnterToContinue();
    }

    private void handlePending() {
        try {
            int total = billingService.countPending();
            List<PendingBillingPOJO> list = billingService.listPending(100, 0);

            System.out.println("\n--- Pending & Incomplete Billing (" + total + " total) ---");
            List<String> headers = Arrays.asList("Code", "Lease", "Customer", "Period", "Amount", "Status", "Days Pending", "Incomplete");
            List<List<String>> rows = new ArrayList<>();
            for (PendingBillingPOJO p : list) {
                rows.add(Arrays.asList(
                    p.getCode(),
                    p.getLeaseCode(),
                    p.getCustomerName(),
                    p.getPeriodStart() + " to " + p.getPeriodEnd(),
                    p.getAmount() != null ? p.getAmount().toPlainString() : "(Draft)",
                    p.getStatus(),
                    String.valueOf(p.getDaysPending()),
                    p.isIncomplete() ? "YES" : "No"
                ));
            }
            TablePrinter.printTable(headers, rows);

            if (Permission.isAllowed(Session.getRole(), Permission.BILLING_EXPORT)) {
                if (ConsoleIO.confirm("Export pending records to CSV?")) {
                    File f = billingService.exportPendingCsv();
                    ConsoleIO.printOk("Exported CSV file: " + f.getAbsolutePath());
                }
            } else {
                ConsoleIO.pressEnterToContinue();
            }
        } catch (AeroException e) {
            ConsoleIO.printError(e.getMessage());
        } catch (Exception e) {
            ConsoleIO.printError("Error: " + e.getMessage());
        }
    }

    private void handleCreate() {
        try {
            System.out.println("\n--- Create Billing Record ---");
            String code = ConsoleIO.readMandatoryLine("Lease Code (e.g. LSE-0001)");
            LeasePOJO lease = leaseService.findByCode(code);
            if (lease == null) {
                ConsoleIO.printError("Lease not found.");
                return;
            }

            LocalDate pStart = ConsoleIO.readDate("Period Start Date", lease.getStartDate());
            LocalDate pEnd = ConsoleIO.readDate("Period End Date", pStart.plusMonths(1).minusDays(1));

            String amtStr = ConsoleIO.readLine("Billing Amount (leave empty if Draft)", "");
            BigDecimal amount = !amtStr.isEmpty() ? new BigDecimal(amtStr) : null;

            LocalDate billDate = null;
            if (amount != null) {
                billDate = ConsoleIO.readDate("Billing Date", LocalDate.now());
            }

            BillingRecordBO bo = new BillingRecordBO();
            bo.setLeaseId(lease.getId());
            bo.setPeriodStart(pStart);
            bo.setPeriodEnd(pEnd);
            bo.setAmount(amount);
            bo.setBillingDate(billDate);
            bo.setStatus(BillingStatus.DRAFT);

            bo.validate();
            String bilCode = billingService.create(bo.toPojo());
            ConsoleIO.printOk("Billing record created successfully with Code: " + bilCode);
        } catch (ConsoleIO.CancelException e) {
            ConsoleIO.printWarn(e.getMessage());
        } catch (AeroException e) {
            ConsoleIO.printError(e.getMessage());
        }
    }

    private void handleUpdateStatus() {
        try {
            System.out.println("\n--- Advance Status / Cancel Billing ---");
            String code = ConsoleIO.readMandatoryLine("Enter Billing Code (e.g. BIL-0001)");
            BillingPOJO b = billingService.findByCode(code);
            if (b == null) {
                ConsoleIO.printError("Billing record not found.");
                return;
            }

            BillingRecordBO bo = BillingRecordBO.fromPojo(b);
            System.out.println("Current Status: " + b.getStatus());
            System.out.println("Target Status Options: Pending, Invoiced, Closed, Cancelled");
            String targetStr = ConsoleIO.readMandatoryLine("Target Status");
            BillingStatus target = BillingStatus.fromString(targetStr);

            if (!bo.canMoveTo(target)) {
                ConsoleIO.printError("Invalid status transition from " + b.getStatus() + " to " + targetStr);
                return;
            }

            String reason = null;
            if (target == BillingStatus.CANCELLED) {
                reason = ConsoleIO.readMandatoryLine("Cancellation Reason (mandatory)");
            } else {
                reason = ConsoleIO.readLine("Status change note", "Status updated to " + targetStr);
            }

            if (!ConsoleIO.confirm("Confirm advancing status of " + b.getCode() + " to '" + targetStr + "'?")) {
                ConsoleIO.printWarn("Status update cancelled.");
                return;
            }

            billingService.updateStatus(b.getId(), target.getValue(), reason);
            ConsoleIO.printOk("Billing status updated to " + target.getValue());
        } catch (ConsoleIO.CancelException e) {
            ConsoleIO.printWarn(e.getMessage());
        } catch (AeroException e) {
            ConsoleIO.printError(e.getMessage());
        }
    }

    private void handleCorrect() {
        try {
            System.out.println("\n--- Correct Billing Record ---");
            String code = ConsoleIO.readMandatoryLine("Enter Billing Code to correct");
            BillingPOJO b = billingService.findByCode(code);
            if (b == null) {
                ConsoleIO.printError("Billing record not found.");
                return;
            }

            System.out.println("Current Amount: " + (b.getAmount() != null ? b.getAmount().toPlainString() : "None"));
            System.out.println("Current Billing Date: " + b.getBillingDate());
            String newAmtStr = ConsoleIO.readLine("New Amount", b.getAmount() != null ? b.getAmount().toPlainString() : "");
            BigDecimal newAmount = !newAmtStr.isEmpty() ? new BigDecimal(newAmtStr) : null;
            LocalDate newDate = ConsoleIO.readDate("New Billing Date", b.getBillingDate() != null ? b.getBillingDate() : LocalDate.now());
            String reason = ConsoleIO.readMandatoryLine("Reason for correction (mandatory)");

            if (!ConsoleIO.confirm("Confirm correction for " + b.getCode() + "?")) {
                ConsoleIO.printWarn("Correction cancelled.");
                return;
            }

            billingService.correct(b.getId(), newAmount, newDate, reason);
            ConsoleIO.printOk("Billing record corrected successfully. Expected amount & variance recalculated.");
        } catch (ConsoleIO.CancelException e) {
            ConsoleIO.printWarn(e.getMessage());
        } catch (AeroException e) {
            ConsoleIO.printError(e.getMessage());
        }
    }
}
