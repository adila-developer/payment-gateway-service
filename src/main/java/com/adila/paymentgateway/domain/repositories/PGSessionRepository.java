package com.adila.paymentgateway.domain.repositories;

import com.adila.paymentgateway.domain.aggregates.PaymentSession;
import com.adila.paymentgateway.domain.valueobjects.IdempotencyKey;
import com.adila.paymentgateway.domain.valueobjects.ProviderOrderId;
import com.adila.paymentgateway.domain.valueobjects.SessionId;

import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for PaymentSession aggregate.
 * Implementation in infrastructure layer.
 */
public interface PGSessionRepository {

    /**
     * Save a payment session.
     */
    PaymentSession save(PaymentSession session);

    /**
     * Find session by ID.
     */
    Optional<PaymentSession> findById(SessionId sessionId);

    /**
     * Find session by transaction ID.
     */
    Optional<PaymentSession> findByTransactionId(UUID transactionId);

    /**
     * Find session by provider order ID.
     */
    Optional<PaymentSession> findByProviderOrderId(ProviderOrderId providerOrderId);

    /**
     * Find session by idempotency key.
     */
    Optional<PaymentSession> findByIdempotencyKey(IdempotencyKey idempotencyKey);

    /**
     * Check if session exists with idempotency key.
     */
    boolean existsByIdempotencyKey(IdempotencyKey idempotencyKey);
}
