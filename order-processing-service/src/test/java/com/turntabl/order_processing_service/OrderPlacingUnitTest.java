package com.turntabl.order_processing_service;

import com.turntabl.order_processing_service.clients.MallonExchangeClient;
import com.turntabl.order_processing_service.dtos.*;
import com.turntabl.order_processing_service.entities.Order;
import com.turntabl.order_processing_service.entities.OrderSplit;
import com.turntabl.order_processing_service.enums.OrderType;
import com.turntabl.order_processing_service.enums.Sides;
import com.turntabl.order_processing_service.exceptions.BadRequestException;
import com.turntabl.order_processing_service.repositories.OrderProcessingRepository;
import com.turntabl.order_processing_service.services.ExchangeOrderIdPublisher;
import com.turntabl.order_processing_service.services.ExchangeService;
import com.turntabl.order_processing_service.services.OrderProcessingService;
import org.junit.jupiter.api.*;
import org.mockito.*;

import java.math.BigDecimal;
import java.math.MathContext;
import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class OrderPlacingUnitTest {

    @Mock
    private OrderProcessingRepository orderRepo;

    @Mock
    private ExchangeService exchangeService;

    @Mock
    private ExchangeOrderIdPublisher exchangeOrderIdPublisher;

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

            // simple SELL-side book for BUY liquidity scoring
            List<OrderBookEntry> book = List.of(
                    new OrderBookEntry("AAPL", BigDecimal.valueOf(50), BigDecimal.valueOf(145), "SELL", "LIMIT"),
                    new OrderBookEntry("AAPL", BigDecimal.valueOf(40), BigDecimal.valueOf(146), "SELL", "LIMIT"),
                    new OrderBookEntry("AAPL", BigDecimal.valueOf(30), BigDecimal.valueOf(147), "SELL", "LIMIT")
            );
            when(mock.getOrderBook(anyString(), any(Sides.class)))
                    .thenReturn(book);

            if (orderResp != null) {
                when(mock.sendOrderToExchange(anyString(), any(), any(), any(), any()))
                        .thenReturn(orderResp);
            }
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

                    // default orderbook for liquidity scoring
                    List<OrderBookEntry> book = List.of(
                            new OrderBookEntry("AAPL", BigDecimal.valueOf(50), BigDecimal.valueOf(145), "SELL", "LIMIT"),
                            new OrderBookEntry("AAPL", BigDecimal.valueOf(40), BigDecimal.valueOf(146), "SELL", "LIMIT"),
                            new OrderBookEntry("AAPL", BigDecimal.valueOf(30), BigDecimal.valueOf(147), "SELL", "LIMIT")
                    );
                    when(mock.getOrderBook(anyString(), any(Sides.class)))
                            .thenReturn(book);

                    when(mock.sendOrderToExchange(anyString(), any(), any(), any(), any()))
                            .thenReturn(defaultOrderResp);
                }
        );

        //mock exchangeOrderIdPublisher method orderIdPublisher to do nothing
        doNothing().when(exchangeOrderIdPublisher).orderIdPublisher(any());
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

        BigDecimal expected = md.ASK_PRICE().multiply(req.quantity());
        System.out.println(expected);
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

    //tests on splitts of orders
    @Test
    void testSplitBuyOrderProportionalToLiquidity() {

        when(exchangeService.getAllExchangesLink()).thenReturn(
                List.of(
                        new ExchangeUrlResponse("11111111-1111-1111-1111-111111111111", "http://ex1"),
                        new ExchangeUrlResponse("22222222-1111-1111-1111-111111111111", "http://ex2")
                )
        );

        MarketDataResponse md1 = new MarketDataResponse("AAPL",
                BigDecimal.valueOf(150),
                BigDecimal.valueOf(140),
                BigDecimal.valueOf(100),
                BigDecimal.valueOf(10),
                BigDecimal.valueOf(1000),
                BigDecimal.valueOf(1000));

        MarketDataResponse md2 = new MarketDataResponse("AAPL",
                BigDecimal.valueOf(150),
                BigDecimal.valueOf(150),
                BigDecimal.valueOf(100),
                BigDecimal.valueOf(20),
                BigDecimal.valueOf(1000),
                BigDecimal.valueOf(1000));

        List<OrderBookEntry> book1 = List.of(
                new OrderBookEntry("AAPL", BigDecimal.valueOf(40), BigDecimal.valueOf(140), "SELL", "LIMIT"),
                new OrderBookEntry("AAPL", BigDecimal.valueOf(30), BigDecimal.valueOf(141), "SELL", "LIMIT"),
                new OrderBookEntry("AAPL", BigDecimal.valueOf(30), BigDecimal.valueOf(142), "SELL", "LIMIT")
        );

        List<OrderBookEntry> book2 = List.of(
                new OrderBookEntry("AAPL", BigDecimal.valueOf(100), BigDecimal.valueOf(150), "SELL", "LIMIT"),
                new OrderBookEntry("AAPL", BigDecimal.valueOf(100), BigDecimal.valueOf(151), "SELL", "LIMIT"),
                new OrderBookEntry("AAPL", BigDecimal.valueOf(100), BigDecimal.valueOf(152), "SELL", "LIMIT")
        );

        ExchangeOrderResponse orderResp = new ExchangeOrderResponse(
                UUID.randomUUID().toString(), BigDecimal.ZERO, BigDecimal.ZERO, "OPEN", List.of());

        mockedClients.close();
        mockedClients = mockConstruction(MallonExchangeClient.class, (mock, ctx) -> {
            if (ctx.arguments().get(0).equals("http://ex1")) {
                when(mock.getMarketData("AAPL")).thenReturn(md1);
                when(mock.getOrderBook("AAPL", Sides.BUY)).thenReturn(book1);
            } else {
                when(mock.getMarketData("AAPL")).thenReturn(md2);
                when(mock.getOrderBook("AAPL", Sides.BUY)).thenReturn(book2);
            }
            when(mock.sendOrderToExchange(any(), any(), any(), any(), any())).thenReturn(orderResp);
        });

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

        CreateOrderRequest req = new CreateOrderRequest(
                "AAPL", Sides.BUY, OrderType.LIMIT,
                BigDecimal.valueOf(80),
                BigDecimal.valueOf(140),
                BigDecimal.valueOf(999999),
                BigDecimal.ZERO
        );

        assertDoesNotThrow(() -> service.placeOrder(portfolioId, req));

        ArgumentCaptor<OrderSplit> captor = ArgumentCaptor.forClass(OrderSplit.class);
        verify(orderRepo, times(2)).insertSplit(captor.capture());

        List<OrderSplit> splits = captor.getAllValues();

        OrderSplit s1 = splits.get(0);
        OrderSplit s2 = splits.get(1);

        assertEquals(60, s1.getQuantity().intValue());
        assertEquals(20, s2.getQuantity().intValue());
    }


    @Test
    void testSplitSellOrderProportionalToLiquidity() {

        when(exchangeService.getAllExchangesLink()).thenReturn(
                List.of(
                        new ExchangeUrlResponse("11111111-1111-1111-1111-111111111111", "http://ex1"),
                        new ExchangeUrlResponse("22222222-1111-1111-1111-111111111111", "http://ex2")
                )
        );

        MarketDataResponse md1 = new MarketDataResponse("AAPL",
                BigDecimal.valueOf(155), // BID (better)
                BigDecimal.valueOf(160),
                BigDecimal.valueOf(100),
                BigDecimal.valueOf(10),
                BigDecimal.valueOf(1000),
                BigDecimal.valueOf(1000));

        MarketDataResponse md2 = new MarketDataResponse("AAPL",
                BigDecimal.valueOf(150), // BID (worse)
                BigDecimal.valueOf(161),
                BigDecimal.valueOf(100),
                BigDecimal.valueOf(20),
                BigDecimal.valueOf(1000),
                BigDecimal.valueOf(1000));

        List<OrderBookEntry> book1 = List.of(
                new OrderBookEntry("AAPL", BigDecimal.valueOf(40), BigDecimal.valueOf(155), "BUY", "LIMIT"),
                new OrderBookEntry("AAPL", BigDecimal.valueOf(30), BigDecimal.valueOf(154), "BUY", "LIMIT"),
                new OrderBookEntry("AAPL", BigDecimal.valueOf(30), BigDecimal.valueOf(153), "BUY", "LIMIT")
        );

        List<OrderBookEntry> book2 = List.of(
                new OrderBookEntry("AAPL", BigDecimal.valueOf(100), BigDecimal.valueOf(150), "BUY", "LIMIT"),
                new OrderBookEntry("AAPL", BigDecimal.valueOf(100), BigDecimal.valueOf(149), "BUY", "LIMIT"),
                new OrderBookEntry("AAPL", BigDecimal.valueOf(100), BigDecimal.valueOf(148), "BUY", "LIMIT")
        );

        ExchangeOrderResponse orderResp = new ExchangeOrderResponse(
                UUID.randomUUID().toString(), BigDecimal.ZERO, BigDecimal.ZERO, "OPEN", List.of());

        mockedClients.close();
        mockedClients = mockConstruction(MallonExchangeClient.class, (mock, ctx) -> {
            if (ctx.arguments().get(0).equals("http://ex1")) {
                when(mock.getMarketData("AAPL")).thenReturn(md1);
                when(mock.getOrderBook("AAPL", Sides.SELL)).thenReturn(book1);
            } else {
                when(mock.getMarketData("AAPL")).thenReturn(md2);
                when(mock.getOrderBook("AAPL", Sides.SELL)).thenReturn(book2);
            }
            when(mock.sendOrderToExchange(any(), any(), any(), any(), any())).thenReturn(orderResp);
        });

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

        CreateOrderRequest req = new CreateOrderRequest(
                "AAPL", Sides.SELL, OrderType.LIMIT,
                BigDecimal.valueOf(80),
                BigDecimal.valueOf(155),
                BigDecimal.ZERO,
                BigDecimal.valueOf(1000)
        );

        assertDoesNotThrow(() -> service.placeOrder(portfolioId, req));

        ArgumentCaptor<OrderSplit> captor = ArgumentCaptor.forClass(OrderSplit.class);
        verify(orderRepo, times(2)).insertSplit(captor.capture());
        List<OrderSplit> splits = captor.getAllValues();

        OrderSplit s1 = splits.get(0);
        OrderSplit s2 = splits.get(1);

        assertEquals(60, s1.getQuantity().intValue());
        assertEquals(20, s2.getQuantity().intValue());
    }


}
