package com.adila.paymentgateway.domain.valueobjects;

import java.util.Objects;

/**
 * Value object representing client-provided idempotency key for request deduplication.
 */
public record IdempotencyKey(String value) {

    private static final int MAX_LENGTH = 128;

    public IdempotencyKey {
        Objects.requireNonNull(value, "IdempotencyKey value cannot be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("IdempotencyKey cannot be blank");
        }
        if (value.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("IdempotencyKey cannot exceed " + MAX_LENGTH + " characters");
        }
    }

    public static IdempotencyKey from(String value) {
        return new IdempotencyKey(value);
    }

    public static IdempotencyKey of(String value) {
        return new IdempotencyKey(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
