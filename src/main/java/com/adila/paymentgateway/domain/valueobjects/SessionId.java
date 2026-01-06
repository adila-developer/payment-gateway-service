package com.adila.paymentgateway.domain.valueobjects;

import java.util.Objects;
import java.util.UUID;

/**
 * Value object representing a unique payment session identifier.
 */
public record SessionId(UUID value) {

    public SessionId {
        Objects.requireNonNull(value, "SessionId value cannot be null");
    }

    public static SessionId generate() {
        return new SessionId(UUID.randomUUID());
    }

    public static SessionId from(String value) {
        return new SessionId(UUID.fromString(value));
    }

    public static SessionId from(UUID value) {
        return new SessionId(value);
    }

    public static SessionId of(String value) {
        return new SessionId(UUID.fromString(value));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
