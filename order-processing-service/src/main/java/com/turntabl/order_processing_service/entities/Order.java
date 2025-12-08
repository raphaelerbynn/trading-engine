package com.turntabl.order_processing_service.entities;

import com.turntabl.order_processing_service.enums.OrderType;
import com.turntabl.order_processing_service.enums.Sides;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.UUID;

public class Order {

    private UUID orderId;
    private UUID portfolioId;

    private String exchangeOrderId;
    private Sides side;
    private OrderType type;
    private String symbol;

    private BigDecimal quantity;
    private BigDecimal price;

    private String status;  //NEW, OPEN, PARTIALLY_FILLED, FILLED, CANCELLED, REJECTED, SUSPENDED

    private BigDecimal reservedFunds;
    private BigDecimal reservedHoldings;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Order(UUID portfolioId, String symbol, Sides side, OrderType type, BigDecimal quantity, BigDecimal price, BigDecimal reservedHoldings, BigDecimal reservedFunds) {
        this.reservedFunds = reservedFunds;
        this.portfolioId = portfolioId;
        this.side = side;
        this.type = type;
        this.quantity = quantity;
        this.price = price;
        this.reservedHoldings = reservedHoldings;
        this.symbol = symbol;
    }

    public Order() { }

    public UUID getOrderId() {
        return orderId;
    }

    public void setOrderId(UUID orderId) {
        this.orderId = orderId;
    }

    public UUID getPortfolioId() {
        return portfolioId;
    }

    public void setPortfolioId(UUID portfolioId) {
        this.portfolioId = portfolioId;
    }

    public String getExchangeOrderId() {
        return exchangeOrderId;
    }

    public void setExchangeOrderId(String exchangeOrderId) {
        this.exchangeOrderId = exchangeOrderId;
    }

    public Sides getSide() {
        return side;
    }

    public void setSide(Sides side) {
        this.side = side;
    }

    public OrderType getType() {
        return type;
    }

    public void setType(OrderType type) {
        this.type = type;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public void setQuantity(BigDecimal quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public BigDecimal getReservedFunds() {
        return reservedFunds;
    }

    public void setReservedFunds(BigDecimal reservedFunds) {
        this.reservedFunds = reservedFunds;
    }

    public BigDecimal getReservedHoldings() {
        return reservedHoldings;
    }

    public void setReservedHoldings(BigDecimal reservedHoldings) {
        this.reservedHoldings = reservedHoldings;
    }

    public void setSymbol(String symbol) {
        this.symbol = symbol;
    }

    public String getSymbol() {
        return symbol;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    @Override
    public String toString() {
        return "Order{" +
                "orderId=" + orderId +
                ", portfolioId=" + portfolioId +
                ", exchangeOrderId='" + exchangeOrderId + '\'' +
                ", side=" + side +
                ", type=" + type +
                ", symbol='" + symbol + '\'' +
                ", quantity=" + quantity +
                ", price=" + price +
                ", status='" + status + '\'' +
                ", reservedFunds=" + reservedFunds +
                ", reservedHoldings=" + reservedHoldings +
                ", createdAt=" + createdAt +
                ", updatedAt=" + updatedAt +
                '}';
    }
}

