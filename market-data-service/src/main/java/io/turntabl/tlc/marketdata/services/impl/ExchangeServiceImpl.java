package io.turntabl.tlc.marketdata.services.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;

import io.turntabl.tlc.marketdata.dto.CreateExchangeRequest;
import io.turntabl.tlc.marketdata.dto.UpdateExchangeRequest;
import io.turntabl.tlc.marketdata.entities.ExchangeEntity;
import io.turntabl.tlc.marketdata.entities.ExchangeProductEntity;
import io.turntabl.tlc.marketdata.repositories.ExchangeRepository;
import io.turntabl.tlc.marketdata.services.ExchangeService;
import reactor.core.publisher.Flux;

@Service
public class ExchangeServiceImpl implements ExchangeService {

    private final ExchangeRepository exchangeRepository;
    private final WebClient webClient;

    public ExchangeServiceImpl(ExchangeRepository exchangeRepository, WebClient.Builder webClientBuilder) {
        this.exchangeRepository = exchangeRepository;
        this.webClient = webClientBuilder.build();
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
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Exchange not found"));
    }

    @Override
    public ExchangeEntity updateExchangeById(UUID exchangeId, UpdateExchangeRequest dto) {
        Optional<ExchangeEntity> optionalExchange = exchangeRepository.findById(exchangeId);

        if (optionalExchange.isPresent()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Exchange not found");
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

    @Override
    public List<ExchangeProductEntity> getExchangeProductData() {
        List<ExchangeEntity> exchanges = exchangeRepository.findAll();

        return getRemoteProductDataFromExchanges(exchanges);
    }

    private List<ExchangeProductEntity> getRemoteProductDataFromExchanges(List<ExchangeEntity> exchanges) {
        return Flux.fromIterable(exchanges)
                .flatMap(exchange -> {
                    return webClient.get()
                            .uri("%s/pd".formatted(exchange.getUrl()))
                            .retrieve()
                            .bodyToMono(ExchangeProductEntity[].class)
                            .flatMapMany(Flux::fromArray)
                            .map(data -> {
                                data.setExchange(exchange);
                                data.setUpdatedAt(LocalDateTime.now());
                                return data;
                            });
                })
                .collectList()
                .block();
    }
}
