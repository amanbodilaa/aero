package com.aero.console;

import com.aero.bo.UserBO;
import com.aero.exception.AeroException;
import com.aero.pojo.RolePOJO;
import com.aero.pojo.UserPOJO;
import com.aero.service.UserService;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class UserConsole {
    private final UserService userService = new UserService();

    public void display() {
        while (true) {
            System.out.println("\n--- User Management ---");
            System.out.println(" 1. List / Search Users");
            System.out.println(" 2. Create User (US-02)");
            System.out.println(" 3. Update User (US-03)");
            System.out.println(" 4. Deactivate User (US-03)");
            System.out.println(" 0. Back to Main Menu");
            System.out.println("-----------------------");

            String choice = ConsoleIO.readLine("Enter option", "0");
            if ("0".equals(choice)) break;
            switch (choice) {
                case "1": handleSearch(); break;
                case "2": handleCreate(); break;
                case "3": handleUpdate(); break;
                case "4": handleDeactivate(); break;
                default: ConsoleIO.printError("Invalid option."); break;
            }
        }
    }

    private void handleSearch() {
        try {
            String term = ConsoleIO.readLine("Search by name, email or role (Enter for all)", "");
            int pageSize = 10;
            int page = 1;

            while (true) {
                int total = userService.countSearch(term);
                int totalPages = (int) Math.ceil((double) total / pageSize);
                int offset = (page - 1) * pageSize;

                List<UserPOJO> list = userService.search(term, pageSize, offset);
                List<String> headers = Arrays.asList("ID", "Name", "Email", "Role", "Status", "Last Login");
                List<List<String>> rows = new ArrayList<>();

                for (UserPOJO u : list) {
                    rows.add(Arrays.asList(
                        String.valueOf(u.getId()),
                        u.getName(),
                        u.getEmail(),
                        u.getRoleName(),
                        u.getStatus(),
                        u.getLastLoginAt() != null ? u.getLastLoginAt().toString() : "Never"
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
            System.out.println("\n--- Create New User ---");
            UserBO bo = new UserBO();
            bo.setName(ConsoleIO.readMandatoryLine("Name"));
            bo.setEmail(ConsoleIO.readMandatoryLine("Email"));

            List<RolePOJO> roles = userService.getRoles();
            System.out.println("Available Roles:");
            for (RolePOJO r : roles) {
                System.out.println("  " + r.getId() + ". " + r.getName());
            }
            int roleChoice = ConsoleIO.readInt("Select Role ID", 2);
            bo.setRoleId((short) roleChoice);

            int minLen = userService.getMinPasswordLength();
            bo.setPlainPassword(ConsoleIO.readPassword("Password (min " + minLen + " chars, upper, lower, digit, special)"));

            bo.validateForCreate(minLen);
            Long id = userService.create(bo.toPojo(), bo.getPlainPassword());
            ConsoleIO.printOk("User created successfully with ID: " + id);
        } catch (ConsoleIO.CancelException e) {
            ConsoleIO.printWarn(e.getMessage());
        } catch (AeroException e) {
            ConsoleIO.printError(e.getMessage());
        }
    }

    private void handleUpdate() {
        try {
            System.out.println("\n--- Update User ---");
            long id = ConsoleIO.readInt("Enter User ID to update", null);
            UserPOJO existing = userService.findById(id);
            if (existing == null) {
                ConsoleIO.printError("User not found.");
                return;
            }

            UserBO bo = UserBO.fromPojo(existing);
            bo.setName(ConsoleIO.readLine("Name", existing.getName()));

            List<RolePOJO> roles = userService.getRoles();
            System.out.println("Available Roles:");
            for (RolePOJO r : roles) {
                System.out.println("  " + r.getId() + ". " + r.getName());
            }
            int rChoice = ConsoleIO.readInt("Role ID", (int) existing.getRoleId());
            bo.setRoleId((short) rChoice);

            bo.validateForUpdate();
            userService.update(bo.toPojo());
            ConsoleIO.printOk("User updated successfully.");
        } catch (ConsoleIO.CancelException e) {
            ConsoleIO.printWarn(e.getMessage());
        } catch (AeroException e) {
            ConsoleIO.printError(e.getMessage());
        }
    }

    private void handleDeactivate() {
        try {
            System.out.println("\n--- Deactivate User ---");
            long id = ConsoleIO.readInt("Enter User ID to deactivate", null);
            UserPOJO existing = userService.findById(id);
            if (existing == null) {
                ConsoleIO.printError("User not found.");
                return;
            }

            if (!ConsoleIO.confirm("Are you sure you want to deactivate user '" + existing.getName() + "'?")) {
                ConsoleIO.printWarn("Deactivation cancelled.");
                return;
            }

            String reason = ConsoleIO.readLine("Enter reason for deactivation", "Administrative action");
            userService.deactivate(id, reason);
            ConsoleIO.printOk("User deactivated successfully.");
        } catch (ConsoleIO.CancelException e) {
            ConsoleIO.printWarn(e.getMessage());
        } catch (AeroException e) {
            ConsoleIO.printError(e.getMessage());
        }
    }
}
