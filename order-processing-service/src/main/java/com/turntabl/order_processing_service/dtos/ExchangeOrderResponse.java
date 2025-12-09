package com.turntabl.order_processing_service.dtos;

import java.math.BigDecimal;
import java.util.List;

public record ExchangeOrderResponse(
        String exchangeOrderId,
        BigDecimal cumulativeQuantity,
        BigDecimal cumulativePrice,
        String status,
        List<ExecutionFromExchange> executions
) {}

