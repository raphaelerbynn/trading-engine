package com.turntabl.order_processing_service.repositories;

import com.turntabl.order_processing_service.dtos.CreateOrderResponse;
import com.turntabl.order_processing_service.dtos.ExecutionFromExchange;
import com.turntabl.order_processing_service.dtos.ExecutionResponse;
import com.turntabl.order_processing_service.entities.Order;
import com.turntabl.order_processing_service.entities.OrderSplit;
import com.turntabl.order_processing_service.enums.OrderType;
import com.turntabl.order_processing_service.enums.Sides;
import com.turntabl.order_processing_service.utils.Helpers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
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
        order.setCreatedAt(rs.getTimestamp("created_at").toInstant());
        order.setUpdatedAt(rs.getTimestamp("updated_at").toInstant());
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
        split.setCreatedAt(rs.getTimestamp("created_at").toInstant());
        split.setUpdatedAt(rs.getTimestamp("updated_at").toInstant());
        return split;
    };

    private RowMapper<ExecutionResponse> executionRowMapper = (rs, rowNum) -> {
        return new ExecutionResponse(
                UUID.fromString(rs.getString("execution_id")),
                UUID.fromString(rs.getString("exchange_order_id")),
                rs.getTimestamp("timestamp").toInstant().toString(),
                rs.getBigDecimal("price"),
                rs.getBigDecimal("quantity")
        );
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

    public ExecutionResponse insertExecution(ExecutionFromExchange execution, String executionOrderId) {
        String sql = """
            INSERT INTO order_management.order_executions (
                exchange_order_id,
                timestamp,
                price,
                quantity
            ) VALUES (
                ?, CAST(? AS TIMESTAMP), ?, ?
            )
            RETURNING execution_id, exchange_order_id, timestamp, price, quantity
        """;

        String formatted = execution.timestamp().replace("T", " ");
        return jdbcTemplate.queryForObject(
                sql,
                executionRowMapper,
                executionOrderId,
                formatted,
                execution.price(),
                execution.quantity()
        );
    }

    public ExecutionResponse getExecutionByOrderIdAndTimestamp(String exchangeOrderId, String timestamp) {
        try {
            String formatted = timestamp.replace("T", " ");

            String sql = """
            SELECT
                execution_id, exchange_order_id, timestamp, price, quantity
                FROM order_management.order_executions
                WHERE exchange_order_id = ? AND timestamp = CAST(? AS TIMESTAMP)
            """;

            return jdbcTemplate.queryForObject(
                    sql,
                    executionRowMapper,
                    exchangeOrderId, formatted
            );
        }
        catch (EmptyResultDataAccessException e) {
            logger.info("No execution found for exchangeOrderId={} at timestamp={}", exchangeOrderId, timestamp);
            return null;
        }
    }


    public OrderSplit findOrderSplitByExchangeOrderId(String exchangeOrderId) {
        try {
            String sql = """
                        SELECT order_split_id, order_id, exchange_id, ratio, quantity, price, status, exchange_order_id, cumulative_quantity, cumulative_price, created_at, updated_at
                        FROM order_management.order_splits
                        WHERE exchange_order_id = ?
                    """;

            return jdbcTemplate.queryForObject(
                    sql,
                    orderSplitRowMapper,
                    exchangeOrderId
            );
        }
        catch (EmptyResultDataAccessException e) {
            logger.info("No order split found for exchangeOrderId={}", exchangeOrderId);
            return null;
        }
    }

    public List<ExecutionResponse> getExecutionsByExchangeOrderId(String exchangeOrderId) {
        String sql = """
            SELECT execution_id, exchange_order_id, timestamp, price, quantity
            FROM order_management.order_executions
            WHERE exchange_order_id = ?
        """;

        return jdbcTemplate.query(
                sql,
                executionRowMapper,
                exchangeOrderId
        );
    }

    public void updateOrderSplit(OrderSplit split) {
        String sql = """
            UPDATE order_management.order_splits
            SET status = ?, cumulative_quantity = ?, cumulative_price = ?, updated_at = NOW()
            WHERE order_split_id = ?
        """;

        jdbcTemplate.update(
                sql,
                split.getStatus(),
                split.getCumulativeQuantity(),
                split.getCumulativePrice(),
                split.getOrderSplitId()
        );
    }

    public List<OrderSplit> getSplitsForOrder(UUID orderId) {
        String sql = """
            SELECT order_split_id, order_id, exchange_id, ratio, quantity, price, status, exchange_order_id, cumulative_quantity, cumulative_price, created_at, updated_at
            FROM order_management.order_splits
            WHERE order_id = ?
        """;

        return jdbcTemplate.query(
                sql,
                orderSplitRowMapper,
                orderId
        );

    }

    public List<CreateOrderResponse> getAllOrders() {

        String sql = """
        SELECT
            o.order_id,
            o.portfolio_id,
            o.symbol,
            o.side,
            o.type,
            SUM(os.quantity) AS quantity,
            AVG(os.price) AS price,
            SUM(os.cumulative_quantity) AS cumulative_quantity,
            SUM(os.cumulative_price) AS cumulative_price,
            o.created_at
        FROM order_management.orders o
        JOIN order_management.order_splits os ON o.order_id = os.order_id
        GROUP BY
            o.order_id, o.portfolio_id, o.symbol, o.side, o.type, o.created_at
        ORDER BY
            o.created_at DESC
    """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {

            UUID orderId = UUID.fromString(rs.getString("order_id"));

            List<OrderSplit> splits = getSplitsForOrder(orderId);
            List<String> getStatuses = splits.stream()
                    .map(OrderSplit::getStatus)
                    .toList();

            return new CreateOrderResponse(
                    orderId,
                    UUID.fromString(rs.getString("portfolio_id")),
                    rs.getString("symbol"),
                    Sides.valueOf(rs.getString("side")),
                    OrderType.valueOf(rs.getString("type")),
                    rs.getBigDecimal("quantity"),
                    rs.getBigDecimal("price"),
                    rs.getBigDecimal("cumulative_quantity"),
                    rs.getBigDecimal("cumulative_price"),
                    Helpers.determineParentStatus(getStatuses),
                    rs.getTimestamp("created_at").toInstant(),
                    splits
            );
        });
    }


    public List<OrderSplit> getAllOrderSplits() {
        String sql = """
            SELECT order_split_id, order_id, exchange_id, ratio, quantity, price, status, exchange_order_id, cumulative_quantity, cumulative_price, created_at, updated_at
            FROM order_management.order_splits
        """;

        return jdbcTemplate.query(
                sql,
                orderSplitRowMapper
        );
    }
}
