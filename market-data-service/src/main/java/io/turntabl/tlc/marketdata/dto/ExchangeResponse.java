package io.turntabl.tlc.marketdata.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import io.turntabl.tlc.marketdata.entities.ExchangeEntity;

public record ExchangeResponse(
        UUID id,
        String code,
        String name,
        String url,
        List<ExchangeProductResponse> products,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        LocalDateTime deletedAt) {

    public static ExchangeResponse fromEntity(ExchangeEntity entity) {
        return fromEntity(entity, true);
    }

    public static ExchangeResponse fromEntity(ExchangeEntity entity, boolean includeProducts) {
        List<ExchangeProductResponse> products = null;

        if (includeProducts) {
            products = entity.getProducts()
                    .stream()
                    .map(ExchangeProductResponse::fromEntity)
                    .toList();
        }

        return new ExchangeResponse(
                entity.getId(),
                entity.getCode(),
                entity.getName(),
                entity.getUrl(),
                products,
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getDeletedAt());
    }
}
