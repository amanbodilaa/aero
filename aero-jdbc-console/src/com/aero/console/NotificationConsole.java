package com.aero.console;

import com.aero.exception.AeroException;
import com.aero.pojo.NotificationPOJO;
import com.aero.service.NotificationService;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class NotificationConsole {
    private final NotificationService notificationService = new NotificationService();

    public void display() {
        while (true) {
            int unread = notificationService.countUnread();
            System.out.println("\n--- Notifications (" + unread + " unread) ---");
            System.out.println(" 1. View Unread Alerts");
            System.out.println(" 2. Mark an Alert as Read");
            System.out.println(" 3. Mark All Alerts as Read");
            System.out.println(" 0. Back to Main Menu");
            System.out.println("-------------------------------------------");

            String choice = ConsoleIO.readLine("Enter option", "0");
            if ("0".equals(choice)) break;
            switch (choice) {
                case "1": handleList(); break;
                case "2": handleMarkRead(); break;
                case "3": handleMarkAllRead(); break;
                default: ConsoleIO.printError("Invalid option."); break;
            }
        }
    }

    private void handleList() {
        try {
            List<NotificationPOJO> list = notificationService.listUnread(50, 0);
            List<String> headers = Arrays.asList("ID", "Type", "Lease", "Date", "Message");
            List<List<String>> rows = new ArrayList<>();
            for (NotificationPOJO n : list) {
                rows.add(Arrays.asList(
                    String.valueOf(n.getId()),
                    n.getNotificationType(),
                    n.getLeaseCode(),
                    n.getEventDate() != null ? n.getEventDate().toString() : "",
                    n.getMessage()
                ));
            }
            TablePrinter.printTable(headers, rows);
            ConsoleIO.pressEnterToContinue();
        } catch (AeroException e) {
            ConsoleIO.printError(e.getMessage());
        }
    }

    private void handleMarkRead() {
        try {
            long id = ConsoleIO.readInt("Enter Notification ID to mark as read", null);
            notificationService.markRead(id);
            ConsoleIO.printOk("Notification marked as read.");
        } catch (ConsoleIO.CancelException e) {
            ConsoleIO.printWarn(e.getMessage());
        } catch (AeroException e) {
            ConsoleIO.printError(e.getMessage());
        }
    }

    private void handleMarkAllRead() {
        try {
            if (ConsoleIO.confirm("Are you sure you want to mark all notifications as read?")) {
                notificationService.markAllRead();
                ConsoleIO.printOk("All notifications marked as read.");
            }
        } catch (AeroException e) {
            ConsoleIO.printError(e.getMessage());
        }
    }
}
