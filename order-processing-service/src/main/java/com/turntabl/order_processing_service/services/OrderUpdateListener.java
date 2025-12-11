package com.turntabl.order_processing_service.services;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.turntabl.order_processing_service.config.OrderUpdateQueue;
import com.turntabl.order_processing_service.dtos.OrderbookListenerResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Service;

@Service
public class OrderUpdateListener implements MessageListener {

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private OrderUpdateQueue queue;

    Logger logger = LoggerFactory.getLogger(MessageListener.class);

    @Override
    public void onMessage(Message message, byte[] pattern) {
        try {
            logger.info("Message listened: {}", message);
            String json = new String(message.getBody());
            OrderbookListenerResponse update =
                    mapper.readValue(json, OrderbookListenerResponse.class);

            queue.publish(update);
            System.out.println("Queued update: " + update);
        } catch (Exception e) {
            System.err.println("Failed to parse order update: " + e.getMessage());
        }
    }
}
