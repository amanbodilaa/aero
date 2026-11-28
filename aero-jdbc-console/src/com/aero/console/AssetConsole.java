package com.aero.console;

import com.aero.bo.AssetBO;
import com.aero.enums.AssetStatus;
import com.aero.enums.AssetType;
import com.aero.enums.Permission;
import com.aero.exception.AeroException;
import com.aero.pojo.AssetPOJO;
import com.aero.service.AssetService;
import com.aero.util.Session;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class AssetConsole {
    private final AssetService assetService = new AssetService();

    public void display() {
        while (true) {
            boolean canWrite = Permission.isAllowed(Session.getRole(), Permission.ASSET_CREATE);
            System.out.println("\n--- Asset Management ---");
            System.out.println(" 1. Search / View Assets (US-10)");
            if (canWrite) {
                System.out.println(" 2. Create Asset (US-09)");
                System.out.println(" 3. Update Asset (US-10)");
            }
            System.out.println(" 0. Back to Main Menu");
            System.out.println("------------------------");

            String choice = ConsoleIO.readLine("Enter option", "0");
            if ("0".equals(choice)) break;
            switch (choice) {
                case "1": handleSearch(); break;
                case "2": if (canWrite) handleCreate(); else ConsoleIO.printError("Permission denied."); break;
                case "3": if (canWrite) handleUpdate(); else ConsoleIO.printError("Permission denied."); break;
                default: ConsoleIO.printError("Invalid option."); break;
            }
        }
    }

    private void handleSearch() {
        try {
            String term = ConsoleIO.readLine("Search by name, code or serial (Enter for all)", "");
            String type = ConsoleIO.readLine("Filter by type (Aircraft, Engine, Avionics, Ground Equipment, Other)", "");
            String status = ConsoleIO.readLine("Filter by status (Available, Leased, Under Maintenance, Retired)", "");
            int pageSize = 10;
            int page = 1;

            while (true) {
                int total = assetService.countSearch(term, type, status);
                int totalPages = (int) Math.ceil((double) total / pageSize);
                int offset = (page - 1) * pageSize;

                List<AssetPOJO> list = assetService.search(term, type, status, pageSize, offset);
                List<String> headers = Arrays.asList("Code", "Name", "Type", "Serial Number", "Acquired", "Status");
                List<List<String>> rows = new ArrayList<>();

                for (AssetPOJO a : list) {
                    rows.add(Arrays.asList(
                        a.getCode(),
                        a.getName(),
                        a.getAssetType(),
                        a.getSerialNumber(),
                        a.getAcquisitionDate() != null ? a.getAcquisitionDate().toString() : "",
                        a.getStatus()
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

    private void handleCreate() {
        try {
            System.out.println("\n--- Create Asset ---");
            AssetBO bo = new AssetBO();
            bo.setName(ConsoleIO.readMandatoryLine("Asset Name"));

            System.out.println("Allowed Types: Aircraft, Engine, Avionics, Ground Equipment, Other");
            String tStr = ConsoleIO.readMandatoryLine("Asset Type");
            bo.setAssetType(AssetType.fromString(tStr));

            bo.setSerialNumber(ConsoleIO.readMandatoryLine("Serial Number"));
            bo.setAcquisitionDate(ConsoleIO.readDate("Acquisition Date", LocalDate.now()));
            bo.setStatus(AssetStatus.AVAILABLE);

            bo.validate();
            String code = assetService.create(bo.toPojo());
            ConsoleIO.printOk("Asset created successfully with Code: " + code);
        } catch (ConsoleIO.CancelException e) {
            ConsoleIO.printWarn(e.getMessage());
        } catch (AeroException e) {
            ConsoleIO.printError(e.getMessage());
        }
    }

    private void handleUpdate() {
        try {
            System.out.println("\n--- Update Asset ---");
            String code = ConsoleIO.readMandatoryLine("Enter Asset Code (e.g. AST-0001)");
            AssetPOJO existing = assetService.findByCode(code);
            if (existing == null) {
                ConsoleIO.printError("Asset not found.");
                return;
            }

            AssetBO bo = AssetBO.fromPojo(existing);
            bo.setName(ConsoleIO.readLine("Asset Name", existing.getName()));
            bo.setSerialNumber(ConsoleIO.readLine("Serial Number", existing.getSerialNumber()));
            System.out.println("Allowed Statuses: Available, Under Maintenance, Retired (Note: Leased is managed automatically)");
            String sStr = ConsoleIO.readLine("Status", existing.getStatus());
            bo.setStatus(AssetStatus.fromString(sStr));

            bo.validate();
            assetService.update(bo.toPojo());
            ConsoleIO.printOk("Asset updated successfully.");
        } catch (ConsoleIO.CancelException e) {
            ConsoleIO.printWarn(e.getMessage());
        } catch (AeroException e) {
            ConsoleIO.printError(e.getMessage());
        }
    }
}
