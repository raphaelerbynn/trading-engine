package com.turntabl.order_processing_service.dtos;

public record ExchangeResponse(String id, String code, String name, String url, String createdAt, String updatedAt,
        String deletedAt) {
}
