package io.turntabl.tlc.marketdata.services;

import java.util.List;

import io.turntabl.tlc.marketdata.entities.ExchangeProductEntity;

public interface ExchangeProductService {

    List<ExchangeProductEntity> getExchangeProducts();

    List<ExchangeProductEntity> getExchangeProductsByTicker(String ticker);

    List<ExchangeProductEntity> getExchangeProductData();
}
