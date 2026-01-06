package com.adila.paymentgateway.domain.aggregates;

import com.adila.paymentgateway.domain.entities.SignatureRecord;
import com.adila.paymentgateway.domain.events.WebhookVerified;
import com.adila.paymentgateway.domain.valueobjects.*;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * WebhookReceipt Aggregate Root.
 * <p>
 * Represents one webhook delivery instance.
 * Verifies signature, detects replay, emits normalized callback events.
 */
@Getter
@Builder
public class WebhookReceipt {

    /**
     * Unique receipt ID.
     */
    private final UUID id;

    /**
     * Payment provider that sent the webhook.
     */
    private final ProviderType provider;

    /**
     * Webhook event type from provider.
     */
    private final String eventType;

    /**
     * Deduplication key for replay protection.
     */
    private final DedupKey dedupKey;

    /**
     * Signature verification record.
     */
    private SignatureRecord signatureRecord;

    /**
     * Timestamp skew in seconds.
     */
    private int timestampSkewSeconds;

    /**
     * Whether the webhook was verified successfully.
     */
    private boolean verified;

    /**
     * Correlated session ID (if found).
     */
    private SessionId correlatedSessionId;

    /**
     * When the webhook was received.
     */
    private final Instant receivedAt;

    /**
     * When processing completed.
     */
    private Instant processedAt;

    /**
     * HTTP status code to return.
     */
    private int httpStatus;

    /**
     * Error message (if verification failed).
     */
    private String errorMessage;

    /**
     * Domain events raised by this aggregate.
     */
    @Builder.Default
    private final List<Object> domainEvents = new ArrayList<>();

    // ==================== Factory Methods ====================

    /**
     * Create a new webhook receipt for processing.
     */
    public static WebhookReceipt create(
            ProviderType provider,
            String eventType,
            String webhookId,
            String payload) {

        return WebhookReceipt.builder()
                .id(UUID.randomUUID())
                .provider(provider)
                .eventType(eventType)
                .dedupKey(DedupKey.generate(webhookId, payload))
                .receivedAt(Instant.now())
                .verified(false)
                .domainEvents(new ArrayList<>())
                .build();
    }

    // ==================== Verification Methods ====================

    /**
     * Record signature verification result.
     */
    public void recordSignatureVerification(SignatureRecord record) {
        this.signatureRecord = record;
        if (!record.isValid()) {
            this.verified = false;
            this.httpStatus = 401;
            this.errorMessage = "Signature verification failed: " + record.getErrorMessage();
        }
    }

    /**
     * Record timestamp skew check result.
     */
    public void recordTimestampSkew(int skewSeconds, int maxAllowedSeconds) {
        this.timestampSkewSeconds = skewSeconds;
        if (Math.abs(skewSeconds) > maxAllowedSeconds) {
            this.verified = false;
            this.httpStatus = 422;
            this.errorMessage = String.format(
                    "Timestamp skew %d seconds exceeds maximum %d seconds",
                    skewSeconds, maxAllowedSeconds);
        }
    }

    /**
     * Mark as duplicate (replay attack or retry).
     */
    public void markDuplicate() {
        this.verified = false;
        this.httpStatus = 409;
        this.errorMessage = "Duplicate webhook delivery";
        this.processedAt = Instant.now();
    }

    /**
     * Mark verification as successful.
     */
    public void markVerified(SessionId sessionId) {
        this.verified = true;
        this.correlatedSessionId = sessionId;
        this.httpStatus = 200;
        this.processedAt = Instant.now();

        domainEvents.add(WebhookVerified.create(
                sessionId,
                provider,
                eventType,
                Instant.now()
        ));
    }

    /**
     * Mark processing as complete with status.
     */
    public void markProcessed(int httpStatus, String errorMessage) {
        this.httpStatus = httpStatus;
        this.errorMessage = errorMessage;
        this.processedAt = Instant.now();
    }

    // ==================== Query Methods ====================

    /**
     * Check if all verifications passed.
     */
    public boolean isFullyVerified() {
        return signatureRecord != null
                && signatureRecord.isValid()
                && errorMessage == null;
    }

    /**
     * Check if this is a duplicate delivery.
     */
    public boolean isDuplicate() {
        return httpStatus == 409;
    }

    /**
     * Get the HTTP status to return to provider.
     */
    public int getResponseStatus() {
        return httpStatus > 0 ? httpStatus : 500;
    }

    /**
     * Clear domain events after publishing.
     */
    public void clearDomainEvents() {
        domainEvents.clear();
    }
}
