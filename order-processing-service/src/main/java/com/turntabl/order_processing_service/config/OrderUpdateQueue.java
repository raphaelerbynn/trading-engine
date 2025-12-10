package com.turntabl.order_processing_service.config;

import com.turntabl.order_processing_service.dtos.OrderbookListenerResponse;
import org.springframework.stereotype.Component;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

@Component
public class OrderUpdateQueue {
    private final BlockingQueue<OrderbookListenerResponse> queue = new LinkedBlockingQueue<>();

    public void publish(OrderbookListenerResponse msg) {
        queue.offer(msg); //non blocking safe insert
    }

    public OrderbookListenerResponse take() throws InterruptedException {
        return queue.take(); //waits until something is available
    }
}
