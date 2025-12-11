package com.turntabl.order_processing_service.config;

import com.turntabl.order_processing_service.services.OrderProcessingService;
import com.turntabl.order_processing_service.services.OrderUpdateListener;
import com.turntabl.order_processing_service.services.OrderUpdateProcessor;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.PatternTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

@Configuration
public class RedisConfiguration {

    private final String ORDER_BOOK_CHANNEL_NAME = "channel:orderbook";
    private final String ORDER_ID_PROCESSOR_CHANNEL_NAME = "channel:orderIdProcessor";

    @Value("${spring.data.redis.host}")
    private String hostName;

    @Value("${spring.data.redis.port}")
    private int port;
//
//    @Autowired
//    OrderUpdateProcessor processor;

    @Bean
    LettuceConnectionFactory lettuceConnectionFactory() {
        RedisStandaloneConfiguration config = new RedisStandaloneConfiguration();

        config.setHostName(hostName);
        config.setPort(port);

        return new LettuceConnectionFactory(config);
    }

    @Bean
    ChannelTopic orderBookTopic() {
        return new ChannelTopic(ORDER_BOOK_CHANNEL_NAME);
    }

    @Bean
    ChannelTopic orderIdProcessorTopic() {
        return new ChannelTopic(ORDER_ID_PROCESSOR_CHANNEL_NAME);
    }

    @Bean
    public ObjectMapper redisObjectMapper() {
        ObjectMapper objectMapper = new ObjectMapper();

        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        return objectMapper;
    }

    @Bean
    public RedisTemplate<String, Object> redisTemplate() {
        final RedisTemplate<String, Object> template = new RedisTemplate<>();

        template.setConnectionFactory(lettuceConnectionFactory());
        template.setValueSerializer(new GenericJackson2JsonRedisSerializer(redisObjectMapper()));
        template.setHashValueSerializer(new GenericJackson2JsonRedisSerializer(redisObjectMapper()));

        return template;
    }

    @Bean
    public RedisMessageListenerContainer redisMessageListenerContainer(
            RedisConnectionFactory connectionFactory,
            OrderUpdateListener orderBookSubscriber
    ) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);

        //hook your listener to your existing topic bean
        container.addMessageListener(orderBookSubscriber, new PatternTopic(ORDER_BOOK_CHANNEL_NAME));

        return container;
    }

//    @Bean
//    @PostConstruct
//    public OrderUpdateProcessor orderUpdateProcessor(
//            OrderUpdateQueue queue,
//            OrderProcessingService orderProcessingService
//    ) {
//
//        processor.startProcessorThread();
//        return processor;
//    }
}
