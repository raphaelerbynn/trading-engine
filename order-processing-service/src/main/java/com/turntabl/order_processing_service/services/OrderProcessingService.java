package com.turntabl.order_processing_service.services;

import com.turntabl.order_processing_service.dtos.ApiResponse;
import com.turntabl.order_processing_service.dtos.CreateOrderRequest;
import com.turntabl.order_processing_service.dtos.CreateOrderResponse;
import com.turntabl.order_processing_service.repositories.OrderProcessingRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class OrderProcessingService {

    @Autowired
    OrderProcessingRepository orderProcessingRepository;

    public ApiResponse<CreateOrderResponse> placeOrder(UUID userId, UUID portfolioId, CreateOrderRequest createOrderRequest) {
        return null;
    }
}
