package com.adila.paymentgateway.infrastructure.persistence;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Entity for storing failed webhooks for later retry/investigation.
 * Acts as a dead letter queue for webhook processing failures.
 */
@Entity
@Table(name = "failed_webhooks")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FailedWebhookEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * The webhook transmission ID (unique identifier from PayPal).
     */
    @Column(name = "transmission_id", nullable = false)
    private String transmissionId;

    /**
     * The payment provider (e.g., "PAYPAL").
     */
    @Column(name = "provider", nullable = false)
    private String provider;

    /**
     * The raw webhook payload.
     */
    @Column(name = "payload", columnDefinition = "TEXT", nullable = false)
    private String payload;

    /**
     * The error message from the failed processing attempt.
     */
    @Column(name = "error_message", length = 2000)
    private String errorMessage;

    /**
     * The error code if available.
     */
    @Column(name = "error_code")
    private String errorCode;

    /**
     * Whether this webhook can be retried.
     */
    @Column(name = "retryable", nullable = false)
    private boolean retryable;

    /**
     * Number of retry attempts.
     */
    @Column(name = "retry_count", nullable = false)
    private int retryCount;

    /**
     * Maximum number of retries allowed.
     */
    @Column(name = "max_retries", nullable = false)
    private int maxRetries;

    /**
     * Next scheduled retry time (null if not scheduled).
     */
    @Column(name = "next_retry_at")
    private Instant nextRetryAt;

    /**
     * Status: PENDING, RETRYING, EXHAUSTED, RESOLVED.
     */
    @Column(name = "status", nullable = false)
    private String status;

    /**
     * When the webhook was first received.
     */
    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    /**
     * When the record was last updated.
     */
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /**
     * When the webhook was successfully processed (null if still pending).
     */
    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @PrePersist
    protected void onCreate() {
        if (receivedAt == null) {
            receivedAt = Instant.now();
        }
        updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    /**
     * Check if this webhook should be retried.
     */
    public boolean shouldRetry() {
        return retryable && retryCount < maxRetries && "PENDING".equals(status);
    }

    /**
     * Increment retry count and calculate next retry time with exponential backoff.
     */
    public void scheduleRetry() {
        retryCount++;
        if (retryCount >= maxRetries) {
            status = "EXHAUSTED";
            nextRetryAt = null;
        } else {
            status = "PENDING";
            // Exponential backoff: 1min, 5min, 15min, 30min, 1hr
            long delayMinutes = (long) Math.min(60, Math.pow(2, retryCount) * 1);
            nextRetryAt = Instant.now().plusSeconds(delayMinutes * 60);
        }
    }

    /**
     * Mark as successfully processed.
     */
    public void markResolved() {
        status = "RESOLVED";
        resolvedAt = Instant.now();
        nextRetryAt = null;
    }
}
