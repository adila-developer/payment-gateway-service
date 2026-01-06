package com.adila.paymentgateway.infrastructure.persistence;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * JPA entity for webhook delivery logs.
 */
@Entity
@Table(name = "webhook_delivery_log", indexes = {
        @Index(name = "idx_webhook_provider", columnList = "provider"),
        @Index(name = "idx_webhook_received", columnList = "received_at")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WebhookDeliveryLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "provider", length = 16, nullable = false)
    private String provider;

    @Column(name = "dedup_key", length = 128, nullable = false, unique = true)
    private String dedupKey;

    @Column(name = "signature_ok", nullable = false)
    private Boolean signatureOk;

    @Column(name = "skew_seconds", nullable = false)
    private Integer skewSeconds;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    @Column(name = "processed_at")
    private Instant processedAt;

    @Column(name = "http_status")
    private Integer httpStatus;

    @PrePersist
    protected void onCreate() {
        if (receivedAt == null) {
            receivedAt = Instant.now();
        }
    }
}
