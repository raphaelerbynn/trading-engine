package com.turntabl.order_processing_service.services;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.turntabl.order_processing_service.dtos.*;
import com.turntabl.order_processing_service.exceptions.ExternalServiceException;
import com.turntabl.order_processing_service.utils.Helpers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.turntabl.order_processing_service.clients.MallonExchangeClient;
import com.turntabl.order_processing_service.entities.Order;
import com.turntabl.order_processing_service.entities.OrderSplit;
import com.turntabl.order_processing_service.enums.OrderType;
import com.turntabl.order_processing_service.enums.Sides;
import com.turntabl.order_processing_service.exceptions.BadRequestException;
import com.turntabl.order_processing_service.repositories.OrderProcessingRepository;

@Service
public class OrderProcessingService {

    Logger logger = LoggerFactory.getLogger(OrderProcessingService.class);

    @Value("${exchange.private-key}")
    private String apiKey;

    @Autowired
    OrderProcessingRepository orderProcessingRepository;

    @Autowired
    ExchangeService exchangeService;


    private record ExchangeRank(
            String id,
            MarketDataResponse md,
            BigDecimal liquidity,
            BigDecimal score
    ) {}

    @Autowired
    ExchangeOrderIdPublisher exchangeOrderIdPublisher;


    @Transactional
    public ApiResponse<List<CreateOrderResponse>> getOrders() {

        //fetch orders from database
        List<CreateOrderResponse> orders = orderProcessingRepository.getAllOrders();

        return new ApiResponse<>("Order fetched successfully", orders);
    }

