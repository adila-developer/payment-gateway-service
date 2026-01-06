package com.adila.paymentgateway.application.exception;

/**
 * Exception thrown when a payment session has expired.
 */
public class SessionExpiredException extends PaymentGatewayException {

    private final String sessionIdentifier;

    public SessionExpiredException(String sessionIdentifier) {
        super(ErrorCode.SESSION_EXPIRED, sessionIdentifier);
        this.sessionIdentifier = sessionIdentifier;
    }

    public String getSessionIdentifier() {
        return sessionIdentifier;
    }
}
