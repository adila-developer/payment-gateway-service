package com.adila.paymentgateway.domain.events;

import com.adila.paymentgateway.domain.valueobjects.ProviderType;
import com.adila.paymentgateway.domain.valueobjects.SessionId;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain event emitted when a webhook is verified and correlated to a session.
 * Used for audit and monitoring purposes.
 */
@Getter
@Builder
public class WebhookVerified implements DomainEvent {

    private static final String EVENT_TYPE = "WebhookVerified";

    private final UUID eventId;
    private final SessionId sessionId;
    private final ProviderType provider;
    private final String webhookEventType;
    private final Instant occurredAt;

    public static WebhookVerified create(
            SessionId sessionId,
            ProviderType provider,
            String webhookEventType,
            Instant occurredAt) {
        return WebhookVerified.builder()
                .eventId(UUID.randomUUID())
                .sessionId(sessionId)
                .provider(provider)
                .webhookEventType(webhookEventType)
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
        return sessionId != null ? sessionId.toString() : "unknown";
    }
}
