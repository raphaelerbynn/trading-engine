package com.turntabl.order_processing_service;


import com.turntabl.order_processing_service.dtos.CreateOrderRequest;
import com.turntabl.order_processing_service.entities.Order;
import com.turntabl.order_processing_service.entities.OrderSplit;
import com.turntabl.order_processing_service.enums.OrderType;
import com.turntabl.order_processing_service.enums.Sides;
import com.turntabl.order_processing_service.exceptions.BadRequestException;
import com.turntabl.order_processing_service.repositories.OrderProcessingRepository;
import com.turntabl.order_processing_service.services.OrderProcessingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

public class OrderPlacingUnitTest {
    @Mock
    private OrderProcessingRepository orderRepo;

    @InjectMocks
    private OrderProcessingService service;

    private UUID portfolioId;

    @BeforeEach
    public void setup() {
        MockitoAnnotations.openMocks(this);
        portfolioId = UUID.randomUUID();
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

}
