package org.example.utils;

import org.example.models.enums.Status;

public class ApiResponse<T> {
    private Status status;
    private T data;
    private String message;

    public ApiResponse(Status status, T data) {
        this.status = status;
        this.data = data;
    }

    public ApiResponse(Status status, T data, String message) {
        this.status = status;
        this.data = data;
        this.message = message;
    }

    public Status getStatus() {
        return status;
    }

    public T getData() {
        return data;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
