package com.turntabl.order_processing_service.services;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.stereotype.Service;

@Service
public class ExchangeOrderIdPublisher {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private ChannelTopic orderIdProcessorTopic;

    Logger logger = LoggerFactory.getLogger(ExchangeOrderIdPublisher.class);

//    public ExchangeOrderIdPublisher(RedisTemplate<String, Object> redisTemplate, ChannelTopic orderIdTopic) {
//        this.redisTemplate = redisTemplate;
//        this.orderIdProcessor = orderIdTopic;
//    }

    public void orderIdPublisher(String exchangeOrderId) {
        logger.info("Publishing exchange order ID to channel (%s): %s".formatted(orderIdProcessorTopic.getTopic(), exchangeOrderId));
        redisTemplate.convertAndSend(orderIdProcessorTopic.getTopic(), exchangeOrderId);
    }
}

