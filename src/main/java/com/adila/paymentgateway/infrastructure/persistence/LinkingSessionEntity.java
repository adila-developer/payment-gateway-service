package com.adila.paymentgateway.infrastructure.persistence;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * JPA entity for PayPal account linking sessions.
 * Tracks the state of billing agreement creation flow.
 */
@Entity
@Table(name = "linking_sessions", indexes = {
        @Index(name = "idx_linking_sessions_user_id", columnList = "user_id"),
        @Index(name = "idx_linking_sessions_token_id", columnList = "token_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LinkingSessionEntity {

    @Id
    @Column(name = "session_id", length = 36)
    private String sessionId;

    @Column(name = "user_id", length = 36, nullable = false)
    private String userId;

    @Column(name = "provider", length = 50, nullable = false)
    private String provider;

    @Column(name = "token_id", length = 255)
    private String tokenId;

    @Column(name = "approve_url", length = 2048)
    private String approveUrl;

    @Column(name = "status", length = 50, nullable = false)
    private String status;

    @Column(name = "billing_agreement_id", length = 255)
    private String billingAgreementId;

    @Column(name = "payer_id", length = 255)
    private String payerId;

    @Column(name = "payer_email", length = 255)
    private String payerEmail;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Version
    @Column(name = "version")
    private Long version;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
        if (expiresAt == null) {
            expiresAt = createdAt.plusSeconds(900);
        }
    }

    public enum Status {
        PENDING,
        COMPLETED,
        EXPIRED,
        CANCELLED
    }
}
