package com.turntabl.order_processing_service.dtos;

public record ApiResponse<T>(
        String message,
        T data
) { }
