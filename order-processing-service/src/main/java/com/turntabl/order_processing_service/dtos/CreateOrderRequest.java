package com.turntabl.order_processing_service.dtos;

import java.math.BigDecimal;

public record CreateOrderRequest(
        String symbol, //the ticker
        String side, //BUY or SELL
        String type, //either LIMIT or MARKET
        BigDecimal quantity, //quatity of shares
        BigDecimal price // we ignore for market type
) {}