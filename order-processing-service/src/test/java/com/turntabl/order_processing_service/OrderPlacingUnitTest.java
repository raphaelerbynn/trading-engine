package com.turntabl.order_processing_service;

import com.turntabl.order_processing_service.clients.MallonExchangeClient;
import com.turntabl.order_processing_service.dtos.*;
import com.turntabl.order_processing_service.entities.Order;
import com.turntabl.order_processing_service.entities.OrderSplit;
import com.turntabl.order_processing_service.enums.OrderType;
import com.turntabl.order_processing_service.enums.Sides;
import com.turntabl.order_processing_service.exceptions.BadRequestException;
import com.turntabl.order_processing_service.repositories.OrderProcessingRepository;
import com.turntabl.order_processing_service.services.ExchangeService;
import com.turntabl.order_processing_service.services.OrderProcessingService;
import org.junit.jupiter.api.*;
import org.mockito.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class OrderPlacingUnitTest {

    @Mock
    private OrderProcessingRepository orderRepo;

    @Mock
    private ExchangeService exchangeService;

    private MockedConstruction<MallonExchangeClient> mockedClients;

    @InjectMocks
    private OrderProcessingService service;

    private UUID portfolioId;

    //helper to mock exchange client responses
    private void mockExchangeWith(MarketDataResponse md, ExchangeOrderResponse orderResp) {
        mockedClients.close();
        mockedClients = mockConstruction(MallonExchangeClient.class, (mock, ctx) -> {
            when(mock.getMarketData(anyString()))
                    .thenReturn(md);
            when(mock.sendOrderToExchange(anyString(), any(), any(), any(), any()))
                    .thenReturn(orderResp);
        });
    }

    @BeforeEach
    void setup() {
        MockitoAnnotations.openMocks(this);
        portfolioId = UUID.randomUUID();

        //always return 1 exchange unless overridden
        when(exchangeService.getAllExchangesLink())
                .thenReturn(List.of(
                        new ExchangeUrlResponse(
                                "11111111-1111-1111-1111-111111111111",
                                "http://fake-exchange.com"
                        )
                ));

        //default market data
        MarketDataResponse defaultMd = new MarketDataResponse(
                "AAPL",
                BigDecimal.valueOf(150),
                BigDecimal.valueOf(150),
                BigDecimal.valueOf(500),
                BigDecimal.valueOf(1000),
                BigDecimal.valueOf(5000),
                BigDecimal.valueOf(10000)
        );

        ExchangeOrderResponse defaultOrderResp = new ExchangeOrderResponse(
                UUID.randomUUID().toString(),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                "OPEN",
                List.of()
        );

        mockedClients = mockConstruction(
                MallonExchangeClient.class,
                (mock, ctx) -> {
                    when(mock.getMarketData(anyString())).thenReturn(defaultMd);
                    when(mock.sendOrderToExchange(anyString(), any(), any(), any(), any()))
                            .thenReturn(defaultOrderResp);
                }
        );
    }

    @AfterEach
    void tearDown() {
        mockedClients.close();
    }

    @Test
    void testValidBuyLimitOrderGivenARequestOrderAndItSavesSuccessfully() {
        CreateOrderRequest req = new CreateOrderRequest(
                "AAPL", Sides.BUY, OrderType.LIMIT,
                BigDecimal.valueOf(10),
                BigDecimal.valueOf(150),
                BigDecimal.valueOf(5000),
                BigDecimal.ZERO
        );

        doAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setOrderId(UUID.randomUUID());
            return o;
        }).when(orderRepo).insertNewOrder(any());

        doAnswer(inv -> {
            OrderSplit s = inv.getArgument(0);
            s.setOrderSplitId(UUID.randomUUID());
            return s;
        }).when(orderRepo).insertSplit(any());

        assertDoesNotThrow(() -> service.placeOrder(portfolioId, req));

        verify(orderRepo, times(1)).insertNewOrder(any());
        verify(orderRepo, times(1)).insertSplit(any());
    }

    @Test
    void testLimitOrderGivenMissingPriceShouldThrowException() {
        CreateOrderRequest req = new CreateOrderRequest(
                "AAPL", Sides.BUY, OrderType.LIMIT,
                BigDecimal.valueOf(5),
                null,
                BigDecimal.valueOf(1000),
                BigDecimal.ZERO
        );

        assertThrows(BadRequestException.class, () -> service.placeOrder(portfolioId, req));
    }

    @Test
    void testInsufficientFunds_ShouldThrow() {
        CreateOrderRequest req = new CreateOrderRequest(
                "AAPL", Sides.BUY, OrderType.LIMIT,
                BigDecimal.valueOf(10),
                BigDecimal.valueOf(500),
                BigDecimal.valueOf(200),
                BigDecimal.ZERO
        );

        assertThrows(BadRequestException.class, () -> service.placeOrder(portfolioId, req));
    }

    @Test
    void testValidSellLimitOrderGivenUserHasEnoughHoldingToSellSuccessfully() {
        CreateOrderRequest req = new CreateOrderRequest(
                "AAPL", Sides.SELL, OrderType.LIMIT,
                BigDecimal.valueOf(5),
                BigDecimal.valueOf(100),
                BigDecimal.ZERO,
                BigDecimal.valueOf(10)
        );

        doAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setOrderId(UUID.randomUUID());
            return o;
        }).when(orderRepo).insertNewOrder(any());

        assertDoesNotThrow(() -> service.placeOrder(portfolioId, req));
    }

    @Test
    void testInsufficientHoldingsShouldThrowException() {
        CreateOrderRequest req = new CreateOrderRequest(
                "AAPL", Sides.SELL, OrderType.LIMIT,
                BigDecimal.valueOf(10),
                BigDecimal.valueOf(500),
                BigDecimal.ZERO,
                BigDecimal.valueOf(5)
        );

        assertThrows(BadRequestException.class, () -> service.placeOrder(portfolioId, req));
    }

    @Test
    void testValidMarketOrderGivenNoPrice() {
        CreateOrderRequest req = new CreateOrderRequest(
                "AAPL", Sides.BUY, OrderType.MARKET,
                BigDecimal.valueOf(3),
                null,
                BigDecimal.valueOf(1000),
                BigDecimal.ZERO
        );

        doAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setOrderId(UUID.randomUUID());
            return o;
        }).when(orderRepo).insertNewOrder(any());

        assertDoesNotThrow(() -> service.placeOrder(portfolioId, req));
    }

    @Test
    void testMissingSymbolShouldThrow() {
        CreateOrderRequest req = new CreateOrderRequest(
                "", Sides.BUY, OrderType.LIMIT,
                BigDecimal.valueOf(5),
                BigDecimal.valueOf(100),
                BigDecimal.valueOf(1000),
                BigDecimal.ZERO
        );

        assertThrows(BadRequestException.class, () -> service.placeOrder(portfolioId, req));
    }

    @Test
    void testQuantityZeroShouldThrow() {
        CreateOrderRequest req = new CreateOrderRequest(
                "AAPL", Sides.BUY, OrderType.LIMIT,
                BigDecimal.ZERO,
                BigDecimal.valueOf(100),
                BigDecimal.valueOf(1000),
                BigDecimal.ZERO
        );

        assertThrows(BadRequestException.class, () -> service.placeOrder(portfolioId, req));
    }

    @Test
    void testNegativeQuantityShouldThrow() {
        CreateOrderRequest req = new CreateOrderRequest(
                "AAPL", Sides.BUY, OrderType.LIMIT,
                BigDecimal.valueOf(-5),
                BigDecimal.valueOf(100),
                BigDecimal.valueOf(1000),
                BigDecimal.ZERO
        );

        assertThrows(BadRequestException.class, () -> service.placeOrder(portfolioId, req));
    }

    @Test
    void testBuyLimitReservesFundsAndPersistsNewWithTimestamp() {
        CreateOrderRequest req = new CreateOrderRequest(
                "AAPL", Sides.BUY, OrderType.LIMIT,
                BigDecimal.valueOf(2),
                BigDecimal.valueOf(150),
                BigDecimal.valueOf(1000),
                BigDecimal.ZERO
        );

        doAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setOrderId(UUID.randomUUID());
            o.setCreatedAt(Instant.now());
            o.setStatus("NEW");
            return o;
        }).when(orderRepo).insertNewOrder(any());

        ArgumentCaptor<Order> orderCaptor = ArgumentCaptor.forClass(Order.class);

        doAnswer(inv -> {
            OrderSplit s = inv.getArgument(0);
            s.setOrderSplitId(UUID.randomUUID());
            return s;
        }).when(orderRepo).insertSplit(any());

        assertDoesNotThrow(() -> service.placeOrder(portfolioId, req));

        verify(orderRepo).insertNewOrder(orderCaptor.capture());
        Order saved = orderCaptor.getValue();

        assertEquals(0,
                req.price().multiply(req.quantity())
                        .compareTo(saved.getReservedFunds())
        );
    }

    @Test
    void testMarketBuyUsesMarketPriceToReserveFunds() {
        MarketDataResponse md = new MarketDataResponse(
                "AAPL",
                BigDecimal.valueOf(120),
                BigDecimal.valueOf(121),
                BigDecimal.valueOf(120),
                BigDecimal.valueOf(10),
                BigDecimal.valueOf(1000),
                BigDecimal.valueOf(1000)
        );

        mockExchangeWith(
                md,
                new ExchangeOrderResponse(
                        UUID.randomUUID().toString(),
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        "OPEN",
                        List.of()
                )
        );

        CreateOrderRequest req = new CreateOrderRequest(
                "AAPL", Sides.BUY, OrderType.MARKET,
                BigDecimal.valueOf(3),
                null,
                BigDecimal.valueOf(1000),
                BigDecimal.ZERO
        );

        doAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setOrderId(UUID.randomUUID());
            o.setCreatedAt(Instant.now());
            o.setStatus("NEW");
            return o;
        }).when(orderRepo).insertNewOrder(any());

        ArgumentCaptor<Order> orderCaptor = ArgumentCaptor.forClass(Order.class);

        assertDoesNotThrow(() -> service.placeOrder(portfolioId, req));

        verify(orderRepo).insertNewOrder(orderCaptor.capture());
        Order saved = orderCaptor.getValue();

        BigDecimal expected = md.BID_PRICE().multiply(req.quantity());
        assertEquals(0, expected.compareTo(saved.getReservedFunds()));
    }

    @Test
    void testUnknownSymbolThrowsBadRequest() {
        mockExchangeWith(
                null,
                null
        );

        CreateOrderRequest req = new CreateOrderRequest(
                "UNKNOWN", Sides.BUY, OrderType.LIMIT,
                BigDecimal.valueOf(1),
                BigDecimal.valueOf(10),
                BigDecimal.valueOf(1000),
                BigDecimal.ZERO
        );

        assertThrows(BadRequestException.class, () -> service.placeOrder(portfolioId, req));
    }

    @Test
    void testQuantityExceedsExchangeLimitThrowsBadRequest() {
        MarketDataResponse md = new MarketDataResponse(
                "AAPL",
                BigDecimal.valueOf(100),
                BigDecimal.valueOf(101),
                BigDecimal.valueOf(100),
                BigDecimal.valueOf(10),
                BigDecimal.valueOf(5),
                BigDecimal.valueOf(5)
        );

        mockExchangeWith(
                md,
                new ExchangeOrderResponse(UUID.randomUUID().toString(),
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        "OPEN",
                        List.of()
                )
        );

        CreateOrderRequest req = new CreateOrderRequest(
                "AAPL", Sides.BUY, OrderType.LIMIT,
                BigDecimal.valueOf(10),
                BigDecimal.valueOf(100),
                BigDecimal.valueOf(10000),
                BigDecimal.ZERO
        );

        assertThrows(BadRequestException.class, () -> service.placeOrder(portfolioId, req));
    }

}
