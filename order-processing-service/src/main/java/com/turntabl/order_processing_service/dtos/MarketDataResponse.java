package com.turntabl.order_processing_service.dtos;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record MarketDataResponse(
        String TICKER,
        BigDecimal BID_PRICE,
        BigDecimal ASK_PRICE,
        BigDecimal LAST_TRADED_PRICE,
        BigDecimal MAX_PRICE_SHIFT,
        BigDecimal BUY_LIMIT,
        BigDecimal SELL_LIMIT
) {}
