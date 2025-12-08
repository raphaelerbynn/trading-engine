/*
 * package com.turntabl.order_processing_service.repositories;
 * 
 * import static org.junit.jupiter.api.Assertions.assertEquals;
 * import static org.junit.jupiter.api.Assertions.assertNotNull;
 * 
 * import java.math.BigDecimal;
 * import java.util.UUID;
 * 
 * import org.junit.jupiter.api.BeforeEach;
 * import org.junit.jupiter.api.Test;
 * import org.springframework.beans.factory.annotation.Autowired;
 * import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
 * import org.springframework.jdbc.core.JdbcTemplate;
 * import org.springframework.test.context.jdbc.Sql;
 * 
 * import com.turntabl.order_processing_service.entities.Order;
 * import com.turntabl.order_processing_service.enums.OrderType;
 * import com.turntabl.order_processing_service.enums.Sides;
 * 
 * @JdbcTest
 * 
 * @Sql(scripts = "/schema.sql")
 * class OrderModificationRepositoryTest {
 * 
 * @Autowired
 * private JdbcTemplate jdbcTemplate;
 * 
 * private OrderModificationRepository repository;
 * 
 * @BeforeEach
 * void setUp() {
 * repository = new OrderModificationRepository();
 * repository.jdbcTemplate = jdbcTemplate;
 * }
 * 
 * @Test
 * void testFindOrderById_Success() {
 * UUID orderId = insertTestOrder();
 * 
 * Order order = repository.findOrderById(orderId);
 * 
 * assertNotNull(order);
 * assertEquals(orderId, order.getOrderId());
 * assertEquals("TSLA", order.getSymbol());
 * assertEquals(Sides.SELL, order.getSide());
 * assertEquals(OrderType.LIMIT, order.getType());
 * assertEquals(0, new BigDecimal("50.00").compareTo(order.getQuantity()));
 * assertEquals(0, new BigDecimal("200.00").compareTo(order.getPrice()));
 * }
 * 
 * @Test
 * void testUpdateOrder_PriceAndQuantity() {
 * UUID orderId = insertTestOrder();
 * Order order = repository.findOrderById(orderId);
 * order.setPrice(new BigDecimal("250.00"));
 * order.setQuantity(new BigDecimal("75.00"));
 * 
 * repository.updateOrder(order);
 * 
 * Order updatedOrder = repository.findOrderById(orderId);
 * assertEquals(0, new BigDecimal("250.00").compareTo(updatedOrder.getPrice()));
 * assertEquals(0, new
 * BigDecimal("75.00").compareTo(updatedOrder.getQuantity()));
 * }
 * 
 * @Test
 * void testUpdateOrder_OnlyPrice() {
 * UUID orderId = insertTestOrder();
 * Order order = repository.findOrderById(orderId);
 * BigDecimal originalQuantity = order.getQuantity();
 * order.setPrice(new BigDecimal("180.00"));
 * 
 * repository.updateOrder(order);
 * 
 * Order updatedOrder = repository.findOrderById(orderId);
 * assertEquals(0, new BigDecimal("180.00").compareTo(updatedOrder.getPrice()));
 * assertEquals(0, originalQuantity.compareTo(updatedOrder.getQuantity()));
 * }
 * 
 * @Test
 * void testUpdateOrder_OnlyQuantity() {
 * UUID orderId = insertTestOrder();
 * Order order = repository.findOrderById(orderId);
 * BigDecimal originalPrice = order.getPrice();
 * order.setQuantity(new BigDecimal("100.00"));
 * 
 * repository.updateOrder(order);
 * 
 * Order updatedOrder = repository.findOrderById(orderId);
 * assertEquals(0, originalPrice.compareTo(updatedOrder.getPrice()));
 * assertEquals(0, new
 * BigDecimal("100.00").compareTo(updatedOrder.getQuantity()));
 * }
 * 
 * private UUID insertTestOrder() {
 * String sql = """
 * INSERT INTO order_management.orders (
 * portfolio_id, exchange_product_id, exchange_order_id,
 * side, type, symbol, quantity, price, status,
 * reserved_funds, reserved_holdings
 * ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
 * RETURNING order_id
 * """;
 * return jdbcTemplate.queryForObject(sql, UUID.class,
 * UUID.randomUUID(), "PROD-789", "EXO-789",
 * "SELL", "LIMIT", "TSLA",
 * new BigDecimal("50.00"), new BigDecimal("200.00"), "OPEN",
 * BigDecimal.ZERO, new BigDecimal("50.00"));
 * }
 * }
 */
