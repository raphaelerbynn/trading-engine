/*
 * package com.turntabl.order_processing_service.repositories;
 * 
 * import static org.junit.jupiter.api.Assertions.assertEquals;
 * import static org.junit.jupiter.api.Assertions.assertNotNull;
 * import static org.junit.jupiter.api.Assertions.assertThrows;
 * import static org.junit.jupiter.api.Assertions.assertTrue;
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
 * import com.turntabl.order_processing_service.repositories.
 * OrderCancellationRepository;
 * 
 * @JdbcTest
 * 
 * @Sql(scripts = "/schema.sql")
 * class OrderCancellationRepositoryTest {
 * 
 * @Autowired
 * private JdbcTemplate jdbcTemplate;
 * 
 * private OrderCancellationRepository repository;
 * 
 * @BeforeEach
 * void setUp() {
 * repository = new OrderCancellationRepository();
 * repository.jdbcTemplate = jdbcTemplate;
 * }
 * 
 * @Test
 * void testFindOrderById_Success() {
 * UUID orderId = insertTestOrder("OPEN");
 * 
 * Order order = repository.findOrderById(orderId);
 * 
 * assertNotNull(order);
 * assertEquals(orderId, order.getOrderId());
 * assertEquals("AAPL", order.getSymbol());
 * assertEquals(Sides.BUY, order.getSide());
 * assertEquals(OrderType.LIMIT, order.getType());
 * assertEquals("OPEN", order.getStatus());
 * assertEquals(0, new BigDecimal("100.00").compareTo(order.getQuantity()));
 * }
 * 
 * @Test
 * void testFindOrderById_NotFound() {
 * UUID nonExistentId = UUID.randomUUID();
 * 
 * assertThrows(Exception.class, () -> repository.findOrderById(nonExistentId));
 * }
 * 
 * @Test
 * void testUpdateOrderStatus_Success() {
 * UUID orderId = insertTestOrder("OPEN");
 * Order order = repository.findOrderById(orderId);
 * order.setStatus("CANCELLED");
 * 
 * repository.updateOrderStatus(order);
 * 
 * Order updatedOrder = repository.findOrderById(orderId);
 * assertEquals("CANCELLED", updatedOrder.getStatus());
 * }
 * 
 * @Test
 * void testUpdateOrderStatus_VerifyTimestampUpdated() throws
 * InterruptedException {
 * UUID orderId = insertTestOrder("OPEN");
 * Order originalOrder = repository.findOrderById(orderId);
 * Thread.sleep(100);
 * 
 * originalOrder.setStatus("CANCELLED");
 * repository.updateOrderStatus(originalOrder);
 * 
 * Order updatedOrder = repository.findOrderById(orderId);
 * assertTrue(updatedOrder.getUpdatedAt().isAfter(originalOrder.getCreatedAt()))
 * ;
 * }
 * 
 * private UUID insertTestOrder(String status) {
 * String sql = """
 * INSERT INTO order_management.orders (
 * portfolio_id, exchange_product_id, exchange_order_id,
 * side, type, symbol, quantity, price, status,
 * reserved_funds, reserved_holdings
 * ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
 * RETURNING order_id
 * """;
 * return jdbcTemplate.queryForObject(sql, UUID.class,
 * UUID.randomUUID(), "PROD-123", "EXO-456",
 * "BUY", "LIMIT", "AAPL",
 * new BigDecimal("100.00"), new BigDecimal("150.00"), status,
 * new BigDecimal("15000.00"), BigDecimal.ZERO);
 * }
 * }
 */
