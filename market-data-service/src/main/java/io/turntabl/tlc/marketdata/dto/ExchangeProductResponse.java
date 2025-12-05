package io.turntabl.tlc.marketdata.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import io.turntabl.tlc.marketdata.entities.ExchangeProductEntity;

public record ExchangeProductResponse(
        UUID id,
        String ticker,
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
        return new ExchangeProductResponse(
                exchangeProduct.getId(),
                exchangeProduct.getTicker(),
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
