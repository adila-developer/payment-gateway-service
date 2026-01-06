package com.adila.paymentgateway.application.exception;

/**
 * Exception thrown when a payment session is not found.
 */
public class SessionNotFoundException extends PaymentGatewayException {

    private final String sessionIdentifier;

    public SessionNotFoundException(String sessionIdentifier) {
        super(ErrorCode.SESSION_NOT_FOUND, sessionIdentifier);
        this.sessionIdentifier = sessionIdentifier;
    }

    public String getSessionIdentifier() {
        return sessionIdentifier;
    }
}
