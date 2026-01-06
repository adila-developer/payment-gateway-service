package com.adila.paymentgateway.domain.events;

import com.adila.paymentgateway.domain.valueobjects.ReasonCode;
import com.adila.paymentgateway.domain.valueobjects.SessionId;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain event emitted when provider returns a terminal failure.
 * Contains normalized reason code.
 */
@Getter
@Builder
public class ProviderFailed implements DomainEvent {

    private static final String EVENT_TYPE = "ProviderFailed";

    private final UUID eventId;
    private final SessionId sessionId;
    private final UUID transactionId;
    private final ReasonCode reasonCode;
    private final String reasonMessage;
    private final Instant occurredAt;

    public static ProviderFailed create(
            SessionId sessionId,
            UUID transactionId,
            ReasonCode reasonCode,
            Instant occurredAt) {
        return ProviderFailed.builder()
                .eventId(UUID.randomUUID())
                .sessionId(sessionId)
                .transactionId(transactionId)
                .reasonCode(reasonCode)
                .reasonMessage(reasonCode.getDescription())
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
