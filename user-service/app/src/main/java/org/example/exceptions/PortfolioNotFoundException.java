package org.example.exceptions;

public class PortfolioNotFoundException extends Exception {
    public PortfolioNotFoundException(String message) {
        super(message);
    }

    public PortfolioNotFoundException(String message, Throwable error) {
        super(message, error);
    }
}
