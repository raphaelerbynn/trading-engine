package com.turntabl.order_processing_service.dtos;

import com.turntabl.order_processing_service.enums.OrderType;
import com.turntabl.order_processing_service.enums.Sides;

import java.math.BigDecimal;

public record CreateOrderRequest(
        String symbol, //the ticker
        Sides side, //BUY or SELL
        OrderType type, //either LIMIT or MARKET
        BigDecimal quantity, //quatity of shares
        BigDecimal price, // we ignore for market type
        BigDecimal userBalance, //for now, we pass user balance here for validation purposes
        BigDecimal assetHolding //for now, we pass in value for the holding value for that particular aspect
) {}