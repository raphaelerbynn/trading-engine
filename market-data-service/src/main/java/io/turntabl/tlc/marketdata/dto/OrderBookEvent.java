package io.turntabl.tlc.marketdata.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record OrderBookEvent(
        String orderType,
        String ticker,
        String side,
        UUID exchangeOrderId,
        BigDecimal price,
        int quantity,
        int cumulativeQuantity,
        BigDecimal cumulativePrice,
        String exchangeCode,
        LocalDateTime timestamp) implements Serializable {

    public static OrderBookEvent fromOrderBookRequest(OrderBookRequest dto) {
        return new OrderBookEvent(
                dto.orderType(),
                dto.ticker(),
                dto.side(),
                dto.exchangeOrderId(),
                dto.price(),
                dto.quantity(),
                dto.cumulativeQuantity(),
                dto.cumulativePrice(),
                dto.exchangeCode(),
                dto.timestamp());
    }
}
