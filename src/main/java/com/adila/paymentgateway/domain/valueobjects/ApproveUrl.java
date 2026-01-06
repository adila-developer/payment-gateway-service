package com.adila.paymentgateway.domain.valueobjects;

import java.net.URI;
import java.util.Objects;

/**
 * Value object representing the URL where user approves payment (e.g., PayPal checkout).
 */
public record ApproveUrl(String value) {

    public ApproveUrl {
        Objects.requireNonNull(value, "ApproveUrl value cannot be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("ApproveUrl cannot be blank");
        }
        // Validate URL format
        try {
            URI.create(value);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid URL format: " + value, e);
        }
    }

    public static ApproveUrl from(String value) {
        return new ApproveUrl(value);
    }

    public URI toURI() {
        return URI.create(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
