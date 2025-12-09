package com.turntabl.order_processing_service.dtos;

import java.math.BigDecimal;
import java.util.UUID;

public record ExecutionResponse(
        UUID executionId,
        UUID executionOrderId,
        String timestamp,
        BigDecimal price,
        BigDecimal quantity
) {}
