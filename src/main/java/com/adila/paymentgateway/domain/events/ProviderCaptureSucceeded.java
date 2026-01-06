package com.adila.paymentgateway.domain.events;

import com.adila.paymentgateway.domain.valueobjects.Money;
import com.adila.paymentgateway.domain.valueobjects.ProviderRef;
import com.adila.paymentgateway.domain.valueobjects.SessionId;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain event emitted when final capture/payout succeeds.
 * Transaction Management should settle the transaction upon receiving this.
 */
@Getter
@Builder
public class ProviderCaptureSucceeded implements DomainEvent {

    private static final String EVENT_TYPE = "ProviderCaptureSucceeded";

    private final UUID eventId;
    private final SessionId sessionId;
    private final UUID transactionId;
    private final ProviderRef providerRef;
    private final Money capturedAmount;
    private final Instant occurredAt;

    public static ProviderCaptureSucceeded create(
            SessionId sessionId,
            UUID transactionId,
            ProviderRef providerRef,
            Money capturedAmount,
            Instant occurredAt) {
        return ProviderCaptureSucceeded.builder()
                .eventId(UUID.randomUUID())
                .sessionId(sessionId)
                .transactionId(transactionId)
                .providerRef(providerRef)
                .capturedAmount(capturedAmount)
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
