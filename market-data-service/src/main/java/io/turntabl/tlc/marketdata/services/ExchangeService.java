package io.turntabl.tlc.marketdata.services;

import java.util.List;
import java.util.UUID;

import io.turntabl.tlc.marketdata.dto.CreateExchangeRequest;
import io.turntabl.tlc.marketdata.dto.UpdateExchangeRequest;
import io.turntabl.tlc.marketdata.entities.ExchangeEntity;
import io.turntabl.tlc.marketdata.entities.ExchangeProductEntity;

public interface ExchangeService {

    ExchangeEntity createExchange(CreateExchangeRequest dto);

    List<ExchangeEntity> getExchanges();

    ExchangeEntity getExchangeById(UUID exchangeId);

    ExchangeEntity updateExchangeById(UUID exchangeId, UpdateExchangeRequest dto);

    void deleteExchangeById(UUID exchangeId);

    List<ExchangeProductEntity> getExchangeProductData();
}
