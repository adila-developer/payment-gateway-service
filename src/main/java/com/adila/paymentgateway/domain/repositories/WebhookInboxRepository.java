package com.adila.paymentgateway.domain.repositories;

import com.adila.paymentgateway.domain.entities.WebhookDeliveryLog;
import com.adila.paymentgateway.domain.valueobjects.DedupKey;
import com.adila.paymentgateway.domain.valueobjects.ProviderType;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Repository interface for webhook delivery log (inbox pattern).
 * Used for deduplication and audit.
 */
public interface WebhookInboxRepository {

    /**
     * Save a webhook delivery log.
     */
    WebhookDeliveryLog save(WebhookDeliveryLog log);

    /**
     * Check if a webhook with this dedup key already exists.
     */
    boolean existsByDedupKey(DedupKey dedupKey);

    /**
     * Find by dedup key.
     */
    Optional<WebhookDeliveryLog> findByDedupKey(DedupKey dedupKey);

    /**
     * Find recent webhooks by provider.
     */
    List<WebhookDeliveryLog> findRecentByProvider(ProviderType provider, Instant since);

    /**
     * Delete old records (housekeeping).
     */
    int deleteOlderThan(Instant cutoff);
}
