package io.turntabl.tlc.marketdata.services.impl;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import io.turntabl.tlc.marketdata.dto.CreateExchangeRequest;
import io.turntabl.tlc.marketdata.dto.UpdateExchangeRequest;
import io.turntabl.tlc.marketdata.entities.ExchangeEntity;
import io.turntabl.tlc.marketdata.exceptions.ApiException;
import io.turntabl.tlc.marketdata.repositories.ExchangeRepository;
import io.turntabl.tlc.marketdata.services.ExchangeService;

@Service
public class ExchangeServiceImpl implements ExchangeService {

    private final ExchangeRepository exchangeRepository;

    public ExchangeServiceImpl(ExchangeRepository exchangeRepository, WebClient.Builder webClientBuilder) {
        this.exchangeRepository = exchangeRepository;
    }

    @Override
    public ExchangeEntity createExchange(CreateExchangeRequest dto) {
        ExchangeEntity exchange = new ExchangeEntity();

        exchange.setCode(dto.code());
        exchange.setName(dto.name());
        exchange.setUrl(dto.url());

        return exchangeRepository.save(exchange);
    }

    @Override
    public List<ExchangeEntity> getExchanges() {
        return exchangeRepository.findAll();
    }

    @Override
    public ExchangeEntity getExchangeById(UUID exchangeId) {
        return exchangeRepository.findById(exchangeId)
                .orElseThrow(() -> new ApiException("Exchange not found", HttpStatus.NOT_FOUND));
    }

    @Override
    public ExchangeEntity updateExchangeById(UUID exchangeId, UpdateExchangeRequest dto) {
        Optional<ExchangeEntity> optionalExchange = exchangeRepository.findById(exchangeId);

        if (optionalExchange.isPresent()) {
            throw new ApiException("Exchange not found", HttpStatus.NOT_FOUND);
        }

        ExchangeEntity exchange = optionalExchange.get();

        exchange.setCode(dto.code());
        exchange.setName(dto.name());
        exchange.setUrl(dto.url());

        return exchangeRepository.save(exchange);
    }

    @Override
    public void deleteExchangeById(UUID exchangeId) {
        exchangeRepository.deleteById(exchangeId);
    }
}
