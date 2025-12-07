package com.turntabl.order_processing_service.entities;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public class OrderSplit {

    private UUID orderSplitId;
    private UUID orderId;
    private UUID exchangeId;

    private BigDecimal ratio;
    private BigDecimal quantity;
    private BigDecimal price;
    private String status;
    private String exchangeOrderId;

    private BigDecimal cumulativeQuantity;
    private BigDecimal cumulativePrice;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public UUID getOrderSplitId() {
        return orderSplitId;
    }

    public void setOrderSplitId(UUID orderSplitId) {
        this.orderSplitId = orderSplitId;
    }

    public UUID getOrderId() {
        return orderId;
    }

    public void setOrderId(UUID orderId) {
        this.orderId = orderId;
    }

    public UUID getExchangeId() {
        return exchangeId;
    }

    public void setExchangeId(UUID exchangeId) {
        this.exchangeId = exchangeId;
    }

    public BigDecimal getRatio() {
        return ratio;
    }

    public void setRatio(BigDecimal ratio) {
        this.ratio = ratio;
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

    public String getExchangeOrderId() {
        return exchangeOrderId;
    }

    public void setExchangeOrderId(String exchangeOrderId) {
        this.exchangeOrderId = exchangeOrderId;
    }

    public BigDecimal getCumulativeQuantity() {
        return cumulativeQuantity;
    }

    public void setCumulativeQuantity(BigDecimal cumulativeQuantity) {
        this.cumulativeQuantity = cumulativeQuantity;
    }

    public BigDecimal getCumulativePrice() {
        return cumulativePrice;
    }

    public void setCumulativePrice(BigDecimal cumulativePrice) {
        this.cumulativePrice = cumulativePrice;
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
        return "OrderSplit{" +
                "orderSplitId=" + orderSplitId +
                ", orderId=" + orderId +
                ", exchangeId=" + exchangeId +
                ", ratio=" + ratio +
                ", quantity=" + quantity +
                ", price=" + price +
                ", status='" + status + '\'' +
                ", exchangeOrderId='" + exchangeOrderId + '\'' +
                ", cumulativeQuantity=" + cumulativeQuantity +
                ", cumulativePrice=" + cumulativePrice +
                ", createdAt=" + createdAt +
                ", updatedAt=" + updatedAt +
                '}';
    }
}
