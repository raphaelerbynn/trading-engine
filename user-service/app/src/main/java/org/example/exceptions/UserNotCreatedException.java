package org.example.exceptions;

public class UserNotCreatedException extends Exception {
    public UserNotCreatedException(String message) {
        super(message);
    }

    public UserNotCreatedException(String message, Throwable error) {
        super(message, error);
    }
}
