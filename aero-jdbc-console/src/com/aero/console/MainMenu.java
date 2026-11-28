package com.aero.console;

import com.aero.enums.Role;
import com.aero.service.AuthService;
import com.aero.service.JobService;
import com.aero.service.NotificationService;
import com.aero.util.Session;

import java.time.LocalDate;

public class MainMenu {
    private final AuthService authService = new AuthService();
    private final NotificationService notificationService = new NotificationService();
    private final JobService jobService = new JobService();

    public void display() {
        while (Session.isLoggedIn()) {
            Role role = Session.getRole();
            System.out.println("\n========================================================");
            System.out.println(" User: " + Session.getUserName() + " (" + role.getDisplayName() + ")");
            System.out.println(" Email: " + Session.getUserEmail());

            // Notification header for Operations and Business Manager
            if (role == Role.OPERATIONS || role == Role.BUSINESS_MANAGER) {
                int unread = notificationService.countUnread();
                System.out.println(" Alerts: " + unread + " unread notification(s)");
            }
            System.out.println("========================================================");

            switch (role) {
                case ADMIN:
                    displayAdminMenu();
                    break;
                case OPERATIONS:
                    displayOperationsMenu();
                    break;
                case FINANCE:
                    displayFinanceMenu();
                    break;
                case BUSINESS_MANAGER:
                    displayBusinessManagerMenu();
                    break;
            }
        }
    }

    private void displayAdminMenu() {
        System.out.println(" 1. User Management (US-02, US-03)");
        System.out.println(" 2. Audit History & Export (US-31)");
        System.out.println(" 3. Run Daily Jobs (Status Refresh & Alerts) (US-17, US-20)");
        System.out.println(" 0. Logout");
        System.out.println("--------------------------------------------------------");

        String choice = ConsoleIO.readLine("Enter option", "0");
        switch (choice) {
            case "1": new UserConsole().display(); break;
            case "2": new AuditConsole().display(); break;
            case "3": runDailyJobs(); break;
            case "0": logout(); break;
            default: ConsoleIO.printError("Invalid option."); break;
        }
    }

    private void displayOperationsMenu() {
        System.out.println(" 1. Customer Management (US-06, 07, 08)");
        System.out.println(" 2. Asset Management (US-09, 10)");
        System.out.println(" 3. Lease Management (US-11, 12, 13, 18, 19)");
        System.out.println(" 4. Lease Documents (US-14, 15)");
        System.out.println(" 5. Notifications (US-20)");
        System.out.println(" 6. Run Daily Jobs (US-17, US-20)");
        System.out.println(" 0. Logout");
        System.out.println("--------------------------------------------------------");

        String choice = ConsoleIO.readLine("Enter option", "0");
        switch (choice) {
            case "1": new CustomerConsole().display(); break;
            case "2": new AssetConsole().display(); break;
            case "3": new LeaseConsole().display(); break;
            case "4": new DocumentConsole().display(); break;
            case "5": new NotificationConsole().display(); break;
            case "6": runDailyJobs(); break;
            case "0": logout(); break;
            default: ConsoleIO.printError("Invalid option."); break;
        }
    }

    private void displayFinanceMenu() {
        System.out.println(" 1. Customers (View Only) (US-07)");
        System.out.println(" 2. Assets (View Only) (US-10)");
        System.out.println(" 3. Leases (View Only) (US-12)");
        System.out.println(" 4. Lease Documents (View/Download) (US-15)");
        System.out.println(" 5. Lease Charges & Pricing (US-22, 23)");
        System.out.println(" 6. Billing Management (US-24, 25, 26, 27)");
        System.out.println(" 0. Logout");
        System.out.println("--------------------------------------------------------");

        String choice = ConsoleIO.readLine("Enter option", "0");
        switch (choice) {
            case "1": new CustomerConsole().display(); break;
            case "2": new AssetConsole().display(); break;
            case "3": new LeaseConsole().display(); break;
            case "4": new DocumentConsole().display(); break;
            case "5": new ChargeConsole().display(); break;
            case "6": new BillingConsole().display(); break;
            case "0": logout(); break;
            default: ConsoleIO.printError("Invalid option."); break;
        }
    }

    private void displayBusinessManagerMenu() {
        System.out.println(" 1. Customers (View Only) (US-07)");
        System.out.println(" 2. Assets (View Only) (US-10)");
        System.out.println(" 3. Leases & Overdue Returns (US-12, 18)");
        System.out.println(" 4. Lease Documents (View/Download) (US-15)");
        System.out.println(" 5. Lease Charges (View Only) (US-22)");
        System.out.println(" 6. Billing & Pending Reports (US-24, 27)");
        System.out.println(" 7. Notifications (US-20)");
        System.out.println(" 0. Logout");
        System.out.println("--------------------------------------------------------");

        String choice = ConsoleIO.readLine("Enter option", "0");
        switch (choice) {
            case "1": new CustomerConsole().display(); break;
            case "2": new AssetConsole().display(); break;
            case "3": new LeaseConsole().display(); break;
            case "4": new DocumentConsole().display(); break;
            case "5": new ChargeConsole().display(); break;
            case "6": new BillingConsole().display(); break;
            case "7": new NotificationConsole().display(); break;
            case "0": logout(); break;
            default: ConsoleIO.printError("Invalid option."); break;
        }
    }

    private void runDailyJobs() {
        try {
            LocalDate date = ConsoleIO.readDate("Enter execution date", LocalDate.now());
            JobService.JobResult res = jobService.runDaily(date);
            ConsoleIO.printOk(String.format("Daily jobs executed successfully: %d lease status(es) updated, %d notification(s) generated.",
                res.statusChanges, res.notificationsGenerated));
        } catch (ConsoleIO.CancelException e) {
            ConsoleIO.printWarn(e.getMessage());
        } catch (Exception e) {
            ConsoleIO.printError("Job execution failed: " + e.getMessage());
        }
    }

    private void logout() {
        authService.logout();
        ConsoleIO.printOk("You have been logged out.");
    }
}
