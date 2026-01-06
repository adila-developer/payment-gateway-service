package com.adila.paymentgateway.infrastructure.common;

/**
 * Exception thrown when an integration operation fails.
 * <p>
 * This exception wraps the failure reason and provides methods to check
 * retryability and failure type.
 */
public class IntegrationException extends RuntimeException {

    private final IntegrationResult.FailureReason reason;

    public IntegrationException(IntegrationResult.FailureReason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public IntegrationException(IntegrationResult.FailureReason reason, String message, Throwable cause) {
        super(message, cause);
        this.reason = reason;
    }

    public IntegrationResult.FailureReason getReason() {
        return reason;
    }

    public boolean isRetryable() {
        return reason != null && reason.isRetryable();
    }

    public boolean isCircuitBreakerOpen() {
        return reason == IntegrationResult.FailureReason.CIRCUIT_BREAKER_OPEN;
    }

    public boolean isTimeout() {
        return reason == IntegrationResult.FailureReason.TIMEOUT;
    }

    public boolean isNetworkError() {
        return reason == IntegrationResult.FailureReason.NETWORK_ERROR;
    }
}
