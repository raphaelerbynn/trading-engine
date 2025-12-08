/*
 * package com.turntabl.order_processing_service.services;
 * 
 * import static org.junit.jupiter.api.Assertions.assertEquals;
 * import static org.junit.jupiter.api.Assertions.assertNotNull;
 * import static org.junit.jupiter.api.Assertions.assertThrows;
 * import static org.mockito.ArgumentMatchers.any;
 * import static org.mockito.ArgumentMatchers.anyString;
 * import static org.mockito.ArgumentMatchers.argThat;
 * import static org.mockito.Mockito.never;
 * import static org.mockito.Mockito.verify;
 * import static org.mockito.Mockito.when;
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
 * 
 * import com.turntabl.order_processing_service.dtos.ApiResponse;
 * import com.turntabl.order_processing_service.dtos.ExchangeResponse;
 * import com.turntabl.order_processing_service.dtos.ModifyOrderRequest;
 * import com.turntabl.order_processing_service.dtos.ModifyOrderResponse;
 * import com.turntabl.order_processing_service.entities.Order;
 * import com.turntabl.order_processing_service.enums.OrderType;
 * import com.turntabl.order_processing_service.enums.Sides;
 * import
 * com.turntabl.order_processing_service.exceptions.OrderModificationException;
 * import
 * com.turntabl.order_processing_service.exceptions.OrderNotFoundException;
 * import com.turntabl.order_processing_service.repositories.
 * OrderModificationRepository;
 * 
 * @ExtendWith(MockitoExtension.class)
 * class OrderModificationServiceTest {
 * 
 * @Mock
 * private OrderModificationRepository orderModificationRepository;
 * 
 * @Mock
 * private ExchangeService exchangeService;
 * 
 * @InjectMocks
 * private OrderModificationService orderModificationService;
 * 
 * private UUID testOrderId;
 * private Order testOrder;
 * private ModifyOrderRequest modifyRequest;
 * private ExchangeResponse exchangeResponse;
 * 
 * @BeforeEach
 * void setUp() {
 * testOrderId = UUID.randomUUID();
 * testOrder = createTestOrder(testOrderId, "OPEN");
 * modifyRequest = new ModifyOrderRequest(
 * "PROD-123",
 * new BigDecimal("75.00"),
 * new BigDecimal("160.00"),
 * "BUY",
 * "LIMIT");
 * exchangeResponse = new ExchangeResponse(
 * "exch-1", "NASDAQ", "NASDAQ Exchange",
 * "https://exchange.example.com",
 * LocalDateTime.now().toString(), null, null);
 * }
 * 
 * @Test
 * void testModifyOrder_Success() {
 * when(orderModificationRepository.findOrderById(testOrderId)).thenReturn(
 * testOrder);
 * when(exchangeService.findExchangeById(anyString())).thenReturn(
 * exchangeResponse);
 * when(exchangeService.modifyExchangeOrder(anyString(), anyString(),
 * any())).thenReturn(true);
 * 
 * ApiResponse<ModifyOrderResponse> response =
 * orderModificationService.modifyOrder(
 * testOrderId, modifyRequest);
 * 
 * assertNotNull(response);
 * assertEquals("Order modified successfully", response.message());
 * assertEquals(testOrderId, response.data().orderId());
 * assertEquals(0,
 * modifyRequest.quantity().compareTo(response.data().quantity()));
 * assertEquals(0, modifyRequest.price().compareTo(response.data().price()));
 * verify(orderModificationRepository).updateOrder(any(Order.class));
 * }
 * 
 * @Test
 * void testModifyOrder_OrderNotFound() {
 * when(orderModificationRepository.findOrderById(testOrderId)).thenReturn(null)
 * ;
 * 
 * assertThrows(OrderNotFoundException.class,
 * () -> orderModificationService.modifyOrder(testOrderId, modifyRequest));
 * verify(exchangeService, never()).modifyExchangeOrder(anyString(),
 * anyString(), any());
 * verify(orderModificationRepository, never()).updateOrder(any());
 * }
 * 
 * @Test
 * void testModifyOrder_OrderNotOpen() {
 * testOrder.setStatus("FILLED");
 * when(orderModificationRepository.findOrderById(testOrderId)).thenReturn(
 * testOrder);
 * 
 * assertThrows(OrderModificationException.class,
 * () -> orderModificationService.modifyOrder(testOrderId, modifyRequest));
 * verify(exchangeService, never()).modifyExchangeOrder(anyString(),
 * anyString(), any());
 * verify(orderModificationRepository, never()).updateOrder(any());
 * }
 * 
 * @Test
 * void testModifyOrder_ExchangeModificationFails() {
 * when(orderModificationRepository.findOrderById(testOrderId)).thenReturn(
 * testOrder);
 * when(exchangeService.findExchangeById(anyString())).thenReturn(
 * exchangeResponse);
 * when(exchangeService.modifyExchangeOrder(anyString(), anyString(),
 * any())).thenReturn(false);
 * 
 * assertThrows(OrderModificationException.class,
 * () -> orderModificationService.modifyOrder(testOrderId, modifyRequest));
 * verify(orderModificationRepository, never()).updateOrder(any());
 * }
 * 
 * @Test
 * void testModifyOrder_NoExchangeOrderId() {
 * testOrder.setExchangeOrderId(null);
 * when(orderModificationRepository.findOrderById(testOrderId)).thenReturn(
 * testOrder);
 * 
 * ApiResponse<ModifyOrderResponse> response =
 * orderModificationService.modifyOrder(
 * testOrderId, modifyRequest);
 * 
 * assertNotNull(response);
 * verify(exchangeService, never()).modifyExchangeOrder(anyString(),
 * anyString(), any());
 * verify(orderModificationRepository).updateOrder(any());
 * }
 * 
 * @Test
 * void testModifyOrder_VerifyExchangeServiceCalledWithCorrectParams() {
 * when(orderModificationRepository.findOrderById(testOrderId)).thenReturn(
 * testOrder);
 * when(exchangeService.findExchangeById(testOrder.getExchangeProductId()))
 * .thenReturn(exchangeResponse);
 * when(exchangeService.modifyExchangeOrder(
 * exchangeResponse.url(),
 * testOrder.getExchangeOrderId(),
 * modifyRequest)).thenReturn(true);
 * 
 * orderModificationService.modifyOrder(testOrderId, modifyRequest);
 * 
 * verify(exchangeService).findExchangeById(testOrder.getExchangeProductId());
 * verify(exchangeService).modifyExchangeOrder(
 * exchangeResponse.url(),
 * testOrder.getExchangeOrderId(),
 * modifyRequest);
 * }
 * 
 * @Test
 * void testModifyOrder_OrderValuesUpdatedCorrectly() {
 * when(orderModificationRepository.findOrderById(testOrderId)).thenReturn(
 * testOrder);
 * when(exchangeService.findExchangeById(anyString())).thenReturn(
 * exchangeResponse);
 * when(exchangeService.modifyExchangeOrder(anyString(), anyString(),
 * any())).thenReturn(true);
 * 
 * orderModificationService.modifyOrder(testOrderId, modifyRequest);
 * 
 * verify(orderModificationRepository)
 * .updateOrder(argThat(order ->
 * order.getQuantity().compareTo(modifyRequest.quantity()) == 0 &&
 * order.getPrice().compareTo(modifyRequest.price()) == 0));
 * }
 * 
 * @Test
 * void testModifyOrder_ResponseContainsAllFields() {
 * when(orderModificationRepository.findOrderById(testOrderId)).thenReturn(
 * testOrder);
 * when(exchangeService.findExchangeById(anyString())).thenReturn(
 * exchangeResponse);
 * when(exchangeService.modifyExchangeOrder(anyString(), anyString(),
 * any())).thenReturn(true);
 * 
 * ApiResponse<ModifyOrderResponse> response =
 * orderModificationService.modifyOrder(
 * testOrderId, modifyRequest);
 * 
 * ModifyOrderResponse data = response.data();
 * assertNotNull(data.orderId());
 * assertNotNull(data.symbol());
 * assertNotNull(data.side());
 * assertNotNull(data.type());
 * assertNotNull(data.quantity());
 * assertNotNull(data.price());
 * assertNotNull(data.status());
 * assertNotNull(data.createdAt());
 * }
 * 
 * private Order createTestOrder(UUID orderId, String status) {
 * Order order = new Order();
 * order.setOrderId(orderId);
 * order.setPortfolioId(UUID.randomUUID());
 * order.setExchangeProductId("PROD-123");
 * order.setExchangeOrderId("EXO-789");
 * order.setSide(Sides.BUY);
 * order.setType(OrderType.LIMIT);
 * order.setSymbol("GOOGL");
 * order.setQuantity(new BigDecimal("50.00"));
 * order.setPrice(new BigDecimal("150.00"));
 * order.setStatus(status);
 * order.setReservedFunds(new BigDecimal("7500.00"));
 * order.setReservedHoldings(BigDecimal.ZERO);
 * order.setCreatedAt(LocalDateTime.now());
 * order.setUpdatedAt(LocalDateTime.now());
 * return order;
 * }
 * }
 */
