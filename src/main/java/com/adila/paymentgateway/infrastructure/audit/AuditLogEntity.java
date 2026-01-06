package com.adila.paymentgateway.infrastructure.audit;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

/**
 * Entity representing an audit log entry for payment gateway operations.
 * <p>
 * Captures:
 * - Session lifecycle events (create, status changes, expiration)
 * - Provider interactions (API calls, responses)
 * - Webhook processing events
 * - Failed operation attempts
 */
@Entity
@Table(name = "audit_logs",
    indexes = {
        @Index(name = "idx_pg_audit_entity", columnList = "entity_type, entity_id"),
        @Index(name = "idx_pg_audit_timestamp", columnList = "timestamp"),
        @Index(name = "idx_pg_audit_action", columnList = "action"),
        @Index(name = "idx_pg_audit_correlation", columnList = "correlation_id"),
        @Index(name = "idx_pg_audit_provider", columnList = "provider")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /**
     * Type of entity being audited (e.g., "PaymentSession", "LinkingSession", "Webhook")
     */
    @Column(name = "entity_type", nullable = false, length = 100)
    private String entityType;

    /**
     * ID of the entity being audited (UUID format stored as string for flexibility)
     */
    @Column(name = "entity_id", length = 100)
    private String entityId;

    /**
     * Type of action performed
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "action", nullable = false, length = 50)
    private AuditAction action;

    /**
     * User who performed the action (null for system/webhook actions)
     */
    @Column(name = "user_id")
    private UUID userId;

    /**
     * Payment provider involved (e.g., "PAYPAL", "STRIPE")
     */
    @Column(name = "provider", length = 50)
    private String provider;

    /**
     * State after the change (JSON)
     */
    @Column(name = "new_state", columnDefinition = "TEXT")
    private String newState;

    /**
     * For status changes, the old status value
     */
    @Column(name = "old_status", length = 50)
    private String oldStatus;

    /**
     * For status changes, the new status value
     */
    @Column(name = "new_status", length = 50)
    private String newStatus;

    /**
     * Reason for the change or failure
     */
    @Column(name = "reason", length = 1000)
    private String reason;

    /**
     * Error code if operation failed (e.g., "PG-3001")
     */
    @Column(name = "error_code", length = 20)
    private String errorCode;

    /**
     * Duration of operation in milliseconds (for provider interactions)
     */
    @Column(name = "duration_ms")
    private Long durationMs;

    /**
     * Whether the operation was successful
     */
    @Column(name = "success")
    private Boolean success;

    /**
     * IP address of the requester
     */
    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    /**
     * User agent of the requester
     */
    @Column(name = "user_agent", length = 500)
    private String userAgent;

    /**
     * Correlation ID for distributed tracing
     */
    @Column(name = "correlation_id", length = 100)
    private String correlationId;

    /**
     * Timestamp of the audit event
     */
    @Column(name = "timestamp", nullable = false)
    private Instant timestamp;

    @PrePersist
    protected void onCreate() {
        if (timestamp == null) {
            timestamp = Instant.now();
        }
    }
}
