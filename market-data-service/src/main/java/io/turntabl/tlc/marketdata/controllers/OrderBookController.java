package io.turntabl.tlc.marketdata.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import io.turntabl.tlc.marketdata.dto.OrderBookRequest;
import io.turntabl.tlc.marketdata.services.OrderBookService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;

@RestController
@Slf4j
public class OrderBookController {

    private final OrderBookService orderBookService;

    public OrderBookController(OrderBookService orderBookService) {
        this.orderBookService = orderBookService;
    }

    @PostMapping("/orderbook/webhook")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void processOrderBookEvent(@Valid @RequestBody OrderBookRequest body) {
        log.info("Order execution event received from exchange (%s): %s".formatted(body.exchangeCode(), body));
        orderBookService.processOrderBookEvent(body);
    }
}
