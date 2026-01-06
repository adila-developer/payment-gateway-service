package com.adila.paymentgateway.application.exception;

/**
 * Exception thrown when a payment session is in an invalid state for the requested operation.
 */
public class SessionInvalidStateException extends PaymentGatewayException {

    private final String sessionIdentifier;
    private final String currentState;
    private final String expectedState;

    public SessionInvalidStateException(String sessionIdentifier, String currentState) {
        super(ErrorCode.SESSION_INVALID_STATE,
              String.format("session %s is in state %s", sessionIdentifier, currentState));
        this.sessionIdentifier = sessionIdentifier;
        this.currentState = currentState;
        this.expectedState = null;
    }

    public SessionInvalidStateException(String sessionIdentifier, String currentState, String expectedState) {
        super(ErrorCode.SESSION_INVALID_STATE,
              String.format("session %s is in state %s, expected %s", sessionIdentifier, currentState, expectedState));
        this.sessionIdentifier = sessionIdentifier;
        this.currentState = currentState;
        this.expectedState = expectedState;
    }

    public String getSessionIdentifier() {
        return sessionIdentifier;
    }

    public String getCurrentState() {
        return currentState;
    }

    public String getExpectedState() {
        return expectedState;
    }
}
