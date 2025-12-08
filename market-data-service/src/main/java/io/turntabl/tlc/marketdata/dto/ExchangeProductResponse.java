package io.turntabl.tlc.marketdata.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import io.turntabl.tlc.marketdata.entities.ExchangeProductEntity;

public record ExchangeProductResponse(
        UUID exchangeId,
        String ticker,
        ExchangeResponse exchange,
        BigDecimal bidPrice,
        BigDecimal askPrice,
        int sellLimit,
        int buyLimit,
        BigDecimal maxPriceShift,
        BigDecimal lastTradedPrice,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        LocalDateTime deletedAt) {

    public static ExchangeProductResponse fromEntity(ExchangeProductEntity exchangeProduct) {
        var exchange = ExchangeResponse.fromEntity(exchangeProduct.getExchange(), false);

        return new ExchangeProductResponse(
                exchangeProduct.getExchangeId(),
                exchangeProduct.getTicker(),
                exchange,
                exchangeProduct.getBidPrice(),
                exchangeProduct.getAskPrice(),
                exchangeProduct.getSellLimit(),
                exchangeProduct.getBuyLimit(),
                exchangeProduct.getMaxPriceShift(),
                exchangeProduct.getLastTradedPrice(),
                exchangeProduct.getCreatedAt(),
                exchangeProduct.getUpdatedAt(),
                exchangeProduct.getDeletedAt());
    }
}
