package com.aero.console;

import com.aero.bo.LeaseBO;
import com.aero.enums.Permission;
import com.aero.enums.ReturnCondition;
import com.aero.exception.AeroException;
import com.aero.pojo.AssetPOJO;
import com.aero.pojo.CustomerPOJO;
import com.aero.pojo.LeaseOverviewPOJO;
import com.aero.pojo.LeasePOJO;
import com.aero.pojo.LeaseStatusHistoryPOJO;
import com.aero.service.AssetService;
import com.aero.service.CustomerService;
import com.aero.service.LeaseService;
import com.aero.util.Session;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class LeaseConsole {
    private final LeaseService leaseService = new LeaseService();
    private final CustomerService customerService = new CustomerService();
    private final AssetService assetService = new AssetService();

    public void display() {
        while (true) {
            boolean canWrite = Permission.isAllowed(Session.getRole(), Permission.LEASE_CREATE);
            boolean canViewOverdue = Permission.isAllowed(Session.getRole(), Permission.LEASE_OVERDUE_VIEW);

            System.out.println("\n--- Lease Management ---");
            System.out.println(" 1. Search / View Leases (US-12, 16)");
            if (canWrite) {
                System.out.println(" 2. Create Lease (US-11)");
                System.out.println(" 3. Update Lease (US-13)");
                System.out.println(" 4. Close Lease (US-19)");
            }
            if (canViewOverdue) {
                System.out.println(" 5. Overdue Leases Report (US-18)");
            }
            System.out.println(" 0. Back to Main Menu");
            System.out.println("------------------------");

            String choice = ConsoleIO.readLine("Enter option", "0");
            if ("0".equals(choice)) break;
            switch (choice) {
                case "1": handleSearch(); break;
                case "2": if (canWrite) handleCreate(); else ConsoleIO.printError("Permission denied."); break;
                case "3": if (canWrite) handleUpdate(); else ConsoleIO.printError("Permission denied."); break;
                case "4": if (canWrite) handleClose(); else ConsoleIO.printError("Permission denied."); break;
                case "5": if (canViewOverdue) handleOverdue(); else ConsoleIO.printError("Permission denied."); break;
                default: ConsoleIO.printError("Invalid option."); break;
            }
        }
    }

    private void handleSearch() {
        try {
            String code = ConsoleIO.readLine("Filter by Lease Code", "");
            String customer = ConsoleIO.readLine("Filter by Customer Name/Code", "");
            String asset = ConsoleIO.readLine("Filter by Asset Name/Code", "");
            String status = ConsoleIO.readLine("Filter by Status (Draft, Active, Due for Return, Overdue, Closed)", "");
            int pageSize = 10;
            int page = 1;

            while (true) {
                int total = leaseService.countSearch(code, customer, asset, status, null, null);
                int totalPages = (int) Math.ceil((double) total / pageSize);
                int offset = (page - 1) * pageSize;

                List<LeaseOverviewPOJO> list = leaseService.search(code, customer, asset, status, null, null, pageSize, offset);
                List<String> headers = Arrays.asList("Code", "Customer", "Asset", "Status", "Start", "End", "Days", "Overdue");
                List<List<String>> rows = new ArrayList<>();

                for (LeaseOverviewPOJO l : list) {
                    rows.add(Arrays.asList(
                        l.getCode(),
                        l.getCustomerName(),
                        l.getAssetName(),
                        l.getStatus(),
                        l.getStartDate() != null ? l.getStartDate().toString() : "",
                        l.getEndDate() != null ? l.getEndDate().toString() : "",
                        String.valueOf(l.getDurationDays()),
                        l.isOverdue() ? (l.getDaysOverdue() + " days") : "No"
                    ));
                }

                TablePrinter.printTable(headers, rows);
                System.out.println(TablePrinter.renderPagingPrompt(page, totalPages, total));
                System.out.println("Type 'V' to view detailed history of a lease, or N/P/Q.");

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
        String code = ConsoleIO.readMandatoryLine("Enter Lease Code (e.g. LSE-0001)");
        LeasePOJO l = leaseService.findByCode(code);
        if (l == null) {
            ConsoleIO.printError("Lease not found.");
            return;
        }

        LeaseBO bo = LeaseBO.fromPojo(l);
        System.out.println("\n--- Lease Details: " + l.getCode() + " ---");
        System.out.println("Customer: " + l.getCustomerName() + " (ID: " + l.getCustomerId() + ")");
        System.out.println("Asset: " + l.getAssetName() + " (ID: " + l.getAssetId() + ")");
        System.out.println("Start Date: " + l.getStartDate() + " | End Date: " + l.getEndDate());
        System.out.println("Duration: " + bo.durationDays(true) + " days (approx " + bo.durationMonths() + " months)");
        System.out.println("Currency: " + l.getCurrency() + " | Status: " + l.getStatus());
        System.out.println("Owner: " + l.getOwnerName());
        if (l.getActualReturnDate() != null) {
            System.out.println("Returned on: " + l.getActualReturnDate() + " | Condition: " + l.getReturnCondition());
        }

        List<LeaseStatusHistoryPOJO> hist = leaseService.getHistory(l.getId());
        System.out.println("\nStatus History:");
        List<String> headers = Arrays.asList("Changed At", "From", "To", "Changed By", "Note");
        List<List<String>> rows = new ArrayList<>();
        for (LeaseStatusHistoryPOJO h : hist) {
            rows.add(Arrays.asList(
                h.getChangedAt() != null ? h.getChangedAt().toString() : "",
                h.getFromStatus() != null ? h.getFromStatus() : "-",
                h.getToStatus(),
                h.getChangerName() != null ? h.getChangerName() : "System",
                h.getNote() != null ? h.getNote() : ""
            ));
        }
        TablePrinter.printTable(headers, rows);
        ConsoleIO.pressEnterToContinue();
    }

    private void handleCreate() {
        try {
            System.out.println("\n--- Create Lease Agreement ---");

            // Customer selection
            String custCode = ConsoleIO.readMandatoryLine("Customer Code (e.g. CUS-0001)");
            CustomerPOJO customer = customerService.findByCode(custCode);
            if (customer == null) {
                ConsoleIO.printError("Customer not found.");
                return;
            }

            // Asset selection
            System.out.println("Available Assets:");
            List<AssetPOJO> avail = assetService.listAvailable();
            for (AssetPOJO a : avail) {
                System.out.println("  " + a.getCode() + ": " + a.getName() + " (" + a.getAssetType() + ")");
            }
            String assetCode = ConsoleIO.readMandatoryLine("Asset Code (e.g. AST-0001)");
            AssetPOJO asset = assetService.findByCode(assetCode);
            if (asset == null) {
                ConsoleIO.printError("Asset not found.");
                return;
            }

            LocalDate start = ConsoleIO.readDate("Start Date", LocalDate.now());
            LocalDate end = ConsoleIO.readDate("End Date", LocalDate.now().plusMonths(6));

            LeaseBO bo = new LeaseBO();
            bo.setCustomerId(customer.getId());
            bo.setAssetId(asset.getId());
            bo.setStartDate(start);
            bo.setEndDate(end);

            bo.validate();
            String code = leaseService.create(bo.toPojo());
            ConsoleIO.printOk("Lease created successfully with Code: " + code);
        } catch (ConsoleIO.CancelException e) {
            ConsoleIO.printWarn(e.getMessage());
        } catch (AeroException e) {
            ConsoleIO.printError(e.getMessage());
        }
    }

    private void handleUpdate() {
        try {
            System.out.println("\n--- Update Lease Agreement ---");
            String code = ConsoleIO.readMandatoryLine("Enter Lease Code to update (e.g. LSE-0001)");
            LeasePOJO existing = leaseService.findByCode(code);
            if (existing == null) {
                ConsoleIO.printError("Lease not found.");
                return;
            }

            LocalDate newStart = ConsoleIO.readDate("Start Date", existing.getStartDate());
            LocalDate newEnd = ConsoleIO.readDate("End Date", existing.getEndDate());
            String reason = ConsoleIO.readMandatoryLine("Reason for updating terms");

            LeaseBO bo = LeaseBO.fromPojo(existing);
            bo.setStartDate(newStart);
            bo.setEndDate(newEnd);
            bo.validate();

            leaseService.update(bo.toPojo(), reason);
            ConsoleIO.printOk("Lease updated successfully.");
        } catch (ConsoleIO.CancelException e) {
            ConsoleIO.printWarn(e.getMessage());
        } catch (AeroException e) {
            ConsoleIO.printError(e.getMessage());
        }
    }

    private void handleClose() {
        try {
            System.out.println("\n--- Close Lease & Process Return ---");
            String code = ConsoleIO.readMandatoryLine("Enter Lease Code to close");
            LeasePOJO existing = leaseService.findByCode(code);
            if (existing == null) {
                ConsoleIO.printError("Lease not found.");
                return;
            }

            LocalDate returnDate = ConsoleIO.readDate("Actual Return Date", LocalDate.now());
            System.out.println("Return Conditions: 1. Good, 2. Minor Damage, 3. Major Damage");
            int condChoice = ConsoleIO.readInt("Select Condition (1-3)", 1);
            ReturnCondition cond = (condChoice == 3) ? ReturnCondition.MAJOR_DAMAGE :
                                  (condChoice == 2) ? ReturnCondition.MINOR_DAMAGE : ReturnCondition.GOOD;

            LeaseBO bo = LeaseBO.fromPojo(existing);
            bo.setActualReturnDate(returnDate);
            bo.setReturnCondition(cond);
            bo.validateClose();

            if (!ConsoleIO.confirm("Confirm closing lease " + existing.getCode() + " with condition '" + cond.getValue() + "'?")) {
                ConsoleIO.printWarn("Closure cancelled.");
                return;
            }

            String note = ConsoleIO.readLine("Return Inspection Notes", "Returned in " + cond.getValue() + " condition");
            leaseService.close(existing.getId(), returnDate, cond.getValue(), note);
            ConsoleIO.printOk("Lease closed successfully! Asset status updated accordingly.");
        } catch (ConsoleIO.CancelException e) {
            ConsoleIO.printWarn(e.getMessage());
        } catch (AeroException e) {
            ConsoleIO.printError(e.getMessage());
        }
    }

    private void handleOverdue() {
        try {
            int total = leaseService.countOverdue();
            List<LeaseOverviewPOJO> list = leaseService.listOverdue(100, 0);

            System.out.println("\n--- Overdue Leases (" + total + " total) ---");
            List<String> headers = Arrays.asList("Code", "Customer", "Asset", "End Date", "Days Overdue", "Owner");
            List<List<String>> rows = new ArrayList<>();
            for (LeaseOverviewPOJO l : list) {
                rows.add(Arrays.asList(
                    l.getCode(),
                    l.getCustomerName(),
                    l.getAssetName(),
                    l.getEndDate() != null ? l.getEndDate().toString() : "",
                    String.valueOf(l.getDaysOverdue()),
                    l.getOwnerName()
                ));
            }
            TablePrinter.printTable(headers, rows);
            ConsoleIO.pressEnterToContinue();
        } catch (AeroException e) {
            ConsoleIO.printError(e.getMessage());
        }
    }
}
