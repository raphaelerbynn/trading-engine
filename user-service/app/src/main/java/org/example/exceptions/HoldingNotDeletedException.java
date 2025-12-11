package org.example.exceptions;

public class HoldingNotDeletedException extends Exception {
    public HoldingNotDeletedException(String message) {
        super(message);
    }

    public HoldingNotDeletedException(String message, Throwable error) {
        super(message, error);
    }
}
