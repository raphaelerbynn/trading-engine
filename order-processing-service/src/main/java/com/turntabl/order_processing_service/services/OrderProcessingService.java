package com.turntabl.order_processing_service.services;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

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

        //fetch market data from all exchanges
        exchangeClients.forEach((id, client) -> {
                MarketDataResponse data = client.getMarketData(createOrderRequest.symbol());
                if (data != null) {
                    mdMap.put(id, data);
                }
        });

        List<Map.Entry<String, MarketDataResponse>> sortedMdByBestPrice =
                mdMap.entrySet().stream()
                        .filter(entry -> {
                            MarketDataResponse md = entry.getValue();
                            if (side == Sides.BUY) {
                                return md.ASK_PRICE().compareTo(BigDecimal.ZERO) > 0;
                            }
                            return md.BID_PRICE().compareTo(BigDecimal.ZERO) > 0;
                        })
                        .sorted((e1, e2) -> {
                            MarketDataResponse md1 = e1.getValue();
                            MarketDataResponse md2 = e2.getValue();

                            if (side == Sides.BUY) {
                                return md1.ASK_PRICE().compareTo(md2.ASK_PRICE());
                            }
                            return md2.BID_PRICE().compareTo(md1.BID_PRICE());
                        })
                        .toList();


        if (mdMap.isEmpty()) {
            throw new BadRequestException("Unable to fetch market data for symbol");
        }

        //choose the best market data based on BUY or SELL
        MarketDataResponse md = sortedMdByBestPrice.getFirst().getValue();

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
            price = null;
        }


        // user funds or holdings validation using user service
        // TODO: later we get funding from user service, now we are passing it manually
        BigDecimal orderValue = (price == null) ? md.BID_PRICE().multiply(qty) : price.multiply(qty);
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

        //splitting of order across exchanges
        List<OrderSplit> splits = buildSplits(
                side,
                price,
                sortedMdByBestPrice,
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
        return "NEW";
    }

    //splitting of the orders across exchanges
    private List<OrderSplit> buildSplits(
            Sides side,
            BigDecimal price,
            List<Map.Entry<String, MarketDataResponse>> marketDataList,
            BigDecimal totalQuantity
    ) {
        List<OrderSplit> splits = new ArrayList<>();
        BigDecimal remainingQty = totalQuantity;

        for (Map.Entry<String, MarketDataResponse> entry : marketDataList) {

            MarketDataResponse md = entry.getValue();
            String exchangeId = entry.getKey();

            logger.info(md.toString());

            if (remainingQty.compareTo(BigDecimal.ZERO) <= 0) {
                break;
            }

            // validate qty
            BigDecimal limit = side == Sides.BUY ? md.BUY_LIMIT() : md.SELL_LIMIT();
            BigDecimal allocatedQty = remainingQty.min(limit);

            if (allocatedQty.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }

            OrderSplit split = new OrderSplit();
            split.setExchangeId(UUID.fromString(exchangeId));
            split.setRatio(allocatedQty.divide(totalQuantity, 2, RoundingMode.HALF_UP));
            split.setQuantity(allocatedQty);
            split.setPrice(price);
            split.setStatus("NEW");

            splits.add(split);

            remainingQty = remainingQty.subtract(allocatedQty);
        }

        if (remainingQty.compareTo(BigDecimal.ZERO) > 0) {
            throw new BadRequestException("Quantity exceeds all exchange limits");
        }

        logger.info("Order splits created: {}", splits);

        return splits;
    }

}
