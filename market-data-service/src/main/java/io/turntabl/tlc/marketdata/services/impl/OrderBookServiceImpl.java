package io.turntabl.tlc.marketdata.services.impl;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.stereotype.Service;

import io.turntabl.tlc.marketdata.dto.OrderBookEvent;
import io.turntabl.tlc.marketdata.dto.OrderBookRequest;
import io.turntabl.tlc.marketdata.services.OrderBookService;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class OrderBookServiceImpl implements OrderBookService {

    private final RedisTemplate<String, Object> redisTemplate;
    private final ChannelTopic orderBookTopic;

    public OrderBookServiceImpl(RedisTemplate<String, Object> redisTemplate, ChannelTopic orderBookTopic) {
        this.redisTemplate = redisTemplate;
        this.orderBookTopic = orderBookTopic;
    }

    @Override
    public void processOrderBookEvent(OrderBookRequest dto) {
        // TODO: filter out events not belonging to our system
        OrderBookEvent event = OrderBookEvent.fromOrderBookRequest(dto);
        log.info("Publishing order execution event to channel (%s): %s".formatted(orderBookTopic.getTopic(), event));
        redisTemplate.convertAndSend(orderBookTopic.getTopic(), event);
    }
}
