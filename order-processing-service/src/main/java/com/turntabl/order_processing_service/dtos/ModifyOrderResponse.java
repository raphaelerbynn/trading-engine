package com.turntabl.order_processing_service.dtos;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.turntabl.order_processing_service.enums.OrderType;
import com.turntabl.order_processing_service.enums.Sides;

public record ModifyOrderResponse(
        UUID orderId,
        String symbol,
        Sides side,
        OrderType type,
        BigDecimal quantity,
        BigDecimal price,
        String status,
        Instant createdAt) {
}
