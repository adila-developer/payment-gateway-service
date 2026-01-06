package com.adila.paymentgateway.domain.events;

import com.adila.paymentgateway.domain.valueobjects.Money;
import com.adila.paymentgateway.domain.valueobjects.ProviderRef;
import com.adila.paymentgateway.domain.valueobjects.ProviderType;
import com.adila.paymentgateway.domain.valueobjects.SessionId;
import com.adila.paymentgateway.domain.valueobjects.Status;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain event emitted when provider callback is validated and order is approved.
 * Published to Kafka for Transaction Management to consume.
 */
@Getter
@Builder
public class PGCallbackValidated implements DomainEvent {

    private static final String EVENT_TYPE = "PGCallbackValidated";

    private final UUID eventId;
    private final SessionId sessionId;
    private final UUID transactionId;
    private final UUID walletId;
    private final ProviderType provider;
    private final ProviderRef providerRef;
    private final Status status;
    private final Money amount;
    private final Instant occurredAt;

    public static PGCallbackValidated create(
            SessionId sessionId,
            UUID transactionId,
            UUID walletId,
            ProviderType provider,
            ProviderRef providerRef,
            Status status,
            Money amount,
            Instant occurredAt) {
        return PGCallbackValidated.builder()
                .eventId(UUID.randomUUID())
                .sessionId(sessionId)
                .transactionId(transactionId)
                .walletId(walletId)
                .provider(provider)
                .providerRef(providerRef)
                .status(status)
                .amount(amount)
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
