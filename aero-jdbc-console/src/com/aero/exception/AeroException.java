package com.aero.exception;

public class AeroException extends RuntimeException {
    public AeroException(String message) {
        super(message);
    }

    public AeroException(String message, Throwable cause) {
        super(message, cause);
    }
}
