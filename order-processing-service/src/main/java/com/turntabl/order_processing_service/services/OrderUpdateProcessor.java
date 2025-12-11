package com.turntabl.order_processing_service.services;

import com.turntabl.order_processing_service.config.OrderUpdateQueue;
import com.turntabl.order_processing_service.dtos.OrderbookListenerResponse;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class OrderUpdateProcessor {

    Logger logger = LoggerFactory.getLogger(OrderUpdateProcessor.class);

    private final OrderUpdateQueue queue;
    private final OrderProcessingService orderService;

    public OrderUpdateProcessor(OrderUpdateQueue queue, OrderProcessingService orderService) {
        this.queue = queue;
        this.orderService = orderService;
    }


    @PostConstruct
    public void startProcessorThread() {
        logger.info("Order processor update called...");
        Thread worker = new Thread(() -> {
            while (true) {
                try {
                    OrderbookListenerResponse update = queue.take();

                    logger.info("Processing order update for order ID: {}", update.exchangeOrderId());
                    orderService.computeAndUpdateOrderStatus(update);
                    logger.info("Completed processing order update for order ID: {}", update.exchangeOrderId());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    logger.info("OrderUpdateProcessor thread interrupted, shutting down. Error: {}", e.getMessage());
                    break;
                }
            }
        });

        worker.setName("order-update-processor");
        worker.setDaemon(true);
        worker.start();
    }
}

