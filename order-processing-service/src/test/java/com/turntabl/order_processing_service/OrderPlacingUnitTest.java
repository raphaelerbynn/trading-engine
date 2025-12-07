package com.turntabl.order_processing_service;


import com.turntabl.order_processing_service.clients.MallonExchangeClient;
import com.turntabl.order_processing_service.dtos.CreateOrderRequest;
import com.turntabl.order_processing_service.dtos.ExchangeOrderResponse;
import com.turntabl.order_processing_service.dtos.MarketDataResponse;
import com.turntabl.order_processing_service.entities.Order;
import com.turntabl.order_processing_service.entities.OrderSplit;
import com.turntabl.order_processing_service.enums.OrderType;
import com.turntabl.order_processing_service.enums.Sides;
import com.turntabl.order_processing_service.exceptions.BadRequestException;
import com.turntabl.order_processing_service.repositories.OrderProcessingRepository;
import com.turntabl.order_processing_service.services.OrderProcessingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class OrderPlacingUnitTest {
    @Mock
    private OrderProcessingRepository orderRepo;

    @Mock
    private MallonExchangeClient exchangeClient;

    @InjectMocks
    private OrderProcessingService service;

    private UUID portfolioId;

    @BeforeEach
    public void setup() {
        MockitoAnnotations.openMocks(this);
        portfolioId = UUID.randomUUID();
        MarketDataResponse md = new MarketDataResponse(
                "AAPL",
                BigDecimal.valueOf(150),
                BigDecimal.valueOf(150),
                BigDecimal.valueOf(500),
                BigDecimal.valueOf(1000),
                BigDecimal.valueOf(5000),
                BigDecimal.valueOf(10000)
        );
        when(exchangeClient.getMarketData(anyString())).thenReturn(md);


        //successful exchange order response
        ExchangeOrderResponse exchangeOrderResponse = new ExchangeOrderResponse(
                UUID.randomUUID().toString(),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                "OPEN"
        );
        when(exchangeClient.sendOrderToExchange(anyString(), any(), any(), any(), any())).thenReturn(exchangeOrderResponse);

    }

    @Test
    void testValidBuyLimitOrderGivenARequestOrderAndItSavesSuccessfully() {
        CreateOrderRequest req = new CreateOrderRequest(
                "AAPL",
                Sides.BUY,
                OrderType.LIMIT,
                BigDecimal.valueOf(10),
                BigDecimal.valueOf(150),
                BigDecimal.valueOf(5000),
                BigDecimal.ZERO
        );

        // Simulate successful DB insert
        doAnswer(inv -> {
            Order order = inv.getArgument(0);
            order.setOrderId(UUID.randomUUID());
            return order;
        }).when(orderRepo).insertNewOrder(any(Order.class));

        doAnswer(
                inv -> {
                    OrderSplit split = inv.getArgument(0);
                    split.setOrderSplitId(UUID.randomUUID());
                    return split;
                }
        ).when(orderRepo).insertSplit(any(OrderSplit.class));

        assertDoesNotThrow(() -> service.placeOrder(portfolioId, req));

        verify(orderRepo, times(1)).insertNewOrder(any(Order.class));
        verify(orderRepo, times(1)).insertSplit(any(OrderSplit.class));
    }

    @Test
    void testLimitOrderGivenMissingPriceShouldThrowException() {
        CreateOrderRequest req = new CreateOrderRequest(
                "AAPL",
                Sides.BUY,
                OrderType.LIMIT,
                BigDecimal.valueOf(5),
                null,
                BigDecimal.valueOf(1000),
                BigDecimal.ZERO
        );

        assertThrows(
                BadRequestException.class,
                () -> service.placeOrder(portfolioId, req));
    }

    @Test
    void testInsufficientFunds_ShouldThrow() {
        CreateOrderRequest req = new CreateOrderRequest(
                "AAPL",
                Sides.BUY,
                OrderType.LIMIT,
                BigDecimal.valueOf(10),
                BigDecimal.valueOf(500),
                BigDecimal.valueOf(200),     // not enough money
                BigDecimal.ZERO
        );

        assertThrows(BadRequestException.class,
                () -> service.placeOrder(portfolioId, req));
    }

    @Test
    void testValidSellLimitOrderGivenUserHasEnoughHoldingToSellSuccessfully() {
        CreateOrderRequest req = new CreateOrderRequest(
                "AAPL",
                Sides.SELL,
                OrderType.LIMIT,
                BigDecimal.valueOf(5),
                BigDecimal.valueOf(100),
                BigDecimal.ZERO,
                BigDecimal.valueOf(10) //this is the user holding
        );

        doAnswer(inv -> {
            Order order = inv.getArgument(0);
            order.setOrderId(UUID.randomUUID());
            return order;
        }).when(orderRepo).insertNewOrder(any(Order.class));

        assertDoesNotThrow(() -> service.placeOrder(portfolioId, req));
    }

    @Test
    void testInsufficientHoldingsShouldThrowException() {
        CreateOrderRequest req = new CreateOrderRequest(
                "AAPL",
                Sides.SELL,
                OrderType.LIMIT,
                BigDecimal.valueOf(10), //selling 10 shares
                BigDecimal.valueOf(500),
                BigDecimal.ZERO,
                BigDecimal.valueOf(5)  // user only has 5 shares
        );

        assertThrows(BadRequestException.class,
                () -> service.placeOrder(portfolioId, req));
    }

    @Test
    void testValidMarketOrderGivenPriceNotStated() {
        CreateOrderRequest req = new CreateOrderRequest(
                "AAPL",
                Sides.BUY,
                OrderType.MARKET,
                BigDecimal.valueOf(3),
                null,
                BigDecimal.valueOf(1000),
                BigDecimal.ZERO
        );

        doAnswer(inv -> {
            Order order = inv.getArgument(0);
            order.setOrderId(UUID.randomUUID());
            return order;
        }).when(orderRepo).insertNewOrder(any(Order.class));

        assertDoesNotThrow(() -> service.placeOrder(portfolioId, req));
    }

    @Test
    void testMissingSymbolShouldThrowException() {
        CreateOrderRequest req = new CreateOrderRequest(
                "", //no symbol
                Sides.BUY,
                OrderType.LIMIT,
                BigDecimal.valueOf(5),
                BigDecimal.valueOf(100),
                BigDecimal.valueOf(1000),
                BigDecimal.ZERO
        );
        CreateOrderRequest req2 = new CreateOrderRequest(
                "",
                Sides.SELL,
                OrderType.MARKET,
                BigDecimal.valueOf(5),
                BigDecimal.valueOf(100),
                BigDecimal.valueOf(1000),
                BigDecimal.ZERO
        );

        assertThrows(
                BadRequestException.class,
                () -> service.placeOrder(portfolioId, req)
        );
        assertThrows(
                BadRequestException.class,
                () -> service.placeOrder(portfolioId, req2)
        );
    }

    @Test
    void testQuantityZeroShouldThrowException() {
        CreateOrderRequest req = new CreateOrderRequest(
                "AAPL",
                Sides.BUY,
                OrderType.LIMIT,
                BigDecimal.ZERO,
                BigDecimal.valueOf(100),
                BigDecimal.valueOf(1000),
                BigDecimal.ZERO
        );

        assertThrows(
                BadRequestException.class,
                () -> service.placeOrder(portfolioId, req)
        );
    }

    @Test
    void testNegativeQuantityShouldThrowException() {
        CreateOrderRequest req = new CreateOrderRequest(
                "AAPL",
                Sides.BUY,
                OrderType.LIMIT,
                BigDecimal.valueOf(-5), //negative quantity
                BigDecimal.valueOf(100),
                BigDecimal.valueOf(1000),
                BigDecimal.ZERO
        );

        assertThrows(
                BadRequestException.class,
                () -> service.placeOrder(portfolioId, req));
    }

    @Test
    void testBuyLimitReservesFundsAndPersistsNewWithTimestamp() {
        CreateOrderRequest req = new CreateOrderRequest(
                "AAPL",
                Sides.BUY,
                OrderType.LIMIT,
                BigDecimal.valueOf(2),
                BigDecimal.valueOf(150),
                BigDecimal.valueOf(1000),
                BigDecimal.ZERO
        );


        doAnswer(inv -> {
            Order order = inv.getArgument(0);
            order.setOrderId(UUID.randomUUID());
            order.setCreatedAt(LocalDateTime.now());
            order.setStatus("NEW");
            return order;
        }).when(orderRepo).insertNewOrder(any(Order.class));

        ArgumentCaptor<Order> orderCaptor = ArgumentCaptor.forClass(Order.class);
        ArgumentCaptor<OrderSplit> splitCaptor = ArgumentCaptor.forClass(OrderSplit.class);

        doAnswer(inv -> {
            OrderSplit s = inv.getArgument(0);
            s.setOrderSplitId(UUID.randomUUID());
            s.setCreatedAt(LocalDateTime.now());
            return s;
        }).when(orderRepo).insertSplit(any(OrderSplit.class));

        assertDoesNotThrow(() -> service.placeOrder(portfolioId, req));

        verify(orderRepo, times(1)).insertNewOrder(orderCaptor.capture());
        verify(orderRepo, times(1)).insertSplit(splitCaptor.capture());

        Order saved = orderCaptor.getValue();
        OrderSplit savedSplit = splitCaptor.getValue();

        assertNotNull(saved.getOrderId());
        assertEquals("NEW", saved.getStatus());
        assertNotNull(saved.getCreatedAt());

        // reserved funds should equal price * qty
        BigDecimal expectedReserved = req.price().multiply(req.quantity());
        assertEquals(0, expectedReserved.compareTo(saved.getReservedFunds()));

        // split quantity equals requested qty
        assertEquals(0, req.quantity().compareTo(savedSplit.getQuantity()));
    }

    @Test
    void testMarketBuy_UsesMarketPriceToReserveFunds() {
        // override market data to have a known bid price
        MarketDataResponse md = new MarketDataResponse(
                "AAPL",
                BigDecimal.valueOf(120), // BID_PRICE
                BigDecimal.valueOf(121),
                BigDecimal.valueOf(120),
                BigDecimal.valueOf(10),
                BigDecimal.valueOf(1000),
                BigDecimal.valueOf(1000)
        );
        when(exchangeClient.getMarketData(anyString())).thenReturn(md);

        CreateOrderRequest req = new CreateOrderRequest(
                "AAPL",
                Sides.BUY,
                OrderType.MARKET,
                BigDecimal.valueOf(3),
                null,
                BigDecimal.valueOf(1000),
                BigDecimal.ZERO
        );

        doAnswer(inv -> {
            Order order = inv.getArgument(0);
            order.setOrderId(UUID.randomUUID());
            order.setCreatedAt(LocalDateTime.now());
            order.setStatus("NEW");
            return order;
        }).when(orderRepo).insertNewOrder(any(Order.class));

        ArgumentCaptor<Order> orderCaptor = ArgumentCaptor.forClass(Order.class);
        doAnswer(inv -> {
            OrderSplit s = inv.getArgument(0);
            s.setOrderSplitId(UUID.randomUUID());
            s.setCreatedAt(LocalDateTime.now());
            return s;
        }).when(orderRepo).insertSplit(any(OrderSplit.class));

        assertDoesNotThrow(() -> service.placeOrder(portfolioId, req));

        verify(orderRepo).insertNewOrder(orderCaptor.capture());
        Order saved = orderCaptor.getValue();

        // for market orders, service uses md.BID_PRICE to compute reserved funds
        BigDecimal expected = md.BID_PRICE().multiply(req.quantity());
        assertEquals(0, expected.compareTo(saved.getReservedFunds()));
    }

    @Test
    void testUnknownSymbol_ThrowsBadRequest() {
        when(exchangeClient.getMarketData(eq("UNKNOWN"))).thenReturn(null);

        CreateOrderRequest req = new CreateOrderRequest(
                "UNKNOWN",
                Sides.BUY,
                OrderType.LIMIT,
                BigDecimal.valueOf(1),
                BigDecimal.valueOf(10),
                BigDecimal.valueOf(1000),
                BigDecimal.ZERO
        );

        BadRequestException ex = assertThrows(BadRequestException.class, () -> service.placeOrder(portfolioId, req));
        assertTrue(ex.getMessage().toLowerCase().contains("unable to fetch market data") || ex.getMessage().toLowerCase().contains("symbol"));

        verify(orderRepo, never()).insertNewOrder(any());
    }

    @Test
    void testPriceExceedsMaxShift_ThrowsBadRequest() {
        // set market data with last=100 shift=5
        MarketDataResponse md = new MarketDataResponse(
                "AAPL",
                BigDecimal.valueOf(100),
                BigDecimal.valueOf(101),
                BigDecimal.valueOf(100), // last
                BigDecimal.valueOf(5),   // max shift
                BigDecimal.valueOf(1000),
                BigDecimal.valueOf(1000)
        );
        when(exchangeClient.getMarketData(anyString())).thenReturn(md);

        CreateOrderRequest req = new CreateOrderRequest(
                "AAPL",
                Sides.BUY,
                OrderType.LIMIT,
                BigDecimal.valueOf(1),
                BigDecimal.valueOf(200), // price far from last
                BigDecimal.valueOf(1000),
                BigDecimal.ZERO
        );

        BadRequestException ex = assertThrows(BadRequestException.class, () -> service.placeOrder(portfolioId, req));
        assertTrue(ex.getMessage().toLowerCase().contains("price exceeds") || ex.getMessage().toLowerCase().contains("max price shift"));

        verify(orderRepo, never()).insertNewOrder(any());
    }

    @Test
    void testQuantityExceedsExchangeLimit_ThrowsBadRequest() {
        MarketDataResponse md = new MarketDataResponse(
                "AAPL",
                BigDecimal.valueOf(100),
                BigDecimal.valueOf(101),
                BigDecimal.valueOf(100),
                BigDecimal.valueOf(10),
                BigDecimal.valueOf(5),   // buy limit small
                BigDecimal.valueOf(5)    // sell limit small
        );
        when(exchangeClient.getMarketData(anyString())).thenReturn(md);

        CreateOrderRequest req = new CreateOrderRequest(
                "AAPL",
                Sides.BUY,
                OrderType.LIMIT,
                BigDecimal.valueOf(10),
                BigDecimal.valueOf(100),
                BigDecimal.valueOf(10000),
                BigDecimal.ZERO
        );

        BadRequestException ex = assertThrows(BadRequestException.class, () -> service.placeOrder(portfolioId, req));
        assertTrue(ex.getMessage().toLowerCase().contains("quantity exceeds buy limit") || ex.getMessage().toLowerCase().contains("quantity exceeds"));

        verify(orderRepo, never()).insertNewOrder(any());
    }

}
