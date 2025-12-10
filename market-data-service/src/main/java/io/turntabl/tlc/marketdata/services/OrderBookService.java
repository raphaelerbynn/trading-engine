package io.turntabl.tlc.marketdata.services;

import io.turntabl.tlc.marketdata.dto.OrderBookRequest;

public interface OrderBookService {

    void processOrderBookEvent(OrderBookRequest event);
}
