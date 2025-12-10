package com.turntabl.order_processing_service.services;

import java.util.UUID;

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

    public ApiResponse<String> cancelOrder(UUID orderId) {
        OrderSplit orderSplit = orderCancellationRepository.findOrderSplitById(orderId);
        if (orderSplit == null) {
            throw new RuntimeException("Order not found");
        }
        if ("FILLED".equals(orderSplit.getStatus()) || "CANCELLED".equals(orderSplit.getStatus())) {
            throw new RuntimeException("Order is already filled or cancelled and cannot be cancelled");
        }

        ExchangeResponse exchange = exchangeService.findExchangeById(orderSplit.getExchangeId().toString());

        if (orderSplit.getExchangeOrderId() != null) {
            Boolean result = exchangeService.cancelExchangeOrder(exchange.url(), orderSplit.getExchangeOrderId());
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
