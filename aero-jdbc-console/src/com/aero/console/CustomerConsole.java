package com.aero.console;

import com.aero.bo.CustomerBO;
import com.aero.enums.Permission;
import com.aero.exception.AeroException;
import com.aero.pojo.CustomerPOJO;
import com.aero.service.CustomerService;
import com.aero.util.Session;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class CustomerConsole {
    private final CustomerService customerService = new CustomerService();

    public void display() {
        while (true) {
            boolean canWrite = Permission.isAllowed(Session.getRole(), Permission.CUSTOMER_CREATE);
            System.out.println("\n--- Customer Management ---");
            System.out.println(" 1. Search Customers (US-07)");
            if (canWrite) {
                System.out.println(" 2. Create Customer (US-06)");
                System.out.println(" 3. Update Customer (US-08)");
                System.out.println(" 4. Deactivate Customer (US-08)");
            }
            System.out.println(" 0. Back to Main Menu");
            System.out.println("---------------------------");

            String choice = ConsoleIO.readLine("Enter option", "0");
            if ("0".equals(choice)) break;
            switch (choice) {
                case "1": handleSearch(); break;
                case "2": if (canWrite) handleCreate(); else ConsoleIO.printError("Permission denied."); break;
                case "3": if (canWrite) handleUpdate(); else ConsoleIO.printError("Permission denied."); break;
                case "4": if (canWrite) handleDeactivate(); else ConsoleIO.printError("Permission denied."); break;
                default: ConsoleIO.printError("Invalid option."); break;
            }
        }
    }

    private void handleSearch() {
        try {
            String term = ConsoleIO.readLine("Search by name, code, email, or phone (Enter for all)", "");
            int pageSize = 10;
            int page = 1;

            while (true) {
                int total = customerService.countSearch(term);
                int totalPages = (int) Math.ceil((double) total / pageSize);
                int offset = (page - 1) * pageSize;

                List<CustomerPOJO> list = customerService.search(term, pageSize, offset);
                List<String> headers = Arrays.asList("Code", "Name", "Contact Person", "Email", "Phone", "Status");
                List<List<String>> rows = new ArrayList<>();

                for (CustomerPOJO c : list) {
                    rows.add(Arrays.asList(
                        c.getCode(),
                        c.getName(),
                        c.getContactPerson(),
                        c.getEmail(),
                        c.getPhone(),
                        c.getStatus()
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
            System.out.println("\n--- Create Customer ---");
            CustomerBO bo = new CustomerBO();
            bo.setName(ConsoleIO.readMandatoryLine("Company / Customer Name"));
            bo.setContactPerson(ConsoleIO.readMandatoryLine("Contact Person"));
            bo.setEmail(ConsoleIO.readMandatoryLine("Email"));
            bo.setPhone(ConsoleIO.readMandatoryLine("Phone (10 digits or +7..15 digits)"));
            bo.setAddress(ConsoleIO.readMandatoryLine("Address"));

            bo.validate();
            String code = customerService.create(bo.toPojo());
            ConsoleIO.printOk("Customer created successfully with Code: " + code);
        } catch (ConsoleIO.CancelException e) {
            ConsoleIO.printWarn(e.getMessage());
        } catch (AeroException e) {
            ConsoleIO.printError(e.getMessage());
        }
    }

    private void handleUpdate() {
        try {
            System.out.println("\n--- Update Customer ---");
            String codeOrId = ConsoleIO.readMandatoryLine("Enter Customer Code (e.g. CUS-0001)");
            CustomerPOJO existing = customerService.findByCode(codeOrId);
            if (existing == null) {
                ConsoleIO.printError("Customer not found.");
                return;
            }

            CustomerBO bo = CustomerBO.fromPojo(existing);
            bo.setName(ConsoleIO.readLine("Name", existing.getName()));
            bo.setContactPerson(ConsoleIO.readLine("Contact Person", existing.getContactPerson()));
            bo.setEmail(ConsoleIO.readLine("Email", existing.getEmail()));
            bo.setPhone(ConsoleIO.readLine("Phone", existing.getPhone()));
            bo.setAddress(ConsoleIO.readLine("Address", existing.getAddress()));

            bo.validate();
            customerService.update(bo.toPojo());
            ConsoleIO.printOk("Customer updated successfully.");
        } catch (ConsoleIO.CancelException e) {
            ConsoleIO.printWarn(e.getMessage());
        } catch (AeroException e) {
            ConsoleIO.printError(e.getMessage());
        }
    }

    private void handleDeactivate() {
        try {
            System.out.println("\n--- Deactivate Customer ---");
            String code = ConsoleIO.readMandatoryLine("Enter Customer Code to deactivate");
            CustomerPOJO existing = customerService.findByCode(code);
            if (existing == null) {
                ConsoleIO.printError("Customer not found.");
                return;
            }

            if (!ConsoleIO.confirm("Are you sure you want to deactivate customer '" + existing.getName() + "'?")) {
                ConsoleIO.printWarn("Deactivation cancelled.");
                return;
            }

            String reason = ConsoleIO.readLine("Reason", "No active contracts");
            customerService.deactivate(existing.getId(), reason);
            ConsoleIO.printOk("Customer deactivated successfully.");
        } catch (ConsoleIO.CancelException e) {
            ConsoleIO.printWarn(e.getMessage());
        } catch (AeroException e) {
            ConsoleIO.printError(e.getMessage());
        }
    }
}
