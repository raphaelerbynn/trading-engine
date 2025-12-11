package com.turntabl.order_processing_service.services;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.turntabl.order_processing_service.dtos.ApiResponse;
import com.turntabl.order_processing_service.dtos.ExchangeResponse;
import com.turntabl.order_processing_service.entities.OrderSplit;
import com.turntabl.order_processing_service.exceptions.OrderModificationException;
import com.turntabl.order_processing_service.repositories.OrderCancellationRepository;

@Service
public class OrderCancellationService {

    @Autowired
    OrderCancellationRepository orderCancellationRepository;

    @Autowired
    ExchangeService exchangeService;

    Logger logger = LoggerFactory.getLogger(OrderProcessingService.class);

    public ApiResponse<String> cancelOrder(UUID orderId) {
        OrderSplit orderSplit = orderCancellationRepository.findOrderSplitById(orderId);
        logger.info("Fetched order split for cancellation: {}", orderSplit);
        if (orderSplit == null) {
            throw new RuntimeException("Order not found");
        }
        if ("FILLED".equals(orderSplit.getStatus()) || "CANCELLED".equals(orderSplit.getStatus())) {
            throw new RuntimeException("Order is already filled or cancelled and cannot be cancelled");
        }

        ExchangeResponse exchange = exchangeService.findExchangeById(orderSplit.getExchangeId().toString());
        logger.info("Fetched exchange details for order cancellation: {}", exchange);

        if (orderSplit.getExchangeOrderId() != null) {
            logger.info("Start cancelling order on exchange: {}", exchange.url());
            Boolean result = exchangeService.cancelExchangeOrder(exchange.url(), orderSplit.getExchangeOrderId());
            logger.info("Exchange order cancellation result: {}", result);
            if (!result) {
                throw new OrderModificationException(
                        String.format("Cannot cancel order on exchange (%s)", orderId.toString()));
            }
        }

        orderSplit.setStatus("CANCELLED");
        orderCancellationRepository.updateOrderStatus(orderSplit);
        return new ApiResponse<>("Order cancelled successfully", "Success");
    }
}