    @Transactional
    public ApiResponse<CreateOrderResponse> placeOrder(UUID portfolioId, CreateOrderRequest createOrderRequest) {
        // basic fields validation
        if (createOrderRequest.symbol() == null || createOrderRequest.symbol().isBlank()) {
            throw new BadRequestException("Symbol required");
        }
        if (createOrderRequest.side() == null) {
            throw new BadRequestException("Side required");
        }
        if (createOrderRequest.type() == null) {
            throw new BadRequestException("Type required");
        }
        if (createOrderRequest.quantity() == null || createOrderRequest.quantity().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Quantity must be greater than zero");
        }

        Sides side = createOrderRequest.side();
        OrderType type = createOrderRequest.type();

        // if (side != Sides.BUY && side != Sides.SELL) {
        // throw new BadRequestException("Invalid order side");
        // }
        // if (!type.equals("LIMIT") && !type.equals("MARKET")) {
        // throw new BadRequestException("Invalid order type");
        // }

        BigDecimal qty = createOrderRequest.quantity();
        BigDecimal price = createOrderRequest.price();

        // market data validation and limit checks
//        MarketDataResponse md = exchangeClient.getMarketData(createOrderRequest.symbol());

        //fetch all exchanges
        List<ExchangeUrlResponse> exchangeUrls = exchangeService.getAllExchangesLink();

        Map<String, MallonExchangeClient> exchangeClients = exchangeUrls.stream()
                        .collect(Collectors.toMap(
                                ExchangeUrlResponse::id,
                                ex -> new MallonExchangeClient(ex.url(), this.apiKey)
                        ));

        Map<String, MarketDataResponse> mdMap = new LinkedHashMap<>();
        //get liquidity from all exchanges
        Map<String, BigDecimal> liquidityMap = new HashMap<>();

        //fetch market data from all exchanges
        exchangeClients.forEach((id, client) -> {
            MarketDataResponse md = client.getMarketData(createOrderRequest.symbol());
            if (md != null) {
                mdMap.put(id, md);
            }

            List<OrderBookEntry> book = client.getOrderBook(createOrderRequest.symbol(), side);
            liquidityMap.put(id, computeLiquidity(book, side));
        });


        if (mdMap.isEmpty()) {
            throw new BadRequestException("Unable to fetch market data for symbol");
        }

        List<ExchangeRank> ranked = rankExchanges(mdMap, liquidityMap, side);

        if (ranked.isEmpty()) {
            throw new BadRequestException("No tradable liquidity found");
        }

        //choose the best market data based on BUY or SELL
        MarketDataResponse md = ranked.getFirst().md;

        logger.info("Best market price used for the order - {}", md);

        // price validation for limit and market orders
        if (type == OrderType.LIMIT) {
            if (price == null) {
                throw new BadRequestException("Price required for LIMIT orders");
            }
            if (price.compareTo(BigDecimal.ZERO) <= 0) {
                throw new BadRequestException("Price must be positive");
            }
        } else {
            price = (side == Sides.BUY) ? md.ASK_PRICE() : md.BID_PRICE();
        }


        // user funds or holdings validation using user service
        // TODO: later we get funding from user service, now we are passing it manually
        BigDecimal orderValue = price.multiply(qty);
        logger.info("Order value calculated: {}, quantity: {}, price: {}", orderValue, qty, price);
        if (side == Sides.BUY) {
            if (createOrderRequest.userBalance() == null) {
                throw new BadRequestException("User balance not provided");
            }
            if (createOrderRequest.userBalance().compareTo(orderValue) < 0) {
                throw new BadRequestException("Insufficient funds");
            }
        } else {
            if (createOrderRequest.assetHolding().compareTo(qty) < 0) {
                throw new BadRequestException("Insufficient holdings");
            }
        }

        //create order object
        Order order = new Order(
                portfolioId,
                createOrderRequest.symbol(),
                side,
                type,
                qty,
                price,
                side == Sides.SELL ? qty : BigDecimal.ZERO, // reservedHoldings
                side == Sides.BUY ? orderValue : BigDecimal.ZERO // reservedFunds
        );
        Order insertedOrder = orderProcessingRepository.insertNewOrder(order);

        //splitting of order across exchanges by score
        List<OrderSplit> splits = buildSplits(
                ranked,
                side,
                price,
                qty
        );

         //get split statuses
        List<String> splitStatuses = new ArrayList<>();
        BigDecimal totalCumulativeQty = BigDecimal.ZERO;
        BigDecimal totalCumulativePrice = BigDecimal.ZERO;

        //execute each split
        for (OrderSplit split : splits) {
            MallonExchangeClient client = exchangeClients.get(split.getExchangeId().toString());
            if (client == null) {
                throw new ExternalServiceException("Exchange client not found for exchange id: " + split.getExchangeId());
            }
            //send order to exchange
            ExchangeOrderResponse exchangeResponse = client.sendOrderToExchange(
                    order.getSymbol(),
                    order.getSide(),
                    order.getType(),
                    split.getQuantity(),
                    split.getPrice()
            );
            logger.info("Exchange response for split: {}", exchangeResponse.toString());
            split.setOrderId(insertedOrder.getOrderId());
            split.setCumulativePrice(exchangeResponse.cumulativePrice());
            split.setCumulativeQuantity(exchangeResponse.cumulativeQuantity());
            split.setStatus(exchangeResponse.status());
            split.setExchangeOrderId(exchangeResponse.exchangeOrderId());

            totalCumulativePrice = totalCumulativePrice.add(exchangeResponse.cumulativePrice());
            totalCumulativeQty = totalCumulativeQty.add(exchangeResponse.cumulativeQuantity());

            exchangeOrderIdPublisher.orderIdPublisher(exchangeResponse.exchangeOrderId());


            //trach status
            splitStatuses.add(split.getStatus());

            orderProcessingRepository.insertSplit(split);

            //save executions
            if (exchangeResponse.executions() != null) {
                for (ExecutionFromExchange exec : exchangeResponse.executions()) {
                    orderProcessingRepository.insertExecution(exec, exchangeResponse.exchangeOrderId());
                }
            }
        }


        CreateOrderResponse response = new CreateOrderResponse(
                insertedOrder.getOrderId(),
                insertedOrder.getPortfolioId(),
                order.getSymbol(),
                order.getSide(),
                order.getType(),
                order.getQuantity(),
                order.getPrice(),
                totalCumulativeQty,
                totalCumulativePrice,
                Helpers.determineParentStatus(splitStatuses),
                insertedOrder.getCreatedAt(),
                splits
        );

        return new ApiResponse<>("Order placed successfully", response);
    }

