package com.turntabl.order_processing_service.dtos;

import java.time.LocalDateTime;

import com.turntabl.order_processing_service.enums.OrderType;
import com.turntabl.order_processing_service.enums.Sides;

public record ReadOrder(
        String orderId,
        String portfolioId,
        String exchangeProductId,
        String exchangeOrderId,
        Sides side,
        OrderType type,
        String symbol,
        Double reservedFunds,
        Double reservedHoldings,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
