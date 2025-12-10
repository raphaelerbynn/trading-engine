package com.turntabl.order_processing_service.exceptions;

public class OrderModificationException extends RuntimeException {
    public OrderModificationException(String message) {
        super(message);
    }
}
