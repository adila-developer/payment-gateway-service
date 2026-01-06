package com.adila.paymentgateway.infrastructure.repositories;

import com.adila.paymentgateway.domain.aggregates.PaymentSession;
import com.adila.paymentgateway.domain.repositories.PGSessionRepository;
import com.adila.paymentgateway.domain.valueobjects.IdempotencyKey;
import com.adila.paymentgateway.domain.valueobjects.ProviderOrderId;
import com.adila.paymentgateway.domain.valueobjects.SessionId;
import com.adila.paymentgateway.infrastructure.mappers.PGSessionMapStructMapper;
import com.adila.paymentgateway.infrastructure.persistence.PGSessionEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * JPA implementation of PGSessionRepository.
 * Uses MapStruct for entity-domain mapping.
 */
@Repository
@RequiredArgsConstructor
public class JpaPGSessionRepository implements PGSessionRepository {

    private final JpaSpringPGSessionRepository springRepository;
    private final PGSessionMapStructMapper mapper;

    @Override
    public PaymentSession save(PaymentSession session) {
        PGSessionEntity entity = mapper.toEntity(session);
        PGSessionEntity saved = springRepository.save(entity);
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<PaymentSession> findById(SessionId sessionId) {
        return springRepository.findById(sessionId.toString())
                .map(mapper::toDomain);
    }

    @Override
    public Optional<PaymentSession> findByTransactionId(UUID transactionId) {
        return springRepository.findByTransactionId(transactionId.toString())
                .map(mapper::toDomain);
    }

    @Override
    public Optional<PaymentSession> findByProviderOrderId(ProviderOrderId providerOrderId) {
        return springRepository.findByProviderOrderId(providerOrderId.value())
                .map(mapper::toDomain);
    }

    @Override
    public Optional<PaymentSession> findByIdempotencyKey(IdempotencyKey idempotencyKey) {
        return springRepository.findByIdempotencyKey(idempotencyKey.value())
                .map(mapper::toDomain);
    }

    @Override
    public boolean existsByIdempotencyKey(IdempotencyKey idempotencyKey) {
        return springRepository.existsByIdempotencyKey(idempotencyKey.value());
    }
}
