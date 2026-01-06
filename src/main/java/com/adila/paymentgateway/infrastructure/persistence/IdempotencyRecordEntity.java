package com.adila.paymentgateway.infrastructure.persistence;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * JPA entity for idempotency records.
 */
@Entity
@Table(name = "idempotency_record", indexes = {
        @Index(name = "idx_idempotency_expires", columnList = "expires_at")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IdempotencyRecordEntity {

    @Id
    @Column(name = "idempotency_key", length = 128)
    private String idempotencyKey;

    @Column(name = "request_hash", length = 64, nullable = false)
    private String requestHash;

    @Column(name = "response", columnDefinition = "TEXT")
    private String response;

    @Column(name = "status_code", nullable = false)
    private Integer statusCode;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
        if (expiresAt == null) {
            // Default 24 hour expiration
            expiresAt = Instant.now().plusSeconds(24 * 60 * 60);
        }
    }
}
