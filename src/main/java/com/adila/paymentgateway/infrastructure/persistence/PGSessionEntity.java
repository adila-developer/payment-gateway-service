package com.adila.paymentgateway.infrastructure.persistence;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * JPA entity for payment sessions.
 */
@Entity
@Table(name = "pg_session", indexes = {
        @Index(name = "idx_pg_session_tx", columnList = "transaction_id"),
        @Index(name = "idx_pg_session_provider_order", columnList = "provider_order_id"),
        @Index(name = "idx_pg_session_wallet", columnList = "wallet_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PGSessionEntity {

    @Id
    @Column(name = "session_id", length = 36)
    private String sessionId;

    @Column(name = "provider", length = 16, nullable = false)
    private String provider;

    @Column(name = "transaction_id", length = 36, nullable = false)
    private String transactionId;

    @Column(name = "wallet_id", length = 36, nullable = false)
    private String walletId;

    @Column(name = "user_id", length = 36, nullable = false)
    private String userId;

    @Column(name = "amount_minor", nullable = false)
    private Long amountMinor;

    @Column(name = "currency", length = 3, nullable = false)
    private String currency;

    @Column(name = "status", length = 16, nullable = false)
    private String status;

    @Column(name = "provider_order_id", length = 64)
    private String providerOrderId;

    @Column(name = "approve_url", columnDefinition = "TEXT")
    private String approveUrl;

    @Column(name = "provider_auth_id", length = 64)
    private String providerAuthId;

    @Column(name = "provider_capture_id", length = 64)
    private String providerCaptureId;

    @Column(name = "failure_reason", length = 32)
    private String failureReason;

    @Column(name = "idempotency_key", length = 128, unique = true)
    private String idempotencyKey;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "version")
    private Long version;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
        updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
