package com.turntabl.order_processing_service.dtos;

import com.turntabl.order_processing_service.enums.OrderType;
import com.turntabl.order_processing_service.enums.Sides;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record CreateOrderResponse(
        UUID orderId,
        UUID portfolioId,
        String exchangeOrderId,
        String symbol,
        Sides side,
        OrderType type,
        BigDecimal quantity,
        BigDecimal price,
        String status,
        LocalDateTime createdAt
) {}
