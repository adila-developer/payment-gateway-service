package com.adila.paymentgateway.application.exception;

import org.springframework.http.HttpStatus;

/**
 * Error codes for payment gateway exceptions.
 * Provides machine-readable codes for client error handling.
 */
public enum ErrorCode {

    // Session errors (1xxx)
    SESSION_NOT_FOUND("PG-1001", "Payment session not found", HttpStatus.NOT_FOUND),
    SESSION_EXPIRED("PG-1002", "Payment session has expired", HttpStatus.GONE),
    SESSION_INVALID_STATE("PG-1003", "Payment session is in invalid state", HttpStatus.CONFLICT),
    SESSION_ALREADY_PROCESSED("PG-1004", "Payment session already processed", HttpStatus.CONFLICT),

    // Linking errors (2xxx)
    LINKING_SESSION_NOT_FOUND("PG-2001", "Linking session not found", HttpStatus.NOT_FOUND),
    LINKING_SESSION_EXPIRED("PG-2002", "Linking session has expired", HttpStatus.GONE),
    LINKING_SESSION_INVALID_STATE("PG-2003", "Linking session is in invalid state", HttpStatus.CONFLICT),
    LINKING_TOKEN_INVALID("PG-2004", "Linking token is invalid or mismatched", HttpStatus.BAD_REQUEST),
    LINKING_EXECUTION_FAILED("PG-2005", "Failed to execute billing agreement", HttpStatus.BAD_GATEWAY),

    // Provider errors (3xxx)
    PROVIDER_ERROR("PG-3001", "Payment provider error", HttpStatus.BAD_GATEWAY),
    PROVIDER_TIMEOUT("PG-3002", "Payment provider timeout", HttpStatus.GATEWAY_TIMEOUT),
    PROVIDER_UNAVAILABLE("PG-3003", "Payment provider unavailable", HttpStatus.SERVICE_UNAVAILABLE),
    PROVIDER_INVALID_RESPONSE("PG-3004", "Invalid response from payment provider", HttpStatus.BAD_GATEWAY),

    // Transaction errors (4xxx)
    TRANSACTION_FAILED("PG-4001", "Transaction failed", HttpStatus.UNPROCESSABLE_ENTITY),
    TRANSACTION_DECLINED("PG-4002", "Transaction declined by provider", HttpStatus.UNPROCESSABLE_ENTITY),
    INSUFFICIENT_FUNDS("PG-4003", "Insufficient funds", HttpStatus.UNPROCESSABLE_ENTITY),
    REFERENCE_TRANSACTION_FAILED("PG-4004", "Reference transaction failed", HttpStatus.BAD_GATEWAY),

    // Validation errors (5xxx)
    VALIDATION_FAILED("PG-5001", "Request validation failed", HttpStatus.BAD_REQUEST),
    INVALID_AMOUNT("PG-5002", "Invalid amount", HttpStatus.BAD_REQUEST),
    INVALID_CURRENCY("PG-5003", "Invalid or unsupported currency", HttpStatus.BAD_REQUEST),
    INVALID_PROVIDER("PG-5004", "Invalid or unsupported provider", HttpStatus.BAD_REQUEST),

    // Webhook errors (6xxx)
    WEBHOOK_SIGNATURE_INVALID("PG-6001", "Webhook signature verification failed", HttpStatus.UNAUTHORIZED),
    WEBHOOK_PAYLOAD_INVALID("PG-6002", "Invalid webhook payload", HttpStatus.BAD_REQUEST),
    WEBHOOK_PROCESSING_FAILED("PG-6003", "Webhook processing failed", HttpStatus.INTERNAL_SERVER_ERROR),
    WEBHOOK_DUPLICATE("PG-6004", "Duplicate webhook received", HttpStatus.OK),

    // System errors (9xxx)
    INTERNAL_ERROR("PG-9001", "Internal server error", HttpStatus.INTERNAL_SERVER_ERROR),
    SERVICE_UNAVAILABLE("PG-9002", "Service temporarily unavailable", HttpStatus.SERVICE_UNAVAILABLE),
    IDEMPOTENCY_CONFLICT("PG-9003", "Idempotency key conflict", HttpStatus.CONFLICT),
    ACCESS_DENIED("PG-9004", "Access denied", HttpStatus.FORBIDDEN),
    ENDPOINT_NOT_FOUND("PG-9005", "Endpoint not found", HttpStatus.NOT_FOUND),

    // Limit errors (7xxx)
    AMOUNT_BELOW_MINIMUM("PG-7001", "Amount below minimum limit", HttpStatus.BAD_REQUEST),
    AMOUNT_ABOVE_MAXIMUM("PG-7002", "Amount exceeds maximum limit", HttpStatus.BAD_REQUEST),
    DAILY_LIMIT_EXCEEDED("PG-7003", "Daily transaction limit exceeded", HttpStatus.BAD_REQUEST);

    private final String code;
    private final String defaultMessage;
    private final HttpStatus httpStatus;

    ErrorCode(String code, String defaultMessage, HttpStatus httpStatus) {
        this.code = code;
        this.defaultMessage = defaultMessage;
        this.httpStatus = httpStatus;
    }

    public String getCode() {
        return code;
    }

    public String getDefaultMessage() {
        return defaultMessage;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }

    /**
     * Check if this error is retryable by the client.
     */
    public boolean isRetryable() {
        return switch (this) {
            case PROVIDER_TIMEOUT, PROVIDER_UNAVAILABLE, SERVICE_UNAVAILABLE -> true;
            default -> false;
        };
    }

    /**
     * Check if this error should be logged at ERROR level.
     */
    public boolean isServerError() {
        return httpStatus.is5xxServerError();
    }
}
