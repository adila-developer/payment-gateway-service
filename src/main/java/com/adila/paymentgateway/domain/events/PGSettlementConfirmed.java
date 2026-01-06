package com.adila.paymentgateway.domain.events;

import com.adila.paymentgateway.domain.valueobjects.Money;
import com.adila.paymentgateway.domain.valueobjects.ProviderRef;
import com.adila.paymentgateway.domain.valueobjects.ProviderType;
import com.adila.paymentgateway.domain.valueobjects.SessionId;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain event emitted when payment settlement is confirmed by provider.
 * Transaction Management should mark transaction as SETTLED and credit wallet.
 * <p>
 * This is the key event that triggers wallet credit.
 */
@Getter
@Builder
public class PGSettlementConfirmed implements DomainEvent {

    private static final String EVENT_TYPE = "PGSettlementConfirmed";

    private final UUID eventId;
    private final SessionId sessionId;
    private final UUID transactionId;
    private final UUID walletId;
    private final ProviderType provider;
    private final ProviderRef providerRef;
    private final Money capturedAmount;
    private final Instant occurredAt;

    public static PGSettlementConfirmed create(
            SessionId sessionId,
            UUID transactionId,
            UUID walletId,
            ProviderType provider,
            ProviderRef providerRef,
            Money capturedAmount,
            Instant occurredAt) {
        return PGSettlementConfirmed.builder()
                .eventId(UUID.randomUUID())
                .sessionId(sessionId)
                .transactionId(transactionId)
                .walletId(walletId)
                .provider(provider)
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
