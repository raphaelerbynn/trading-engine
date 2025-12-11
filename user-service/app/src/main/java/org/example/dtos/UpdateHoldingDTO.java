package org.example.dtos;

import java.math.BigDecimal;

public record UpdateHoldingDTO(
        Integer quantity,
        BigDecimal avgBuyPrice) {
}
