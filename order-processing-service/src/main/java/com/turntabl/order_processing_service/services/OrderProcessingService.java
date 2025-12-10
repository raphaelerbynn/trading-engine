package com.turntabl.order_processing_service.services;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.turntabl.order_processing_service.dtos.*;
import com.turntabl.order_processing_service.exceptions.ExternalServiceException;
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
                determineParentStatus(splitStatuses),
                insertedOrder.getCreatedAt()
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

    //check for parentStatus
    private String determineParentStatus(List<String> splitStatuses) {
        boolean allFilled = splitStatuses.stream().allMatch(status -> status.equals("FILLED"));
        if (allFilled) {
            return "FILLED";
        }
        boolean anyOpen = splitStatuses.stream().anyMatch(status -> status.equals("PARTIALLY_FILLED"));
        if (anyOpen) {
            return "PARTIALLY_FILLED";
        }
        boolean allCancelled = splitStatuses.stream().allMatch(status -> status.equals("CANCELLED"));
        if (allCancelled) {
            return "CANCELLED";
        }
        boolean allOpen = splitStatuses.stream().allMatch(status -> status.equals("OPEN"));
        if (allOpen) {
            return "OPEN";
        }
        boolean allFailed = splitStatuses.stream().allMatch(status -> status.equals("FAILED"));
        if (allFailed) {
            return "FAILED";
        }
        return "NEW";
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

}
