package com.adila.paymentgateway.domain.valueobjects;

/**
 * Normalized failure/rejection reason codes.
 * Maps provider-specific error codes to internal codes.
 */
public enum ReasonCode {
    // Payment declined reasons
    INSUFFICIENT_FUNDS("Insufficient funds in account"),
    CARD_DECLINED("Card was declined by issuer"),
    EXPIRED_CARD("Card has expired"),
    INVALID_CARD("Invalid card number"),
    FRAUD_DETECTED("Transaction flagged as potential fraud"),
    LIMIT_EXCEEDED("Transaction limit exceeded"),

    // Account/validation issues
    INVALID_ACCOUNT("Invalid account or account not found"),
    ACCOUNT_RESTRICTED("Account is restricted"),
    PAYMENT_METHOD_UNAVAILABLE("Payment method not available"),

    // User actions
    USER_CANCELLED("User cancelled the transaction"),
    SESSION_EXPIRED("Payment session expired"),
    AUTHORIZATION_EXPIRED("Authorization has expired"),

    // Technical errors
    PROVIDER_ERROR("Error from payment provider"),
    PROVIDER_TIMEOUT("Payment provider timeout"),
    NETWORK_ERROR("Network communication error"),
    INTERNAL_ERROR("Internal processing error"),

    // Verification failures
    SIGNATURE_INVALID("Webhook signature verification failed"),
    TIMESTAMP_SKEW_EXCEEDED("Webhook timestamp outside allowed window"),
    DUPLICATE_WEBHOOK("Duplicate webhook delivery"),

    // Generic
    UNKNOWN("Unknown error");

    private final String description;

    ReasonCode(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    /**
     * Map PayPal error codes to normalized reason codes.
     */
    public static ReasonCode fromPayPalError(String paypalError) {
        if (paypalError == null) {
            return UNKNOWN;
        }
        return switch (paypalError.toUpperCase()) {
            case "INSTRUMENT_DECLINED", "PAYER_ACTION_REQUIRED" -> CARD_DECLINED;
            case "INSUFFICIENT_FUNDS" -> INSUFFICIENT_FUNDS;
            case "TRANSACTION_REFUSED" -> FRAUD_DETECTED;
            case "PAYEE_ACCOUNT_RESTRICTED" -> ACCOUNT_RESTRICTED;
            case "PAYER_ACCOUNT_RESTRICTED" -> ACCOUNT_RESTRICTED;
            case "ORDER_NOT_APPROVED" -> USER_CANCELLED;
            case "INTERNAL_SERVER_ERROR" -> PROVIDER_ERROR;
            case "RESOURCE_NOT_FOUND" -> INVALID_ACCOUNT;
            default -> UNKNOWN;
        };
    }
}
