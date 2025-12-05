package io.turntabl.tlc.marketdata.tasks;

import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import io.turntabl.tlc.marketdata.entities.ExchangeProductEntity;
import io.turntabl.tlc.marketdata.services.ExchangeService;

@Component
public class GetProductDataTask {

    private final ExchangeService exchangeService;

    public GetProductDataTask(ExchangeService exchangeService) {
        this.exchangeService = exchangeService;
    }

    @Scheduled(fixedDelayString = "${product-data.fixed-delay.ms}")
    public void fetchExchangeProductData() {
        List<ExchangeProductEntity> result = exchangeService.getExchangeProductData();
    }
}
