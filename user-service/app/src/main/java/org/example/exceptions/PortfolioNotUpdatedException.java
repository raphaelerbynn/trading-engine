package org.example.exceptions;

public class PortfolioNotUpdatedException extends Exception {
    public PortfolioNotUpdatedException(String message) {
        super(message);
    }

    public PortfolioNotUpdatedException(String message, Throwable error) {
        super(message, error);
    }
}
