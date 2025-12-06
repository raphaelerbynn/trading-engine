package io.turntabl.tlc.marketdata.tasks;

import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import io.turntabl.tlc.marketdata.entities.ExchangeProductEntity;
import io.turntabl.tlc.marketdata.services.ExchangeProductService;

@Component
public class GetProductDataTask {

    private final ExchangeProductService exchangeProductService;

    public GetProductDataTask(ExchangeProductService exchangeProductService) {
        this.exchangeProductService = exchangeProductService;
    }

    @Scheduled(fixedDelayString = "${product-data.fixed-delay.ms}")
    public void fetchExchangeProductData() {
        List<ExchangeProductEntity> result = exchangeProductService.getExchangeProductData();
        System.out.println(result);
    }
}
