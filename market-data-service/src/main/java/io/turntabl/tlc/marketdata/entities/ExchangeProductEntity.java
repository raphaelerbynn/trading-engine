package io.turntabl.tlc.marketdata.entities;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;
import org.hibernate.annotations.UpdateTimestamp;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "exchange_products")
@SQLDelete(sql = "UPDATE exchanges SET deleted_at = CURRENT_TIMESTAMP WHERE id=?")
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
public class ExchangeProductEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "exchange_id")
    private ExchangeEntity exchange;

    @Column(name = "ticker")
    @JsonProperty("TICKER")
    private String ticker;

    @Column(name = "bid_price")
    @JsonProperty("BID_PRICE")
    private BigDecimal bidPrice;

    @Column(name = "ask_price")
    @JsonProperty("ASK_PRICE")
    private BigDecimal askPrice;

    @Column(name = "sell_limit")
    @JsonProperty("SELL_LIMIT")
    private int sellLimit;

    @Column(name = "buy_limit")
    @JsonProperty("BUY_LIMIT")
    private int buyLimit;

    @Column(name = "max_price_shift")
    @JsonProperty("MAX_PRICE_SHIFT")
    private BigDecimal maxPriceShift;

    @Column(name = "last_traded_price")
    @JsonProperty("LAST_TRADED_PRICE")
    private BigDecimal lastTradedPrice;

    @Column(name = "created_at")
    @CreationTimestamp
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    @UpdateTimestamp
    private LocalDateTime updatedAt;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    @Override
    public int hashCode() {
        return Objects.hash(id, exchange, ticker);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (obj == null)
            return false;
        if (getClass() != obj.getClass())
            return false;
        ExchangeProductEntity other = (ExchangeProductEntity) obj;
        if (id == null) {
            if (other.id != null)
                return false;
        } else if (!id.equals(other.id))
            return false;
        if (exchange == null) {
            if (other.exchange != null)
                return false;
        } else if (!exchange.equals(other.exchange))
            return false;
        if (ticker == null) {
            if (other.ticker != null)
                return false;
        } else if (!ticker.equals(other.ticker))
            return false;
        return true;
    }
}
