package com.turntabl.order_processing_service.controllers;

import com.turntabl.order_processing_service.services.OrderProcessingService;
import com.turntabl.order_processing_service.dtos.ApiResponse;
import com.turntabl.order_processing_service.dtos.CreateOrderRequest;
import com.turntabl.order_processing_service.dtos.CreateOrderResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/orders")
public class OrderProcessingController {

    @Autowired
    OrderProcessingService orderProcessingService;

    @PostMapping
    public ResponseEntity<ApiResponse<CreateOrderResponse>> placeOrder(@RequestBody CreateOrderRequest createOrderRequest) {

        //for now we create custom userId
        UUID userId = UUID.randomUUID();
        UUID portfolioId = UUID.randomUUID();

        ApiResponse<CreateOrderResponse> response = orderProcessingService.placeOrder(portfolioId, createOrderRequest);

        return ResponseEntity.status(201).body(response);
    }

}
