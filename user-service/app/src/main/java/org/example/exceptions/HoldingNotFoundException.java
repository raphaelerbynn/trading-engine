package org.example.exceptions;

public class HoldingNotFoundException extends Exception {
    public HoldingNotFoundException(String message) {
        super(message);
    }

    public HoldingNotFoundException(String message, Throwable error) {
        super(message, error);
    }
}
