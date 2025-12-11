package com.turntabl.order_processing_service.services;

import com.turntabl.order_processing_service.clients.MallonExchangeClient;
import com.turntabl.order_processing_service.dtos.ExchangeUrlResponse;
import com.turntabl.order_processing_service.entities.OrderSplit;
import com.turntabl.order_processing_service.repositories.OrderProcessingRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class StartUpRefreshOrders {

    @Autowired
    private OrderProcessingService orderProcessingService;


    @EventListener(ApplicationReadyEvent.class)
    public void syncOrdersOnStartup() {
        orderProcessingService.refreshOrdersOnStartup();
    }
}
