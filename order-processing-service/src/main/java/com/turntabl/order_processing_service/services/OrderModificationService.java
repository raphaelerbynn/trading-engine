package com.turntabl.order_processing_service.services;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.turntabl.order_processing_service.dtos.ApiResponse;
import com.turntabl.order_processing_service.dtos.ExchangeResponse;
import com.turntabl.order_processing_service.dtos.ModifyOrderRequest;
import com.turntabl.order_processing_service.dtos.ModifyOrderResponse;
import com.turntabl.order_processing_service.entities.Order;
import com.turntabl.order_processing_service.entities.OrderSplit;
import com.turntabl.order_processing_service.exceptions.OrderModificationException;
import com.turntabl.order_processing_service.exceptions.OrderNotFoundException;
import com.turntabl.order_processing_service.repositories.OrderModificationRepository;

@Service
public class OrderModificationService {

    @Autowired
    OrderModificationRepository orderModificationRepository;

    @Autowired
    ExchangeService exchangeService;

    public ApiResponse<ModifyOrderResponse> modifyOrder(UUID orderId, ModifyOrderRequest modifyOrderRequest) {
        Order order = orderModificationRepository.findOrderById(orderId);
        OrderSplit orderSplit = orderModificationRepository.findOrderSplitById(orderId);
        if (orderSplit == null)
            throw new OrderNotFoundException("Order ID (" + orderId + ") cannot found");

        if (!"OPEN".equals(orderSplit.getStatus()))
            throw new OrderModificationException("Order ID (" + orderId + ") is not open and cannot be modified");

        if (orderSplit.getExchangeOrderId() != null) {
            ExchangeResponse exchange = exchangeService.findExchangeById(orderSplit.getExchangeId().toString());
            Boolean result = exchangeService.modifyExchangeOrder(
                    exchange.url(),
                    orderSplit.getExchangeOrderId(),
                    modifyOrderRequest);

            if (!result) {
                throw new OrderModificationException(
                        String.format("Cannot modify order on exchange (%s)", orderId.toString()));
            }
        }

        orderSplit.setPrice(modifyOrderRequest.price());
        orderSplit.setQuantity(modifyOrderRequest.quantity());

        orderModificationRepository.updateOrderSplit(orderSplit);

        ModifyOrderResponse response = new ModifyOrderResponse(
                orderSplit.getOrderId(),
                order.getSymbol(),
                order.getSide(),
                order.getType(),
                orderSplit.getQuantity(),
                orderSplit.getPrice(),
                orderSplit.getStatus(),
                orderSplit.getCreatedAt());

        return new ApiResponse<>("Order modified successfully", response);
    }
}
