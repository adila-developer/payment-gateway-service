package com.adila.paymentgateway.domain.entities;

import com.adila.paymentgateway.domain.valueobjects.DedupKey;
import com.adila.paymentgateway.domain.valueobjects.ProviderType;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

/**
 * Entity tracking webhook delivery instances for deduplication and audit.
 */
@Getter
@Builder
public class WebhookDeliveryLog {

    /**
     * Auto-generated ID.
     */
    private Long id;

    /**
     * Payment provider that sent the webhook.
     */
    private final ProviderType provider;

    /**
     * Deduplication key (webhookId|payloadHash).
     */
    private final DedupKey dedupKey;

    /**
     * Whether signature verification passed.
     */
    private final boolean signatureOk;

    /**
     * Timestamp skew in seconds from when webhook was sent vs received.
     */
    private final int skewSeconds;

    /**
     * When the webhook was received.
     */
    private final Instant receivedAt;

    /**
     * When processing completed.
     */
    private Instant processedAt;

    /**
     * HTTP status code returned to provider.
     */
    private Integer httpStatus;

    /**
     * Mark the webhook as processed with a status code.
     */
    public void markProcessed(int httpStatus) {
        this.processedAt = Instant.now();
        this.httpStatus = httpStatus;
    }

    /**
     * Create a new log entry for a webhook.
     */
    public static WebhookDeliveryLog create(
            ProviderType provider,
            DedupKey dedupKey,
            boolean signatureOk,
            int skewSeconds) {
        return WebhookDeliveryLog.builder()
                .provider(provider)
                .dedupKey(dedupKey)
                .signatureOk(signatureOk)
                .skewSeconds(skewSeconds)
                .receivedAt(Instant.now())
                .build();
    }
}
