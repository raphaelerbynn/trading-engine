package com.turntabl.order_processing_service.dtos;

import java.math.BigDecimal;

public record ExecutionFromExchange(
        String timestamp,
        BigDecimal price,
        BigDecimal quantity
) {}
