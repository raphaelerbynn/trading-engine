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
 * import com.turntabl.order_processing_service.entities.Order;
 * import com.turntabl.order_processing_service.enums.OrderType;
 * import com.turntabl.order_processing_service.enums.Sides;
 * import
 * com.turntabl.order_processing_service.exceptions.OrderModificationException;
 * import
 * com.turntabl.order_processing_service.exceptions.OrderNotFoundException;
 * import com.turntabl.order_processing_service.repositories.
 * OrderCancellationRepository;
 * 
 * @ExtendWith(MockitoExtension.class)
 * class OrderCancellationServiceTest {
 * 
 * @Mock
 * private OrderCancellationRepository orderCancellationRepository;
 * 
 * @Mock
 * private ExchangeService exchangeService;
 * 
 * @InjectMocks
 * private OrderCancellationService orderCancellationService;
 * 
 * private UUID testOrderId;
 * private Order testOrder;
 * private ExchangeResponse exchangeResponse;
 * 
 * @BeforeEach
 * void setUp() {
 * testOrderId = UUID.randomUUID();
 * testOrder = createTestOrder(testOrderId, "OPEN");
 * exchangeResponse = new ExchangeResponse(
 * "exch-1", "NASDAQ", "NASDAQ Exchange",
 * "https://exchange.example.com",
 * LocalDateTime.now().toString(), null, null);
 * }
 * 
 * @Test
 * void testCancelOrder_Success() {
 * when(orderCancellationRepository.findOrderById(testOrderId)).thenReturn(
 * testOrder);
 * when(exchangeService.findExchangeById(anyString())).thenReturn(
 * exchangeResponse);
 * when(exchangeService.cancelExchangeOrder(anyString(),
 * anyString())).thenReturn(true);
 * 
 * ApiResponse<String> response =
 * orderCancellationService.cancelOrder(testOrderId);
 * 
 * assertNotNull(response);
 * assertEquals("Order cancelled successfully", response.message());
 * assertEquals("Success", response.data());
 * verify(orderCancellationRepository).updateOrderStatus(argThat(order ->
 * "CANCELLED".equals(order.getStatus())));
 * }
 * 
 * @Test
 * void testCancelOrder_OrderNotFound() {
 * when(orderCancellationRepository.findOrderById(testOrderId)).thenReturn(null)
 * ;
 * 
 * assertThrows(OrderNotFoundException.class, () ->
 * orderCancellationService.cancelOrder(testOrderId));
 * verify(exchangeService, never()).cancelExchangeOrder(anyString(),
 * anyString());
 * verify(orderCancellationRepository, never()).updateOrderStatus(any());
 * }
 * 
 * @Test
 * void testCancelOrder_AlreadyCancelled() {
 * testOrder.setStatus("CANCELLED");
 * when(orderCancellationRepository.findOrderById(testOrderId)).thenReturn(
 * testOrder);
 * 
 * assertThrows(OrderModificationException.class, () ->
 * orderCancellationService.cancelOrder(testOrderId));
 * verify(exchangeService, never()).cancelExchangeOrder(anyString(),
 * anyString());
 * }
 * 
 * @Test
 * void testCancelOrder_AlreadyFilled() {
 * testOrder.setStatus("FILLED");
 * when(orderCancellationRepository.findOrderById(testOrderId)).thenReturn(
 * testOrder);
 * 
 * assertThrows(OrderModificationException.class, () ->
 * orderCancellationService.cancelOrder(testOrderId));
 * verify(exchangeService, never()).cancelExchangeOrder(anyString(),
 * anyString());
 * }
 * 
 * @Test
 * void testCancelOrder_ExchangeCancellationFails() {
 * when(orderCancellationRepository.findOrderById(testOrderId)).thenReturn(
 * testOrder);
 * when(exchangeService.findExchangeById(anyString())).thenReturn(
 * exchangeResponse);
 * when(exchangeService.cancelExchangeOrder(anyString(),
 * anyString())).thenReturn(false);
 * 
 * assertThrows(OrderModificationException.class, () ->
 * orderCancellationService.cancelOrder(testOrderId));
 * verify(orderCancellationRepository, never()).updateOrderStatus(any());
 * }
 * 
 * @Test
 * void testCancelOrder_NoExchangeOrderId() {
 * testOrder.setExchangeOrderId(null);
 * when(orderCancellationRepository.findOrderById(testOrderId)).thenReturn(
 * testOrder);
 * when(exchangeService.findExchangeById(anyString())).thenReturn(
 * exchangeResponse);
 * 
 * ApiResponse<String> response =
 * orderCancellationService.cancelOrder(testOrderId);
 * 
 * assertNotNull(response);
 * verify(exchangeService, never()).cancelExchangeOrder(anyString(),
 * anyString());
 * verify(orderCancellationRepository).updateOrderStatus(any());
 * }
 * 
 * @Test
 * void testCancelOrder_VerifyExchangeServiceCalledWithCorrectParams() {
 * when(orderCancellationRepository.findOrderById(testOrderId)).thenReturn(
 * testOrder);
 * when(exchangeService.findExchangeById(testOrder.getExchangeProductId()))
 * .thenReturn(exchangeResponse);
 * when(exchangeService.cancelExchangeOrder(exchangeResponse.url(),
 * testOrder.getExchangeOrderId()))
 * .thenReturn(true);
 * 
 * orderCancellationService.cancelOrder(testOrderId);
 * 
 * verify(exchangeService).findExchangeById(testOrder.getExchangeProductId());
 * verify(exchangeService).cancelExchangeOrder(exchangeResponse.url(),
 * testOrder.getExchangeOrderId());
 * }
 * 
 * private Order createTestOrder(UUID orderId, String status) {
 * Order order = new Order();
 * order.setOrderId(orderId);
 * order.setPortfolioId(UUID.randomUUID());
 * order.setExchangeProductId("PROD-123");
 * order.setExchangeOrderId("EXO-456");
 * order.setSide(Sides.BUY);
 * order.setType(OrderType.LIMIT);
 * order.setSymbol("AAPL");
 * order.setQuantity(new BigDecimal("100.00"));
 * order.setPrice(new BigDecimal("150.00"));
 * order.setStatus(status);
 * order.setReservedFunds(new BigDecimal("15000.00"));
 * order.setReservedHoldings(BigDecimal.ZERO);
 * order.setCreatedAt(LocalDateTime.now());
 * order.setUpdatedAt(LocalDateTime.now());
 * return order;
 * }
 * }
 */
