package com.aero.util;

import com.aero.exception.AeroException;
import com.aero.exception.DataAccessException;
import java.sql.Connection;
import java.sql.SQLException;

public class TransactionManager {

    @FunctionalInterface
    public interface ConnectionFunction<T> {
        T execute(Connection conn) throws Exception;
    }

    @FunctionalInterface
    public interface ConnectionConsumer {
        void execute(Connection conn) throws Exception;
    }

    public static <T> T run(ConnectionFunction<T> function) {
        try (Connection conn = DbConnection.getConnection()) {
            boolean originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                T result = function.execute(conn);
                conn.commit();
                return result;
            } catch (Exception e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackEx) {
                    System.err.println("Rollback failed: " + rollbackEx.getMessage());
                }
                if (e instanceof AeroException) {
                    throw (AeroException) e;
                } else if (e instanceof SQLException) {
                    SQLException sqlEx = (SQLException) e;
                    throw new DataAccessException("Database operation failed: " + sqlEx.getMessage(), sqlEx.getSQLState(), sqlEx);
                } else {
                    throw new AeroException("Operation failed: " + e.getMessage(), e);
                }
            } finally {
                try {
                    conn.setAutoCommit(originalAutoCommit);
                } catch (SQLException ignored) {}
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database connection error: " + e.getMessage(), e.getSQLState(), e);
        }
    }

    public static void runVoid(ConnectionConsumer consumer) {
        run(conn -> {
            consumer.execute(conn);
            return null;
        });
    }
}
