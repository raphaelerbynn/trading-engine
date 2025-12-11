package com.turntabl.order_processing_service.config;

import com.turntabl.order_processing_service.dtos.OrderbookListenerResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

@Component
public class OrderUpdateQueue {
    Logger logger = LoggerFactory.getLogger(OrderUpdateQueue.class);
    private final BlockingQueue<OrderbookListenerResponse> queue = new LinkedBlockingQueue<>();

    public void publish(OrderbookListenerResponse msg) {
        logger.info("Message published: {}", msg);
        queue.offer(msg); //non blocking safe insert
    }

    public OrderbookListenerResponse take() throws InterruptedException {
        logger.info("Message taken: {}", queue.take());
        OrderbookListenerResponse takenMsg = queue.take();
        logger.info("Queue left {}", queue.size());
        logger.info("Queue state after take: {}", queue);
        return takenMsg; //waits until something is available
    }

}
