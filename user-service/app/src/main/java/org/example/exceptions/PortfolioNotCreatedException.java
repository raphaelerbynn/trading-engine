package org.example.exceptions;

public class PortfolioNotCreatedException extends Exception {
    public PortfolioNotCreatedException(String message) {
        super(message);
    }

    public PortfolioNotCreatedException(String message, Throwable error) {
        super(message, error);
    }
}
