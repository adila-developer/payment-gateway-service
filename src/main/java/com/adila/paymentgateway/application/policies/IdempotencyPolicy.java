package com.adila.paymentgateway.application.policies;

import com.adila.paymentgateway.domain.valueobjects.DedupKey;
import com.adila.paymentgateway.domain.valueobjects.IdempotencyKey;

/**
 * Policy interface for idempotency checking.
 */
public interface IdempotencyPolicy {

    /**
     * Check if request is a duplicate.
     *
     * @param key The idempotency or dedup key
     * @return true if request was already processed
     */
    boolean isDuplicate(IdempotencyKey key);

    /**
     * Check if webhook is a duplicate.
     */
    boolean isDuplicate(DedupKey dedupKey);

    /**
     * Store idempotency key after processing.
     */
    void store(IdempotencyKey key, String requestHash, String response, int statusCode);

    /**
     * Store dedup key for webhook.
     */
    void store(DedupKey dedupKey);
}
