package org.example.exceptions;

public class PortfolioNotDeletedException extends Exception {
    public PortfolioNotDeletedException(String message) {
        super(message);
    }

    public PortfolioNotDeletedException(String message, Throwable error) {
        super(message, error);
    }
}
