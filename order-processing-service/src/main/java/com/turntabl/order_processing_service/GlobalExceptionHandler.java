package com.turntabl.order_processing_service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.turntabl.order_processing_service.exceptions.BadRequestException;
import com.turntabl.order_processing_service.exceptions.ExternalServiceException;
import com.turntabl.order_processing_service.exceptions.OrderModificationException;
import com.turntabl.order_processing_service.exceptions.OrderNotFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ErrorResponse> handleBadRequest(BadRequestException ex) {
        logger.error("Bad request: {}", String.valueOf(ex));
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse("Bad Request: " + ex.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpectedError(Exception ex) {
        logger.error("Internal server error: {}", String.valueOf(ex));
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse("Internal server error: " + ex.getMessage()));
    }

    @ExceptionHandler(OrderModificationException.class)
    public ResponseEntity<ErrorResponse> handleOrderModification(Exception ex) {
        logger.error("Internal server error: {}", String.valueOf(ex));
        return ResponseEntity
                .status(HttpStatus.NOT_MODIFIED)
                .body(new ErrorResponse("Order Error: " + ex.getMessage()));
    }

    @ExceptionHandler(OrderNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleOrderNotFound(Exception ex) {
        logger.error("Internal server error: {}", String.valueOf(ex));
        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse("Order Error: " + ex.getMessage()));
    }

    @ExceptionHandler(ExternalServiceException.class)
    public ResponseEntity<ErrorResponse> handleExternalService(Exception ex) {
        logger.error("Internal server error: {}", String.valueOf(ex));
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse("Order Error: " + ex.getMessage()));
    }

    public record ErrorResponse(String message) {
    }
}