    private List<ExchangeRank> rankExchanges(
            Map<String, MarketDataResponse> mdMap,
            Map<String, BigDecimal> liqMap,
            Sides side
    ) {
        //get price range
        List<BigDecimal> prices = mdMap.values().stream()
                .map(md -> (side == Sides.BUY) ? md.ASK_PRICE() : md.BID_PRICE())
                .filter(p -> p.compareTo(BigDecimal.ZERO) > 0)
                .toList();

        if (prices.isEmpty()) {
            return List.of();
        }

        logger.info("Liquidity Map: {}", liqMap);

        List<ExchangeRank> ranks = new ArrayList<>();

        for (String id : mdMap.keySet()) {
            MarketDataResponse md = mdMap.get(id);
            BigDecimal liq = liqMap.getOrDefault(id, BigDecimal.ZERO);

            ranks.add(new ExchangeRank(id, md, liq, liq));
        }

        ranks.sort((a, b) -> b.score.compareTo(a.score));
        return ranks;
    }


    private BigDecimal computeLiquidity(List<OrderBookEntry> book, Sides side) {
        logger.info("Computing liquidity for side {}: {}", side, book);
        if (book == null || book.isEmpty()) {
            return BigDecimal.ZERO;
        }

        Stream<OrderBookEntry> bookEntryStream = book.stream();
        if (side == Sides.BUY)
            bookEntryStream = bookEntryStream.sorted(Comparator.comparing(OrderBookEntry::price)); //cheapest sellers
        else
            bookEntryStream = bookEntryStream.sorted(Comparator.comparing(OrderBookEntry::price).reversed()); //highest buyers

        return bookEntryStream
                .limit(6)
                .map(OrderBookEntry::quantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }


    //splitting of the orders across exchanges
    private List<OrderSplit> buildSplits(
            List<ExchangeRank> ranked,
            Sides side,
            BigDecimal price,
            BigDecimal totalQuantity
    ) {
        List<OrderSplit> splits = new ArrayList<>();
        BigDecimal totalScore = ranked.stream()
                .map(r -> r.score)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal allocatedQuantity = BigDecimal.ZERO;

        logger.info("Score breakdown per exchange: {}", ranked);

        BigDecimal combinedLimit = ranked.stream()
                .map(r -> (side == Sides.BUY ? r.md.BUY_LIMIT() : r.md.SELL_LIMIT()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (combinedLimit.compareTo(totalQuantity) < 0) {
            throw new BadRequestException("Quantity exceeds all exchange limits");
        }

        logger.info("Total score: {}, Total quantity: {}", totalScore, totalQuantity);


        for (ExchangeRank rank : ranked) {

            BigDecimal splitPart;
            //check if total is 0, split equally
            if (totalScore.compareTo(BigDecimal.ZERO) == 0) {
                splitPart = totalQuantity.divide(BigDecimal.valueOf(ranked.size()), 6, RoundingMode.HALF_UP);
            } else {
                splitPart = totalQuantity.multiply(rank.score).divide(totalScore, 6, RoundingMode.HALF_UP);
            }
            splitPart = splitPart.setScale(0, RoundingMode.HALF_UP);

            BigDecimal limit = (side == Sides.BUY) ? rank.md.BUY_LIMIT() : rank.md.SELL_LIMIT();

            splitPart = splitPart.min(limit);

            if (splitPart.compareTo(BigDecimal.ZERO) > 0) {
                OrderSplit s = new OrderSplit();
                s.setExchangeId(UUID.fromString(rank.id));
                s.setPrice(price);
                s.setQuantity(splitPart);
                s.setRatio(splitPart.divide(totalQuantity, 2, RoundingMode.HALF_UP));
                s.setStatus("NEW");

                splits.add(s);
                allocatedQuantity = allocatedQuantity.add(splitPart);
            }
        }

        //fix rounding leftovers
        BigDecimal remainder = totalQuantity.subtract(allocatedQuantity);
        if (remainder.compareTo(BigDecimal.ZERO) > 0 && !splits.isEmpty()) {
            splits.getFirst().setQuantity(
                    splits.getFirst().getQuantity().add(remainder)
            );
        }

        logger.info("Order splits created: {}", splits);

        return splits;
    }

    //function to get order executions and update database with status
    public void computeAndUpdateOrderStatus(OrderbookListenerResponse orderUpdate) {
        if (orderUpdate.cumulativeQuantity().equals(BigDecimal.ZERO)) {
            logger.info("No executions in the order update: {}", orderUpdate);
            return;
        }
        //check if that execution is saved
        ExecutionResponse executionResponse = orderProcessingRepository.getExecutionByOrderIdAndTimestamp(
                orderUpdate.exechangeOrderId(),
                orderUpdate.timestamp()
        );
        if (executionResponse != null) {
            logger.info("Execution already processed: {}", executionResponse);
            return;
        }

        //save execution to database
        orderProcessingRepository.insertExecution(
                new ExecutionFromExchange(
                        orderUpdate.timestamp(),
                        orderUpdate.cumulativePrice(),
                        orderUpdate.cumulativeQuantity()
                ),
                orderUpdate.exechangeOrderId()
        );

        //fetch split orders and calculate cumulatives
            //get split by exchange order id
        OrderSplit split = orderProcessingRepository.findOrderSplitByExchangeOrderId(orderUpdate.exechangeOrderId());
        if (split == null) {
            logger.error("Order split not found for exchange order id: {}", orderUpdate.exechangeOrderId());
            return;
        }
            //get executions for the exchange order id saved
        List<ExecutionResponse> executions = orderProcessingRepository.getExecutionsByExchangeOrderId(
                orderUpdate.exechangeOrderId()
        );
        logger.info("Executions fetched for exchange order id {}: {}", orderUpdate.exechangeOrderId(), executions);
            //sum execution quantities and prices
        BigDecimal cumulativeQty = executions.stream()
                .map(ExecutionResponse::quantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal cumulativePrice = executions.stream()
                .map(ExecutionResponse::price)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        //update split order status and cumulatives
        split.setCumulativeQuantity(cumulativeQty);
        split.setCumulativePrice(cumulativePrice);
        if (cumulativeQty.compareTo(split.getQuantity()) >= 0) {
            split.setStatus("FILLED");
        } else {
            split.setStatus("PARTIALLY_FILLED");
        }
        orderProcessingRepository.updateOrderSplit(split);
    }

    //function to refresh orders when service restarts
    public void refreshOrdersOnStartup() {
        logger.info("Running startup order sync...");

        List<OrderSplit> orders = orderProcessingRepository.getAllOrderSplits();
        logger.info("Order size to refresh: {}", orders.size());

        orders.forEach(order -> {
            if (order.getStatus().equals("FILLED") ||
                    order.getStatus().equals("CANCELLED") ||
                    order.getStatus().equals("FAILED")) {
                return;
            }

            int retries = 5;
            int delay = 3000;

            for (int i = 1; i <= retries; i++) {
                try {
                    logger.info("Fetching order details from exchange id {} for order {}", order.getExchangeId(), order.getOrderId());
                    MallonExchangeClient client;
                    if (order.getExchangeId() == null) {
                        client = new MallonExchangeClient("https://exchange.matraining.com", this.apiKey);
                    } else {
                        ExchangeResponse exchange = exchangeService.findExchangeById(order.getExchangeId().toString());
                        client = new MallonExchangeClient(exchange.url(), this.apiKey);
                    }

                    ExchangeOrderDetailsResponse details = client.getOrderDetails(order.getExchangeOrderId());
                    logger.info("Order details fetched from exchange: {}", details);

                    //update local order
                    order.setCumulativeQuantity(details.cumulativeQuantity());
                    order.setCumulativePrice(
                            details.cumulativePrice() == null ? BigDecimal.ZERO : details.cumulativePrice()
                    );

                    if (details.cumulativeQuantity().compareTo(order.getQuantity()) >= 0) {
                        order.setStatus("FILLED");
                    } else if (details.cumulativeQuantity().compareTo(BigDecimal.ZERO) > 0) {
                        order.setStatus("PARTIALLY_FILLED");
                    } else {
                        order.setStatus("OPEN");
                    }

                    orderProcessingRepository.updateOrderSplit(order);
                    logger.info("Successfully refreshed order {}", order.getOrderId());
                    break;

                } catch (RuntimeException e) {
                    logger.warn("Attempt {}/{} failed for order {}: {}",
                            i, retries, order.getOrderId(), e.getMessage());

                    if (i == retries) {
                        logger.error("Giving up on order {} after {} attempts", order.getOrderId(), retries);
                        break;
                    }

                    try {
                        Thread.sleep(delay);
                    } catch (InterruptedException ignored) {}
                }
            }
        });

        logger.info("Startup order sync completed.");
    }

}
