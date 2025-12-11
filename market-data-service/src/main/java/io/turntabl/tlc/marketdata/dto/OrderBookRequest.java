package io.turntabl.tlc.marketdata.dto;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

// TODO: validation
public record OrderBookRequest(
        @JsonProperty("orderType") String orderType,
        @JsonProperty("product") String ticker,
        @JsonProperty("side") String side,
        @JsonProperty("orderID") UUID exchangeOrderId,
        @JsonProperty("price") BigDecimal price,
        @JsonProperty("qty") int quantity,
        @JsonProperty("cumQty") int cumulativeQuantity,
        @JsonProperty("cumPrx") BigDecimal cumulativePrice,
        @JsonProperty("exchange") String exchangeCode,
        @JsonProperty("timestamp") LocalDateTime timestamp) implements Serializable {
}
