package com.turntabl.order_processing_service.clients;

import com.turntabl.order_processing_service.dtos.*;
import com.turntabl.order_processing_service.enums.OrderType;
import com.turntabl.order_processing_service.enums.Sides;
import com.turntabl.order_processing_service.exceptions.BadRequestException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientException;

import java.math.BigDecimal;
import java.util.UUID;

@Component
public class MallonExchangeClient {

    Logger logger = LoggerFactory.getLogger(MallonExchangeClient.class);
    private final WebClient client;
    private final Environment env;

    public MallonExchangeClient(Environment env) {
        this.env = env;
        this.client = WebClient.builder()
                .baseUrl("https://exchange.matraining.com")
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
        String status = "REJECTED";
        String exchangeOrderId = null;
        try {
            ExchangeOrderRequest req = new ExchangeOrderRequest(
                    symbol,
                    side,
                    type,
                    qty,
                    price
            );

            String apiKey = env.getProperty("MALLON_EXCHANGE_API_KEY");
            System.out.println("Sending order to exchange with API Key: " + apiKey);

            exchangeOrderId = client.post()
                    .uri("/{key}/order", apiKey)
                    .bodyValue(req)
                    .retrieve()
                    .bodyToMono(String.class)
                    .map(id -> id.replace("\"", "")) //remove double quotes around the id
                    .block();

            if (exchangeOrderId != null) {
                status = "OPEN";
            }

            //get the order details by the exchangeOrderId
            ExchangeOrderDetailsResponse orderDetails = client.get()
                    .uri("/{key}/order/{orderId}", apiKey, exchangeOrderId.trim())
                    .retrieve()
                    .bodyToMono(ExchangeOrderDetailsResponse.class)
                    .block();

            //buid status
            System.out.println("Order Details from Exchange: " + orderDetails);
            if (orderDetails.cumulativeQuantity().compareTo(BigDecimal.ZERO) == 0) {
                status = "OPEN";
            } else if (orderDetails.cumulativeQuantity().compareTo(orderDetails.quantity()) < 0) {
                status = "PARTIALLY_FILLED";
            } else {
                status = "FILLED";
            }

            return new ExchangeOrderResponse(
                    exchangeOrderId,
                    orderDetails.cumulativeQuantity(),
                    orderDetails.cumulativePrice(),
                    status
            );

        } catch (WebClientException e) {
            logger.error("Error sending order to exchange: {}", String.valueOf(e));
            return new ExchangeOrderResponse(
                    exchangeOrderId,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    status
            );
        }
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
            throw new BadRequestException("Unable to fetch market data for symbol: " + symbol);
        }
    }


}
