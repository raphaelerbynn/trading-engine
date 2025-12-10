package com.turntabl.order_processing_service.dtos;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

public record OrderbookListenerResponse(
        @JsonProperty("orderID")
        String exechangeOrderId,
        @JsonProperty("cumQty")
        BigDecimal cumulativeQuantity,
        @JsonProperty("cumPrx")
        BigDecimal cumulativePrice,
        String timestamp
) { }
