package org.example.exceptions;

public class InvalidUserCredentials extends Exception {
    public InvalidUserCredentials(String message) {
        super(message);
    }

    public InvalidUserCredentials(String message, Throwable err) {
        super(message, err);
    }
}
