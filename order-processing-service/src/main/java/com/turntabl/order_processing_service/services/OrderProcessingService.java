package com.turntabl.order_processing_service.services;

import java.math.BigDecimal;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.turntabl.order_processing_service.clients.MallonExchangeClient;
import com.turntabl.order_processing_service.dtos.*;
import com.turntabl.order_processing_service.entities.Order;
import com.turntabl.order_processing_service.entities.OrderSplit;
import com.turntabl.order_processing_service.enums.OrderType;
import com.turntabl.order_processing_service.enums.Sides;
import com.turntabl.order_processing_service.exceptions.BadRequestException;
import com.turntabl.order_processing_service.repositories.OrderProcessingRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class OrderProcessingService {

    Logger logger = LoggerFactory.getLogger(OrderProcessingService.class);

    @Autowired
    OrderProcessingRepository orderProcessingRepository;

    @Autowired
    MallonExchangeClient exchangeClient;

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

        //market data validation and limit checks
        MarketDataResponse md = exchangeClient.getMarketData(createOrderRequest.symbol());
        if (md == null) {
            throw new BadRequestException("Unable to fetch market data for symbol");
        }
        logger.info(md.toString());

        //validate qty
        if (side == Sides.BUY && qty.compareTo(md.BUY_LIMIT()) > 0) {
            throw new BadRequestException("Quantity exceeds buy limit");
        }
        if (side == Sides.SELL && qty.compareTo(md.SELL_LIMIT()) > 0) {
            throw new BadRequestException("Quantity exceeds sell limit");
        }


        //market data validation and limit checks
        MarketDataResponse md = exchangeClient.getMarketData(createOrderRequest.symbol());
        if (md == null) {
            throw new BadRequestException("Unable to fetch market data for symbol");
        }
        logger.info(md.toString());

        //validate qty
        if (side == Sides.BUY && qty.compareTo(md.BUY_LIMIT()) > 0) {
            throw new BadRequestException("Quantity exceeds buy limit");
        }
        if (side == Sides.SELL && qty.compareTo(md.SELL_LIMIT()) > 0) {
            throw new BadRequestException("Quantity exceeds sell limit");
        }


        // price validation for limit and market orders
        if (type == OrderType.LIMIT) {
            if (price == null) {
                throw new BadRequestException("Price required for LIMIT orders");
            }
            if (price.compareTo(BigDecimal.ZERO) <= 0) {
                throw new BadRequestException("Price must be positive");
            }

            BigDecimal last = md.LAST_TRADED_PRICE();
            BigDecimal shift = md.MAX_PRICE_SHIFT();

            // last traded 0 means no trades yet so we allow any price <= shift
            if (last.compareTo(BigDecimal.ZERO) == 0) {
                if (price.compareTo(shift) > 0) {
                    throw new BadRequestException("Price exceeds allowed max price shift");
                }
            } else {
                // if last price is not 0, we check the difference from last traded price
                BigDecimal diff = price.subtract(last).abs();
                if (diff.compareTo(shift) > 0) {
                    throw new BadRequestException("Price exceeds allowed max price shift away from last traded price");
                }
            }
        } else {
            price = null;
        }


        //user funds or holdings validation using user service
        //later we get funding from user service, now we are passing it manually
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

        // inserting orders to db if all passes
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

        //send order to exchange
        ExchangeOrderResponse exchangeResponse =
                exchangeClient.sendOrderToExchange(
                        order.getSymbol(),
                        order.getSide(),
                        order.getType(),
                        qty,
                        price
                );
        logger.info(exchangeResponse.toString());
        order.setExchangeOrderId(exchangeResponse.exchangeOrderId());

        Order insertedOrder = orderProcessingRepository.insertNewOrder(order);
        OrderSplit split = new OrderSplit();
        split.setOrderId(insertedOrder.getOrderId());
        split.setExchangeId(null); // TODO: Update with real exchange id
        split.setRatio(BigDecimal.ONE);
        split.setQuantity(qty);
        split.setPrice(price);
        split.setCumulativePrice(exchangeResponse.cumulativePrice());
        split.setCumulativeQuantity(exchangeResponse.cumulativeQuantity());
        split.setStatus(exchangeResponse.status());
        split.setExchangeOrderId(exchangeResponse.exchangeOrderId());

        orderProcessingRepository.insertSplit(split);

        CreateOrderResponse response = new CreateOrderResponse(
                insertedOrder.getOrderId(),
                insertedOrder.getPortfolioId(),
                exchangeResponse.exchangeOrderId(),
                order.getSymbol(),
                order.getSide(),
                order.getType(),
                order.getQuantity(),
                order.getPrice(),
                exchangeResponse.status(),
                insertedOrder.getCreatedAt()
        );

        return new ApiResponse<>("Order placed successfully", response);
    }
}
