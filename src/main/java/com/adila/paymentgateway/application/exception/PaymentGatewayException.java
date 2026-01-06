package com.adila.paymentgateway.application.exception;

import org.springframework.http.HttpStatus;

/**
 * Base exception for all payment gateway errors.
 * Provides structured error information with codes for client handling.
 */
public class PaymentGatewayException extends RuntimeException {

    private final ErrorCode errorCode;
    private final String details;

    public PaymentGatewayException(ErrorCode errorCode) {
        super(errorCode.getDefaultMessage());
        this.errorCode = errorCode;
        this.details = null;
    }

    public PaymentGatewayException(ErrorCode errorCode, String details) {
        super(errorCode.getDefaultMessage() + (details != null ? ": " + details : ""));
        this.errorCode = errorCode;
        this.details = details;
    }

    public PaymentGatewayException(ErrorCode errorCode, String details, Throwable cause) {
        super(errorCode.getDefaultMessage() + (details != null ? ": " + details : ""), cause);
        this.errorCode = errorCode;
        this.details = details;
    }

    public PaymentGatewayException(ErrorCode errorCode, Throwable cause) {
        super(errorCode.getDefaultMessage(), cause);
        this.errorCode = errorCode;
        this.details = cause.getMessage();
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public String getCode() {
        return errorCode.getCode();
    }

    public HttpStatus getHttpStatus() {
        return errorCode.getHttpStatus();
    }

    public String getDetails() {
        return details;
    }

    public boolean isRetryable() {
        return errorCode.isRetryable();
    }

    public boolean isServerError() {
        return errorCode.isServerError();
    }
}
