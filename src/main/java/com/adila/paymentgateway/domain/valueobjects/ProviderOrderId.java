package com.adila.paymentgateway.domain.valueobjects;

import java.util.Objects;

/**
 * Value object representing a provider-specific order/transaction reference.
 * For PayPal, this is the Order ID returned from the Orders API.
 */
public record ProviderOrderId(String value) {

    public ProviderOrderId {
        Objects.requireNonNull(value, "ProviderOrderId value cannot be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("ProviderOrderId cannot be blank");
        }
    }

    public static ProviderOrderId from(String value) {
        return new ProviderOrderId(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
