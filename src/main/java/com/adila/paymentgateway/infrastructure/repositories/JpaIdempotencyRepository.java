package com.adila.paymentgateway.infrastructure.repositories;

import com.adila.paymentgateway.domain.repositories.IdempotencyRepository;
import com.adila.paymentgateway.domain.valueobjects.IdempotencyKey;
import com.adila.paymentgateway.infrastructure.persistence.IdempotencyRecordEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

/**
 * JPA implementation of IdempotencyRepository.
 */
@Repository
@RequiredArgsConstructor
public class JpaIdempotencyRepository implements IdempotencyRepository {

    private final JpaSpringIdempotencyRepository springRepository;

    @Override
    public void save(IdempotencyKey key, String requestHash, String result, int statusCode) {
        IdempotencyRecordEntity entity = IdempotencyRecordEntity.builder()
                .idempotencyKey(key.value())
                .requestHash(requestHash)
                .response(result)
                .statusCode(statusCode)
                .createdAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(86400)) // 24 hours
                .build();
        springRepository.save(entity);
    }

    @Override
    public Optional<IdempotencyRecord> findByKey(IdempotencyKey key) {
        return springRepository.findById(key.value())
                .map(entity -> new IdempotencyRecord(
                        entity.getIdempotencyKey(),
                        entity.getRequestHash(),
                        entity.getResponse(),
                        entity.getStatusCode()
                ));
    }

    @Override
    public boolean existsByKey(IdempotencyKey key) {
        return springRepository.existsById(key.value());
    }

    @Override
    public int deleteExpired() {
        return springRepository.deleteByExpiresAtBefore(Instant.now());
    }
}
