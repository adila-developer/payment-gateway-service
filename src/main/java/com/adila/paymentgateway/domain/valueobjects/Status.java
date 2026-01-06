package com.adila.paymentgateway.domain.valueobjects;

/**
 * Normalized payment session status.
 * Maps provider-specific statuses to internal states.
 */
public enum Status {
    /**
     * Session created, awaiting user action (redirect/approval).
     */
    CREATED,

    /**
     * User redirected to provider for approval (PayPal checkout).
     */
    PENDING_REDIRECT,

    /**
     * Awaiting 3-D Secure challenge completion (card payments).
     */
    PENDING_3DS,

    /**
     * Provider has authorized/approved the payment.
     * For PayPal: order approved, ready for capture.
     */
    AUTHORIZED,

    /**
     * Payment captured/settled successfully.
     */
    SETTLED,

    /**
     * Payment failed (declined, cancelled, error).
     */
    FAILED;

    /**
     * Check if this status is a terminal state (no further transitions possible).
     */
    public boolean isTerminal() {
        return this == SETTLED || this == FAILED;
    }

    /**
     * Check if this status allows capture operation.
     */
    public boolean canCapture() {
        return this == AUTHORIZED;
    }

    /**
     * Check if this status indicates success.
     */
    public boolean isSuccess() {
        return this == SETTLED;
    }
}
