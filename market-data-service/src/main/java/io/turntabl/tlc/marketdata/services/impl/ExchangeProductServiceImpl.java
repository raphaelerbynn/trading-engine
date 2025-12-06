package io.turntabl.tlc.marketdata.services.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import io.turntabl.tlc.marketdata.entities.ExchangeEntity;
import io.turntabl.tlc.marketdata.entities.ExchangeProductEntity;
import io.turntabl.tlc.marketdata.repositories.ExchangeProductRepository;
import io.turntabl.tlc.marketdata.services.ExchangeProductService;
import io.turntabl.tlc.marketdata.services.ExchangeService;
import reactor.core.publisher.Flux;

@Service
public class ExchangeProductServiceImpl implements ExchangeProductService {

    private final ExchangeProductRepository repository;
    private final ExchangeService exchangeService;
    private final WebClient webClient;

    public ExchangeProductServiceImpl(
            ExchangeProductRepository repository,
            ExchangeService exchangeService,
            WebClient.Builder webClientBuilder) {
        this.repository = repository;
        this.exchangeService = exchangeService;
        this.webClient = webClientBuilder.build();
    }

    @Override
    public List<ExchangeProductEntity> getExchangeProducts() {
        return repository.findAll();
    }

    @Override
    public List<ExchangeProductEntity> getExchangeProductsByTicker(String ticker) {
        return repository.findByTicker(ticker);
    }

    @Override
    public List<ExchangeProductEntity> getExchangeProductData() {
        List<ExchangeEntity> exchanges = exchangeService.getExchanges();

        List<ExchangeProductEntity> exchangeProducts = getRemoteProductDataFromExchanges(exchanges);

        return repository.saveAll(exchangeProducts);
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
                                data.setExchangeId(exchange.getId());
                                data.setExchange(exchange);
                                data.setUpdatedAt(LocalDateTime.now());
                                return data;
                            });
                })
                .collectList()
                .block();
    }
}
