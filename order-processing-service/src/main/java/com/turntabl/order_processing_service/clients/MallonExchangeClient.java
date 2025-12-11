package com.turntabl.order_processing_service.clients;

import com.turntabl.order_processing_service.dtos.*;
import com.turntabl.order_processing_service.enums.OrderType;
import com.turntabl.order_processing_service.enums.Sides;
import com.turntabl.order_processing_service.exceptions.BadRequestException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientException;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Component
public class MallonExchangeClient {

    Logger logger = LoggerFactory.getLogger(MallonExchangeClient.class);
    private final WebClient client;
    //private final Environment env;

    @Value("${exchange.private-key}")
    private String apiKey;

    public MallonExchangeClient() {
        //this.env = env;
        this.client = WebClient.builder()
                .baseUrl("https://exchange.matraining.com")
                .build();
    }

    public MallonExchangeClient(String url, String apiKey) {
        this.apiKey = apiKey;
        this.client = WebClient.builder()
                .baseUrl(url)
                .build();
    }

    //send order to exchange
    public ExchangeOrderResponse sendOrderToExchange(
            String symbol,
            Sides side,
            OrderType type,
            BigDecimal qty,
            BigDecimal price
    ) {

        if (apiKey == null || apiKey.isBlank()) {
            throw new BadRequestException("Missing Exchange API key");
        }

        ExchangeOrderRequest req = new ExchangeOrderRequest(
                symbol,
                side,
                type,
                qty,
                price
        );

        int maxRetries = 3;
        long backoff = 500; //initial backoff in ms

        String exchangeOrderId = null;
        String status = "FAILED";

        for (int attempt = 1; attempt <= maxRetries; attempt++) {

            logger.info("Attempt {} - Sending order at {}. Payload={}", attempt, Instant.now(), req);

            try {
                exchangeOrderId = client.post()
                        .uri("/{key}/order", apiKey)
                        .bodyValue(req)
                        .retrieve()
                        .bodyToMono(String.class)
                        .map(id -> id.replace("\"", ""))
                        .block();
                logger.info("Exchange returned orderId={} on attempt {}", exchangeOrderId, attempt);

                //success so we wont retry
                status = "OPEN";

                //get order details to determine initial status
                ExchangeOrderDetailsResponse details = client.get()
                        .uri("/{key}/order/{orderId}", apiKey, exchangeOrderId)
                        .retrieve()
                        .bodyToMono(ExchangeOrderDetailsResponse.class)
                        .block();

                logger.info("Order details fetched: {}", details);

                if (details.cumulativeQuantity().compareTo(BigDecimal.ZERO) == 0) {
                    status = "OPEN";
                } else if (details.cumulativeQuantity().compareTo(details.quantity()) < 0) {
                    status = "PARTIALLY_FILLED";
                } else {
                    status = "FILLED";
                }

                return new ExchangeOrderResponse(
                        exchangeOrderId,
                        details.cumulativeQuantity(),
                        details.cumulativePrice() == null ? BigDecimal.ZERO : details.cumulativePrice(),
                        status,
                        details.executions()
                );

            } catch (WebClientResponseException e) {
                int code = e.getStatusCode().value();
                logger.error("Exchange response error on attempt {}: code={}, body={}", attempt, code, e.getResponseBodyAsString());

                //i aint retrying for 400 code
                if (code == 400) {
                    return new ExchangeOrderResponse(null, BigDecimal.ZERO, BigDecimal.ZERO, "REJECTED", null);
                }

                //429 rate limiting
                if (code == 429) {
                    logger.warn("Rate limited. Attempt {}. Waiting {} ms before retry", attempt, backoff);
                    sleep(backoff);
                    backoff *= 2;
                    continue;
                }

                //anything in the 4xx range is a failure
                if (code >= 401 && code < 500) {
                    return new ExchangeOrderResponse(null, BigDecimal.ZERO, BigDecimal.ZERO, "FAILED", null);
                }

                //any server errors - 5xx, we retry
                if (code >= 500) {
                    if (attempt == maxRetries) {
                        return new ExchangeOrderResponse(null, BigDecimal.ZERO, BigDecimal.ZERO, "FAILED", null);
                    }
                    logger.warn("Server error. Retrying in {} ms.", backoff);
                    sleep(backoff);
                    backoff *= 2;
                }

            } catch (WebClientRequestException e) {
                //network error - retry
                logger.error("Network error communicating with exchange: {}", e.getMessage());

                boolean timeout = e.getMessage().toLowerCase().contains("timeout");

                if (attempt == maxRetries) {
                    return new ExchangeOrderResponse(
                            exchangeOrderId,
                            BigDecimal.ZERO,
                            BigDecimal.ZERO,
                            timeout ? "UNKNOWN" : "FAILED",
                            null
                    );
                }
                logger.warn("Network issue, retry in {} ms.", backoff);
                sleep(backoff);
                backoff *= 2;
            }
        }

        //if retry fails
        return new ExchangeOrderResponse(exchangeOrderId, BigDecimal.ZERO, BigDecimal.ZERO, status, null);
    }

    private void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ignored) {}
    }


    //fetch market data for a given symbol
    public MarketDataResponse getMarketData(String symbol) {
        try {
            System.out.println("Fetching market data for symbol: " + symbol);
            return client.get()
                    .uri("/pd/{symbol}", symbol)
                    .retrieve()
                    .bodyToMono(MarketDataResponse.class)
                    .block();
        } catch (WebClientException e) {
            System.out.println("Error fetching market data: " + e.getMessage());
//            throw new BadRequestException("Unable to fetch market data for symbol: " + symbol);
            return null;
        }
    }

    //fetch order book for a given product + side ("buy" or "sell")
    public List<OrderBookEntry> getOrderBook(String symbol, Sides side) {
        try {
            return client.get()
                    .uri("/orderbook/{symbol}/{side}", symbol, side.toString().toLowerCase())
                    .retrieve()
                    .bodyToFlux(OrderBookEntry.class)
                    .collectList()
                    .block();
        } catch (WebClientException e) {
            logger.warn("Error fetching order book for {} {}: {}", symbol, side, e.getMessage());
            return List.of();
        }
    }

    //fetch details of an existing order
    public ExchangeOrderDetailsResponse getOrderDetails(String exchangeOrderId) {
        try {
            return client.get()
                    .uri("/{key}/order/{orderId}", apiKey, exchangeOrderId)
                    .retrieve()
                    .bodyToMono(ExchangeOrderDetailsResponse.class)
                    .block();
        } catch (WebClientException e) {
            logger.warn("Error fetching order details for {}: {}", exchangeOrderId, e.getMessage());
            return null;
        }
    }

}
