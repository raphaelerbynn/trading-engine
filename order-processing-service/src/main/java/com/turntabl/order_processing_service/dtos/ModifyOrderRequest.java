package com.turntabl.order_processing_service.dtos;

import java.math.BigDecimal;

public record ModifyOrderRequest(
        String product,
        BigDecimal quantity,
        BigDecimal price,
        String side,
        String type) {
}
