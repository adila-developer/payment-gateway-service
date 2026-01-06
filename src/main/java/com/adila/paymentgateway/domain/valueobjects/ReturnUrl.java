package com.adila.paymentgateway.domain.valueobjects;

import java.net.URI;
import java.util.Objects;

/**
 * Value object representing callback/return URL for redirects.
 */
public record ReturnUrl(String value) {

    public ReturnUrl {
        Objects.requireNonNull(value, "ReturnUrl value cannot be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("ReturnUrl cannot be blank");
        }
        // Validate URL format
        try {
            URI.create(value);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid URL format: " + value, e);
        }
    }

    public static ReturnUrl from(String value) {
        return new ReturnUrl(value);
    }

    public URI toURI() {
        return URI.create(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
