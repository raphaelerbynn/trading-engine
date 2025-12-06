package io.turntabl.tlc.marketdata.tasks;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import io.turntabl.tlc.marketdata.services.ExchangeProductService;

@Component
public class GetProductDataTask {

    private final ExchangeProductService exchangeProductService;

    public GetProductDataTask(ExchangeProductService exchangeProductService) {
        this.exchangeProductService = exchangeProductService;
    }

    @Scheduled(fixedDelayString = "${product-data.fixed-delay.ms}")
    public void fetchExchangeProductData() {
        exchangeProductService.getExchangeProductData();
    }
}
