package com.adila.paymentgateway.infrastructure.repositories;

import com.adila.paymentgateway.infrastructure.persistence.PGSessionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Spring Data JPA repository for PGSessionEntity.
 */
@Repository
public interface JpaSpringPGSessionRepository extends JpaRepository<PGSessionEntity, String> {

    Optional<PGSessionEntity> findByTransactionId(String transactionId);

    Optional<PGSessionEntity> findByProviderOrderId(String providerOrderId);

    Optional<PGSessionEntity> findByIdempotencyKey(String idempotencyKey);

    boolean existsByIdempotencyKey(String idempotencyKey);
}
