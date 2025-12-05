package io.turntabl.tlc.marketdata.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import io.turntabl.tlc.marketdata.entities.ExchangeEntity;

public record ExchangeResponse(
        UUID id,
        String name,
        String url,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        LocalDateTime deletedAt) {

    public static ExchangeResponse fromEntity(ExchangeEntity entity) {
        return new ExchangeResponse(
                entity.getId(),
                entity.getName(),
                entity.getUrl(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getDeletedAt());
    }
}
