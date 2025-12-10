package com.turntabl.order_processing_service.dtos;

import java.math.BigDecimal;

public record Executions(String timestamp, BigDecimal price, Integer quantity) {
}
