package com.turntabl.order_processing_service.services;

import com.turntabl.order_processing_service.dtos.ApiResponse;
import com.turntabl.order_processing_service.dtos.CreateOrderRequest;
import com.turntabl.order_processing_service.dtos.CreateOrderResponse;
import com.turntabl.order_processing_service.entities.Order;
import com.turntabl.order_processing_service.entities.OrderSplit;
import com.turntabl.order_processing_service.enums.OrderType;
import com.turntabl.order_processing_service.enums.Sides;
import com.turntabl.order_processing_service.exceptions.BadRequestException;
import com.turntabl.order_processing_service.repositories.OrderProcessingRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class OrderProcessingService {

    @Autowired
    OrderProcessingRepository orderProcessingRepository;

    @Transactional
    public ApiResponse<CreateOrderResponse> placeOrder(UUID portfolioId, CreateOrderRequest createOrderRequest) {
        //basic fields validation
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

//        if (side != Sides.BUY && side != Sides.SELL) {
//            throw new BadRequestException("Invalid order side");
//        }
//        if (!type.equals("LIMIT") && !type.equals("MARKET")) {
//            throw new BadRequestException("Invalid order type");
//        }

        BigDecimal qty = createOrderRequest.quantity();
        BigDecimal price = createOrderRequest.price();

        //price validation for limit and market orders
        if (type == OrderType.LIMIT) {
            if (price == null) {
                throw new BadRequestException("Price required for LIMIT orders");
            }
            if (price.compareTo(BigDecimal.ZERO) <= 0) {
                throw new BadRequestException("Price must be positive");
            }
            // TODO: Add market price check against current market data from market data service
        } else {
            price = null;
        }


        //user funds or holdings validation using user service
        //later we get funding from user service, now we are passing it manually
        BigDecimal orderValue = (price == null) ? BigDecimal.ZERO : price.multiply(qty);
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

        //inserting orders to db if all passes
        Order order = new Order(
                portfolioId,
                createOrderRequest.symbol(),
                side,
                type,
                qty,
                price,
                side == Sides.SELL ? qty : BigDecimal.ZERO,        // reservedHoldings
                side == Sides.BUY ? orderValue : BigDecimal.ZERO   // reservedFunds
        );

        // TODO: replace with real product from market data
        order.setExchangeProductId(UUID.randomUUID().toString());

        Order insertedOrder = orderProcessingRepository.insertNewOrder(order);

        OrderSplit split = new OrderSplit();
        split.setOrderId(insertedOrder.getOrderId());
        split.setExchangeId(null); //TODO: Update with real exchange id
        split.setRatio(BigDecimal.ONE);
        split.setQuantity(qty);
        split.setPrice(price);
        split.setStatus("NEW");
        split.setExchangeOrderId(null);

        orderProcessingRepository.insertSplit(split);

        CreateOrderResponse response = new CreateOrderResponse(
                insertedOrder.getOrderId(),
                order.getSymbol(),
                order.getSide(),
                order.getType(),
                order.getQuantity(),
                order.getPrice(),
                order.getStatus(),
                order.getCreatedAt()
        );

        return new ApiResponse<>("Order placed successfully", response);
    }
}
