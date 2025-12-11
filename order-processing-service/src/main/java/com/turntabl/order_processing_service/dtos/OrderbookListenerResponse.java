package com.turntabl.order_processing_service.dtos;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;


@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderbookListenerResponse(
        String exchangeOrderId,
        BigDecimal cumulativeQuantity,
        BigDecimal cumulativePrice,
        String timestamp
) { }
