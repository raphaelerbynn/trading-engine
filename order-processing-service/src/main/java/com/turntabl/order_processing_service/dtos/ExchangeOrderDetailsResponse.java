package com.turntabl.order_processing_service.dtos;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.turntabl.order_processing_service.enums.OrderType;
import com.turntabl.order_processing_service.enums.Sides;

import java.math.BigDecimal;
import java.util.List;

record Execution(
        String timestamp,
        BigDecimal price,
        BigDecimal quantity
) {}

public record ExchangeOrderDetailsResponse(
        String product,
        Sides side,
        OrderType type,
        BigDecimal quantity,
        BigDecimal price,
        List<Execution> executions,
        @JsonProperty("cumulatitiveQuantity")
        BigDecimal cumulativeQuantity,
        @JsonProperty("cumulatitivePrice")
        BigDecimal cumulativePrice
) { }


