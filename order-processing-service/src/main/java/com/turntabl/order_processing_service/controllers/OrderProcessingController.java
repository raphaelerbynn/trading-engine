package com.turntabl.order_processing_service.controllers;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.turntabl.order_processing_service.dtos.ApiResponse;
import com.turntabl.order_processing_service.dtos.CreateOrderRequest;
import com.turntabl.order_processing_service.dtos.CreateOrderResponse;
import com.turntabl.order_processing_service.dtos.ModifyOrderRequest;
import com.turntabl.order_processing_service.dtos.ModifyOrderResponse;
import com.turntabl.order_processing_service.services.OrderCancellationService;
import com.turntabl.order_processing_service.services.OrderModificationService;
import com.turntabl.order_processing_service.services.OrderProcessingService;

@RestController
@RequestMapping("/orders")
public class OrderProcessingController {

    @Autowired
    OrderProcessingService orderProcessingService;

    @Autowired
    OrderModificationService orderModificationService;

    @Autowired
    OrderCancellationService orderCancellationService;

    @PostMapping
    public ResponseEntity<ApiResponse<CreateOrderResponse>> placeOrder(
            @RequestBody CreateOrderRequest createOrderRequest) {

        // for now we create custom userId
        UUID userId = UUID.randomUUID();
        UUID portfolioId = UUID.randomUUID();

        ApiResponse<CreateOrderResponse> response = orderProcessingService.placeOrder(portfolioId, createOrderRequest);

        return ResponseEntity.status(201).body(response);
    }

    @PutMapping("/{orderId}")
    public ResponseEntity<ApiResponse<ModifyOrderResponse>> modifyOrder(@PathVariable UUID orderId,
            @RequestBody ModifyOrderRequest request) {
        ApiResponse<ModifyOrderResponse> response = orderModificationService.modifyOrder(orderId, request);
        return ResponseEntity.status(200).body(response);
    }

    @DeleteMapping("/{orderId}")
    public ResponseEntity<ApiResponse<String>> cancelOrder(@PathVariable UUID orderId) {
        ApiResponse<String> response = orderCancellationService.cancelOrder(orderId);
        return ResponseEntity.status(200).body(response);
    }
}
