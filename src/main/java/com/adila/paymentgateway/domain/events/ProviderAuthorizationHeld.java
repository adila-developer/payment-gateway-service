package com.adila.paymentgateway.domain.events;

import com.adila.paymentgateway.domain.valueobjects.ProviderRef;
import com.adila.paymentgateway.domain.valueobjects.SessionId;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain event emitted when provider authorization hold succeeds.
 * For card payments: authorization approved.
 * For PayPal: order approved by buyer.
 */
@Getter
@Builder
public class ProviderAuthorizationHeld implements DomainEvent {

    private static final String EVENT_TYPE = "ProviderAuthorizationHeld";

    private final UUID eventId;
    private final SessionId sessionId;
    private final UUID transactionId;
    private final ProviderRef providerRef;
    private final Instant occurredAt;

    public static ProviderAuthorizationHeld create(
            SessionId sessionId,
            UUID transactionId,
            ProviderRef providerRef,
            Instant occurredAt) {
        return ProviderAuthorizationHeld.builder()
                .eventId(UUID.randomUUID())
                .sessionId(sessionId)
                .transactionId(transactionId)
                .providerRef(providerRef)
                .occurredAt(occurredAt)
                .build();
    }

    @Override
    public String getEventType() {
        return EVENT_TYPE;
    }

    @Override
    public UUID getEventId() {
        return eventId;
    }

    @Override
    public Instant getOccurredAt() {
        return occurredAt;
    }

    @Override
    public String getAggregateId() {
        return sessionId.toString();
    }
}
