package com.aero.util;

import com.aero.exception.DataAccessException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DbConnection {
    static {
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("CRITICAL: PostgreSQL JDBC Driver not found in classpath!");
        }
    }

    public static Connection getConnection() {
        try {
            return DriverManager.getConnection(
                Config.getDbUrl(),
                Config.getDbUser(),
                Config.getDbPassword()
            );
        } catch (SQLException e) {
            throw new DataAccessException("Failed to connect to database: " + e.getMessage(), e.getSQLState(), e);
        }
    }
}
