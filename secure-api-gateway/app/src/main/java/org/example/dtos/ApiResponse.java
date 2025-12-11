package org.example.dtos;

import org.example.enums.Status;

public record ApiResponse<T>(Status status, T data, String message) {
}
