package com.turntabl.order_processing_service.repositories;

import com.turntabl.order_processing_service.entities.Order;
import com.turntabl.order_processing_service.entities.OrderSplit;
import com.turntabl.order_processing_service.enums.OrderType;
import com.turntabl.order_processing_service.enums.Sides;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Repository
public class OrderProcessingRepository {

    Logger logger = LoggerFactory.getLogger(OrderProcessingRepository.class);

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private RowMapper<Order> orderRowMapper = (rs, rowNum) -> {
        Order order = new Order();
        order.setOrderId(UUID.fromString(rs.getString("order_id")));
        order.setPortfolioId(UUID.fromString(rs.getString("portfolio_id")));
        order.setExchangeOrderId(rs.getString("exchange_order_id"));
        order.setSide(Sides.valueOf(rs.getString("side")));
        order.setType(OrderType.valueOf(rs.getString("type")));
        order.setSymbol(rs.getString("symbol"));
        order.setReservedFunds(rs.getBigDecimal("reserved_funds"));
        order.setReservedHoldings(rs.getBigDecimal("reserved_holdings"));
        order.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        order.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());
        return order;
    };

    private RowMapper<OrderSplit> orderSplitRowMapper = (rs, rowNum) -> {
        OrderSplit split = new OrderSplit();
        split.setOrderSplitId(UUID.fromString(rs.getString("order_split_id")));
        split.setOrderId(UUID.fromString(rs.getString("order_id")));
        split.setExchangeId(rs.getString("exchange_id") != null ? UUID.fromString(rs.getString("exchange_id")): null);
        split.setRatio(rs.getBigDecimal("ratio"));
        split.setQuantity(rs.getBigDecimal("quantity"));
        split.setPrice(rs.getBigDecimal("price"));
        split.setStatus(rs.getString("status"));
        split.setExchangeOrderId(rs.getString("exchange_order_id"));
        split.setCumulativeQuantity(rs.getBigDecimal("cumulative_quantity"));
        split.setCumulativePrice(rs.getBigDecimal("cumulative_price"));
        split.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        split.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());
        return split;
    };


    public Order insertNewOrder(Order order) {
        String sql = """
            INSERT INTO order_management.orders (
                portfolio_id,
                exchange_order_id,
                side,
                type,
                symbol,
                reserved_funds,
                reserved_holdings
            ) VALUES (
                ?, ?, ?, ?, ?, ?, ?
            )
            RETURNING order_id, portfolio_id, exchange_order_id, side, type, symbol, reserved_funds, reserved_holdings, created_at, updated_at
        """;
        return jdbcTemplate.queryForObject(
                sql,
                orderRowMapper,
                order.getPortfolioId(),
                order.getExchangeOrderId(),
                order.getSide().toString(),
                order.getType().toString(),
                order.getSymbol(),
                order.getReservedFunds(),
                order.getReservedHoldings()
        );
    }

    public void updateExchangeOrderId(UUID orderSplitId, String exchangeOrderId) {
        String sql = """
            UPDATE order_management.order_splits
            SET exchange_order_id = ?, updated_at = NOW()
            WHERE order_split_id = ?
        """;

        jdbcTemplate.update(sql, exchangeOrderId, orderSplitId);
    }

    public OrderSplit insertSplit(OrderSplit split) {
        String sql = """
            INSERT INTO order_management.order_splits (
                order_id,
                exchange_id,
                ratio,
                quantity,
                price,
                status,
                exchange_order_id,
                cumulative_quantity,
                cumulative_price
            ) VALUES (
                ?, ?, ?, ?, ?, ?, ?, ?, ?
            )
            RETURNING order_split_id, order_id, exchange_id, ratio, quantity, price, status, exchange_order_id, cumulative_quantity, cumulative_price, created_at, updated_at
        """;

        if (split.getCumulativeQuantity() == null) {
            split.setCumulativeQuantity(BigDecimal.ZERO);
        }
        if (split.getCumulativePrice() == null) {
            split.setCumulativePrice(BigDecimal.ZERO);
        }

        System.out.println("Executing SQL: " + split);
        return jdbcTemplate.queryForObject(
                sql,
                orderSplitRowMapper,
                split.getOrderId(),
                split.getExchangeId(),
                split.getRatio(),
                split.getQuantity(),
                split.getPrice(),
                split.getStatus(),
                split.getExchangeOrderId(),
                split.getCumulativeQuantity(),
                split.getCumulativePrice()
        );
    }
}
