package com.turntabl.order_processing_service.dtos;

import java.math.BigDecimal;
import java.util.List;

public record OrdersWithExecutions(String product, Integer quantity, BigDecimal price, String side, String type,
        List<Executions> executions, Integer cumulativeQuantity) {
}
