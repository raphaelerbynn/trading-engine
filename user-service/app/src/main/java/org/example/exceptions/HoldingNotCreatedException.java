package org.example.exceptions;

public class HoldingNotCreatedException extends Exception {
    public HoldingNotCreatedException(String message) {
        super(message);
    }

    public HoldingNotCreatedException(String message, Throwable error) {
        super(message, error);
    }
}
