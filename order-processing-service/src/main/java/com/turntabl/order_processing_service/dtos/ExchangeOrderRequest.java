package com.turntabl.order_processing_service.dtos;

import com.turntabl.order_processing_service.enums.OrderType;
import com.turntabl.order_processing_service.enums.Sides;

import java.math.BigDecimal;

public record ExchangeOrderRequest(
        String product,
        Sides side,
        OrderType type,
        BigDecimal quantity,
        BigDecimal price
) {}

