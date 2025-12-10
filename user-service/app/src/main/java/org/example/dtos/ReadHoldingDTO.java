package org.example.dtos;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ReadHoldingDTO(
        String id,
        String portfolioId,
        String ticker,
        Integer quantity,
        BigDecimal avgBuyPrice,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
