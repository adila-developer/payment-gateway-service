package com.adila.paymentgateway.domain.valueobjects;

import java.net.URI;
import java.util.Objects;

/**
 * Value object representing webhook callback URL for provider notifications.
 */
public record CallbackUrl(String value) {

    public CallbackUrl {
        Objects.requireNonNull(value, "CallbackUrl value cannot be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("CallbackUrl cannot be blank");
        }
        // Validate URL format
        try {
            URI.create(value);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid URL format: " + value, e);
        }
    }

    public static CallbackUrl from(String value) {
        return new CallbackUrl(value);
    }

    public URI toURI() {
        return URI.create(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
