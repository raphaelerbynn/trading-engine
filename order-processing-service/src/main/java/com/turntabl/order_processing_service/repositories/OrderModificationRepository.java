package com.turntabl.order_processing_service.repositories;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.turntabl.order_processing_service.entities.Order;
import com.turntabl.order_processing_service.entities.OrderSplit;
import com.turntabl.order_processing_service.enums.OrderType;
import com.turntabl.order_processing_service.enums.Sides;
import com.turntabl.order_processing_service.exceptions.OrderNotFoundException;

@Repository
public class OrderModificationRepository {

    @Autowired
    public JdbcTemplate jdbcTemplate;

    public OrderSplit findOrderSplitById(UUID orderId) {
        try {
            String sql = "SELECT * FROM order_management.order_splits WHERE exchange_order_id = ?";
            return jdbcTemplate.queryForObject(sql, (rs, rowNum) -> {
                OrderSplit orderSplit = new OrderSplit();
                orderSplit.setOrderSplitId(UUID.fromString(rs.getString("order_split_id")));
                orderSplit.setOrderId(UUID.fromString(rs.getString("order_id")));
                orderSplit.setExchangeId(UUID.fromString(rs.getString("exchange_id")));
                orderSplit.setRatio(rs.getBigDecimal("ratio"));
                orderSplit.setQuantity(rs.getBigDecimal("quantity"));
                orderSplit.setPrice(rs.getBigDecimal("price"));
                orderSplit.setStatus(rs.getString("status"));
                orderSplit.setExchangeOrderId(rs.getString("exchange_order_id"));
                orderSplit.setCumulativeQuantity(rs.getBigDecimal("cumulative_quantity"));
                orderSplit.setCumulativePrice(rs.getBigDecimal("cumulative_price"));
                orderSplit.setCreatedAt(rs.getTimestamp("created_at").toInstant());
                orderSplit.setUpdatedAt(rs.getTimestamp("updated_at").toInstant());
                return orderSplit;
            }, orderId.toString());
        } catch (EmptyResultDataAccessException exception) {
            throw new OrderNotFoundException(String.format("Order (%s) not found", orderId.toString()));
        }
    }

    public Order findOrderById(UUID orderId) {
        try {
            String sql = "SELECT * FROM order_management.orders WHERE exchange_order_id = ?";
            return jdbcTemplate.queryForObject(sql, (rs, rowNum) -> {
                Order order = new Order();
                order.setOrderId(UUID.fromString(rs.getString("order_id")));
                order.setPortfolioId(UUID.fromString(rs.getString("portfolio_id")));
                order.setExchangeOrderId(rs.getString("exchange_order_id"));
                order.setSide(Sides.valueOf(rs.getString("side")));
                order.setType(OrderType.valueOf(rs.getString("type")));
                order.setSymbol((rs.getString("symbol")));
                order.setReservedFunds(rs.getBigDecimal("reserved_funds"));
                order.setReservedHoldings(rs.getBigDecimal("reserved_holdings"));
                order.setCreatedAt(rs.getTimestamp("created_at").toInstant());
                order.setUpdatedAt(rs.getTimestamp("updated_at").toInstant());
                return order;
            }, orderId.toString());
        } catch (EmptyResultDataAccessException exception) {
            throw new OrderNotFoundException(String.format("Order (%s) not found", orderId.toString()));
        }
    }

    public void updateOrderSplit(OrderSplit orderSplit) {
        String sql = "UPDATE order_management.order_splits SET price = ?, quantity = ?, updated_at = NOW() WHERE exchange_order_id = ?";
        jdbcTemplate.update(sql, orderSplit.getPrice(), orderSplit.getQuantity(), orderSplit.getOrderId().toString());
    }
}
