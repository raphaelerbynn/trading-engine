package com.turntabl.order_processing_service.dtos;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ExchangeOrderResponse(
        String exchangeOrderId,
        BigDecimal cumulativeQuantity,
        BigDecimal cumulativePrice,
        String status
) {}

