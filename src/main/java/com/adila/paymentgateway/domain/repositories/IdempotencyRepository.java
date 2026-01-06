package com.adila.paymentgateway.domain.repositories;

import com.adila.paymentgateway.domain.valueobjects.IdempotencyKey;

import java.util.Optional;

/**
 * Repository interface for idempotency records.
 * Stores request hashes and results for idempotent processing.
 */
public interface IdempotencyRepository {

    /**
     * Save idempotency record.
     */
    void save(IdempotencyKey key, String requestHash, String result, int statusCode);

    /**
     * Find record by idempotency key.
     */
    Optional<IdempotencyRecord> findByKey(IdempotencyKey key);

    /**
     * Check if key exists.
     */
    boolean existsByKey(IdempotencyKey key);

    /**
     * Delete expired records.
     */
    int deleteExpired();

    /**
     * Idempotency record data.
     */
    record IdempotencyRecord(
            String idempotencyKey,
            String requestHash,
            String response,
            int statusCode
    ) {
    }
}
