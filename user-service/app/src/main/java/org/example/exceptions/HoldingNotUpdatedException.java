package org.example.exceptions;

public class HoldingNotUpdatedException extends Exception {
    public HoldingNotUpdatedException(String message) {
        super(message);
    }

    public HoldingNotUpdatedException(String message, Throwable error) {
        super(message, error);
    }
}
