package com.aero;

import com.aero.console.ConsoleIO;
import com.aero.console.LoginConsole;
import com.aero.service.JobService;
import com.aero.util.Config;
import com.aero.util.DbConnection;

import java.sql.Connection;
import java.time.LocalDate;

public class Main {
    public static void main(String[] args) {
        System.out.println("===============================================================================");
        System.out.println("       AERO SERVICE COST OPTIMIZATION PLATFORM - JDBC CONSOLE APP");
        System.out.println("===============================================================================");
        System.out.println("Database URL : " + Config.getDbUrl());
        System.out.println("Database User: " + Config.getDbUser());
        System.out.println("-------------------------------------------------------------------------------");

        // Verify Database Connection
        try (Connection conn = DbConnection.getConnection()) {
            ConsoleIO.printOk("Database connection established.");

            // Run startup lease status refresh
            try {
                JobService jobService = new JobService();
                JobService.JobResult res = jobService.runDaily(LocalDate.now());
                if (res.statusChanges > 0 || res.notificationsGenerated > 0) {
                    ConsoleIO.printOk(String.format("Startup jobs: %d lease statuses refreshed, %d alerts generated.",
                        res.statusChanges, res.notificationsGenerated));
                }
            } catch (Exception e) {
                ConsoleIO.printWarn("Startup daily jobs notice: " + e.getMessage());
            }

        } catch (Exception e) {
            ConsoleIO.printError("Cannot connect to PostgreSQL database: " + e.getMessage());
            System.out.println("\nTroubleshooting tips:");
            System.out.println(" 1. Ensure PostgreSQL server is running.");
            System.out.println(" 2. Verify settings in config/app.properties or set AERO_DB_PASSWORD env variable.");
            System.out.println(" 3. Ensure schema has been initialized with sql/01_create_schema.sql.");
            System.out.println("-------------------------------------------------------------------------------");
        }

        // Launch Console Interface
        new LoginConsole().start();
    }
}
