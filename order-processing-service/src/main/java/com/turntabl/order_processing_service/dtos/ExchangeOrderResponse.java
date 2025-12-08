package com.turntabl.order_processing_service.dtos;

import java.math.BigDecimal;

public record ExchangeOrderResponse(
        String exchangeOrderId,
        BigDecimal cumulativeQuantity,
        BigDecimal cumulativePrice,
        String status
) {}

