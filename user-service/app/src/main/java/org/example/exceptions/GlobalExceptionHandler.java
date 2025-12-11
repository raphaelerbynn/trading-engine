package org.example.exceptions;

import org.example.models.enums.Status;
import org.example.utils.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {
    Logger exceptionLogger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ApiResponse<String>> handleUserNotFound(UserNotFoundException ex) {
        exceptionLogger.error(ex.getMessage());
        return buildErrorResponse("User not found", HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(UserNotCreatedException.class)
    public ResponseEntity<ApiResponse<String>> handleUserNotCreated(UserNotCreatedException ex) {
        exceptionLogger.error(ex.getMessage());
        return buildErrorResponse("User not created", HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(UserAlreadyExistsException.class)
    public ResponseEntity<ApiResponse<String>> handleUserAlreadyExists(UserAlreadyExistsException ex) {
        exceptionLogger.error(ex.getMessage());
        return buildErrorResponse("User email already registered", HttpStatus.CONFLICT);
    }

    @ExceptionHandler(InvalidUserCredentials.class)
    public ResponseEntity<ApiResponse<String>> handleInvalidUserCredentials(InvalidUserCredentials ex) {
        exceptionLogger.error(ex.getMessage());
        return buildErrorResponse("Invalid user credentials", HttpStatus.UNAUTHORIZED);
    }

    @ExceptionHandler(PortfolioNotFoundException.class)
    public ResponseEntity<ApiResponse<String>> handlePortfolioNotFound(PortfolioNotFoundException ex) {
        exceptionLogger.error(ex.getMessage());
        return buildErrorResponse("Portfolio not found", HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(PortfolioNotCreatedException.class)
    public ResponseEntity<ApiResponse<String>> handlePortfolioNotCreated(PortfolioNotCreatedException ex) {
        exceptionLogger.error(ex.getMessage());
        return buildErrorResponse("Portfolio not created", HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(PortfolioNotUpdatedException.class)
    public ResponseEntity<ApiResponse<String>> handlePortfolioNotUpdated(PortfolioNotUpdatedException ex) {
        exceptionLogger.error(ex.getMessage());
        return buildErrorResponse("Portfolio not updated", HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(PortfolioNotDeletedException.class)
    public ResponseEntity<ApiResponse<String>> handlePortfolioNotDeleted(PortfolioNotDeletedException ex) {
        exceptionLogger.error(ex.getMessage());
        return buildErrorResponse("Portfolio not deleted", HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(HoldingNotFoundException.class)
    public ResponseEntity<ApiResponse<String>> handleHoldingNotFound(HoldingNotFoundException ex) {
        exceptionLogger.error(ex.getMessage());
        return buildErrorResponse("Holding not found", HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(HoldingNotCreatedException.class)
    public ResponseEntity<ApiResponse<String>> handleHoldingNotCreated(HoldingNotCreatedException ex) {
        exceptionLogger.error(ex.getMessage());
        return buildErrorResponse("Holding not created", HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(HoldingNotUpdatedException.class)
    public ResponseEntity<ApiResponse<String>> handleHoldingNotUpdated(HoldingNotUpdatedException ex) {
        exceptionLogger.error(ex.getMessage());
        return buildErrorResponse("Holding not updated", HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(HoldingNotDeletedException.class)
    public ResponseEntity<ApiResponse<String>> handleHoldingNotDeleted(HoldingNotDeletedException ex) {
        exceptionLogger.error(ex.getMessage());
        return buildErrorResponse("Holding not deleted", HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ApiResponse<String>> handleJwtErrors(RuntimeException ex) {
        String msg = ex.getMessage();
        exceptionLogger.error(msg);
        if (msg != null && msg.contains("expired")) {
            return buildErrorResponse("User token has expired", HttpStatus.UNAUTHORIZED);
        }
        return buildErrorResponse("Invalid authentication token", HttpStatus.UNAUTHORIZED);
    }

    private ResponseEntity<ApiResponse<String>> buildErrorResponse(String message, HttpStatus status) {
        ApiResponse<String> response = new ApiResponse<>(Status.ERROR, null, message);
        return new ResponseEntity<>(response, status);
    }
}
