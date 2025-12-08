package io.turntabl.tlc.marketdata.controllers;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import io.turntabl.tlc.marketdata.dto.ApiResponse;
import io.turntabl.tlc.marketdata.dto.ExchangeProductResponse;
import io.turntabl.tlc.marketdata.services.ExchangeProductService;

@RestController
public class ExchangeProductController {

    private final ExchangeProductService exchangeProductService;

    public ExchangeProductController(ExchangeProductService exchangeProductService) {
        this.exchangeProductService = exchangeProductService;
    }

    @GetMapping("/exchange-products")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<List<ExchangeProductResponse>> getExchangeProducts() {
        List<ExchangeProductResponse> data = exchangeProductService.getExchangeProducts()
                .stream()
                .map(ExchangeProductResponse::fromEntity)
                .toList();

        return new ApiResponse<>(data, null);
    }

    @GetMapping("/exchange-products/{ticker}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<List<ExchangeProductResponse>> getExchangeProductByTicker(
            @PathVariable String ticker) {
        List<ExchangeProductResponse> data = exchangeProductService.getExchangeProductsByTicker(ticker)
                .stream()
                .map(ExchangeProductResponse::fromEntity)
                .toList();

        return new ApiResponse<>(data, null);
    }
}
