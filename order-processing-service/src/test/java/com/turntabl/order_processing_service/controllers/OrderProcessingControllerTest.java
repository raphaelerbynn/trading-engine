/*
 * package com.turntabl.order_processing_service.controllers;
 * 
 * import static org.mockito.ArgumentMatchers.any;
 * import static org.mockito.ArgumentMatchers.eq;
 * import static org.mockito.Mockito.when;
 * import static
 * org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
 * import static
 * org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
 * import static
 * org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
 * import static
 * org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
 * 
 * import java.math.BigDecimal;
 * import java.time.LocalDateTime;
 * import java.util.UUID;
 * 
 * import org.junit.jupiter.api.BeforeEach;
 * import org.junit.jupiter.api.Test;
 * import org.junit.jupiter.api.extension.ExtendWith;
 * import org.mockito.InjectMocks;
 * import org.mockito.Mock;
 * import org.mockito.junit.jupiter.MockitoExtension;
 * import org.springframework.beans.factory.annotation.Autowired;
 * import org.springframework.http.MediaType;
 * import org.springframework.test.web.servlet.MockMvc;
 * import org.springframework.test.web.servlet.setup.MockMvcBuilders;
 * 
 * import com.fasterxml.jackson.databind.ObjectMapper;
 * import com.turntabl.order_processing_service.dtos.ApiResponse;
 * import com.turntabl.order_processing_service.dtos.ModifyOrderRequest;
 * import com.turntabl.order_processing_service.dtos.ModifyOrderResponse;
 * import com.turntabl.order_processing_service.enums.OrderType;
 * import com.turntabl.order_processing_service.enums.Sides;
 * import
 * com.turntabl.order_processing_service.exceptions.OrderModificationException;
 * import
 * com.turntabl.order_processing_service.exceptions.OrderNotFoundException;
 * import
 * com.turntabl.order_processing_service.services.OrderCancellationService;
 * import
 * com.turntabl.order_processing_service.services.OrderModificationService;
 * 
 * @ExtendWith(MockitoExtension.class)
 * class OrderProcessingControllerTest {
 * 
 * private MockMvc mockMvc;
 * 
 * @Autowired
 * private ObjectMapper objectMapper = new ObjectMapper();
 * 
 * @Mock
 * private OrderCancellationService orderCancellationService;
 * 
 * @Mock
 * private OrderModificationService orderModificationService;
 * 
 * @InjectMocks
 * private OrderProcessingController orderProcessingController;
 * 
 * @BeforeEach
 * void setUp() {
 * mockMvc = MockMvcBuilders.standaloneSetup(orderProcessingController)
 * .build();
 * }
 * 
 * @Test
 * void testCancelOrder_Success() throws Exception {
 * UUID orderId = UUID.randomUUID();
 * ApiResponse<String> response = new
 * ApiResponse<>("Order cancelled successfully", "Success");
 * 
 * when(orderCancellationService.cancelOrder(orderId)).thenReturn(response);
 * 
 * mockMvc.perform(delete("/orders/{orderId}", orderId))
 * .andExpect(status().isOk())
 * .andExpect(jsonPath("$.message").value("Order cancelled successfully"))
 * .andExpect(jsonPath("$.data").value("Success"));
 * }
 * 
 * @Test
 * void testCancelOrder_OrderNotFound() throws Exception {
 * UUID orderId = UUID.randomUUID();
 * 
 * when(orderCancellationService.cancelOrder(orderId))
 * .thenThrow(new OrderNotFoundException("Order not found"));
 * 
 * mockMvc.perform(delete("/orders/{orderId}", orderId))
 * .andExpect(status().isNotFound());
 * }
 * 
 * @Test
 * void testCancelOrder_AlreadyCancelled() throws Exception {
 * UUID orderId = UUID.randomUUID();
 * 
 * when(orderCancellationService.cancelOrder(orderId))
 * .thenThrow(new OrderModificationException("Order already cancelled"));
 * 
 * mockMvc.perform(delete("/orders/{orderId}", orderId))
 * .andExpect(status().isBadRequest());
 * }
 * 
 * @Test
 * void testModifyOrder_Success() throws Exception {
 * UUID orderId = UUID.randomUUID();
 * 
 * ModifyOrderRequest request = new ModifyOrderRequest(
 * "PROD-123",
 * new BigDecimal("75.00"),
 * new BigDecimal("160.00"),
 * "BUY",
 * "LIMIT");
 * 
 * ModifyOrderResponse modifyResponse = new ModifyOrderResponse(
 * orderId,
 * "AAPL",
 * Sides.BUY,
 * OrderType.LIMIT,
 * new BigDecimal("75.00"),
 * new BigDecimal("160.00"),
 * "OPEN",
 * LocalDateTime.now());
 * 
 * ApiResponse<ModifyOrderResponse> apiResponse = new ApiResponse<>(
 * "Order modified successfully",
 * modifyResponse);
 * 
 * when(orderModificationService.modifyOrder(eq(orderId),
 * any(ModifyOrderRequest.class)))
 * .thenReturn(apiResponse);
 * 
 * mockMvc.perform(put("/orders/{orderId}", orderId)
 * .contentType(MediaType.APPLICATION_JSON)
 * .content(objectMapper.writeValueAsString(request)))
 * .andExpect(status().isOk())
 * .andExpect(jsonPath("$.message").value("Order modified successfully"))
 * .andExpect(jsonPath("$.data.orderId").value(orderId.toString()))
 * .andExpect(jsonPath("$.data.symbol").value("AAPL"));
 * }
 * 
 * @Test
 * void testModifyOrder_OrderNotOpen() throws Exception {
 * UUID orderId = UUID.randomUUID();
 * ModifyOrderRequest request = new ModifyOrderRequest(
 * "PROD-123", new BigDecimal("75.00"),
 * new BigDecimal("160.00"), "BUY", "LIMIT");
 * 
 * when(orderModificationService.modifyOrder(eq(orderId), any()))
 * .thenThrow(new OrderModificationException("Order is not open"));
 * 
 * mockMvc.perform(put("/orders/{orderId}", orderId)
 * .contentType(MediaType.APPLICATION_JSON)
 * .content(objectMapper.writeValueAsString(request)))
 * .andExpect(status().isBadRequest());
 * }
 * 
 * @Test
 * void testModifyOrder_InvalidOrderId() throws Exception {
 * ModifyOrderRequest request = new ModifyOrderRequest(
 * "PROD-123", new BigDecimal("75.00"),
 * new BigDecimal("160.00"), "BUY", "LIMIT");
 * 
 * mockMvc.perform(put("/orders/{orderId}", "invalid-uuid")
 * .contentType(MediaType.APPLICATION_JSON)
 * .content(objectMapper.writeValueAsString(request)))
 * .andExpect(status().isBadRequest());
 * }
 * }
 */
