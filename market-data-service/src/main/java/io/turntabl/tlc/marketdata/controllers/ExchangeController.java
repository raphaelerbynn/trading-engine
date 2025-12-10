package io.turntabl.tlc.marketdata.controllers;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import io.turntabl.tlc.marketdata.dto.ApiResponse;
import io.turntabl.tlc.marketdata.dto.CreateExchangeRequest;
import io.turntabl.tlc.marketdata.dto.ExchangeResponse;
import io.turntabl.tlc.marketdata.dto.UpdateExchangeRequest;
import io.turntabl.tlc.marketdata.entities.ExchangeEntity;
import io.turntabl.tlc.marketdata.services.ExchangeService;
import jakarta.validation.Valid;
import reactor.core.publisher.Flux;

@RestController
public class ExchangeController {

    private final ExchangeService exchangeService;

    public ExchangeController(ExchangeService exchangeService) {
        this.exchangeService = exchangeService;
    }

    @PostMapping("/exchanges")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ExchangeResponse> create(
            @Valid @RequestBody CreateExchangeRequest body) {
        ExchangeEntity result = exchangeService.createExchange(body);

        return new ApiResponse<>(
                ExchangeResponse.fromEntity(result),
                "Exchange created successfully");
    }

    @GetMapping("/exchanges")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<List<ExchangeResponse>> getExchanges() {
        List<ExchangeResponse> data = exchangeService.getExchanges()
                .stream()
                .map(ExchangeResponse::fromEntity)
                .toList();

        return new ApiResponse<>(data, null);
    }

    @GetMapping("/exchanges/{exchangeId}")
    public Flux<ServerSentEvent<ExchangeResponse>> streamExchangeById(@PathVariable UUID exchangeId) {
        return Flux.interval(Duration.ofSeconds(1))
                .map(sequence -> {
                    ExchangeEntity result = exchangeService.getExchangeById(exchangeId);
                    ExchangeResponse data = ExchangeResponse.fromEntity(result);
                    return ServerSentEvent.<ExchangeResponse>builder()
                            .id(String.valueOf(sequence))
                            .event("exchanges/%s".formatted(exchangeId))
                            .data(data)
                            .build();
                });
    }

    @PutMapping("/exchanges/{exchangeId}")
    @ResponseStatus(HttpStatus.OK)
    public ApiResponse<ExchangeResponse> updateExchange(
            @PathVariable UUID exchangeId,
            @Valid @RequestBody UpdateExchangeRequest body) {
        ExchangeEntity result = exchangeService.updateExchangeById(exchangeId, body);

        return new ApiResponse<>(
                ExchangeResponse.fromEntity(result),
                "Exchange details updated successfully");
    }

    @DeleteMapping("/exchanges/{exchangeId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteExchange(
            @PathVariable UUID exchangeId) {
        exchangeService.deleteExchangeById(exchangeId);
    }
}
