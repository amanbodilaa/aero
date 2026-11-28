package com.aero.exception;

public class DataAccessException extends AeroException {
    private final String sqlState;

    public DataAccessException(String message) {
        super(message);
        this.sqlState = null;
    }

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
        this.sqlState = null;
    }

    public DataAccessException(String message, String sqlState, Throwable cause) {
        super(message, cause);
        this.sqlState = sqlState;
    }

    public String getSqlState() {
        return sqlState;
    }
}
