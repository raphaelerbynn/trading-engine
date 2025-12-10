package org.example.dtos;

import java.math.BigDecimal;

public record WriteHoldingDTO(
        String portfolioId,
        String ticker,
        Integer quantity,
        BigDecimal avgBuyPrice) {
}
