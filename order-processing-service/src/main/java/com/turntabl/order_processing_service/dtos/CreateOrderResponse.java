package com.turntabl.order_processing_service.dtos;

import com.turntabl.order_processing_service.entities.OrderSplit;
import com.turntabl.order_processing_service.enums.OrderType;
import com.turntabl.order_processing_service.enums.Sides;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CreateOrderResponse(
        UUID orderId,
        UUID portfolioId,
        String symbol,
        Sides side,
        OrderType type,
        BigDecimal quantity,
        BigDecimal price,
        BigDecimal cumulativeQuantity,
        BigDecimal cumulativePrice,
        String status,
        Instant createdAt,
        List<OrderSplit> splits
) {}
