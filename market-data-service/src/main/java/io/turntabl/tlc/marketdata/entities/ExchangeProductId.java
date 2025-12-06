package io.turntabl.tlc.marketdata.entities;

import java.io.Serializable;
import java.util.UUID;

import jakarta.persistence.Column;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
@Getter
@Setter
public class ExchangeProductId implements Serializable {

    @Column(name = "exchange_id")
    private UUID exchangeId;

    @Column(name = "ticker")
    private String ticker;
}
