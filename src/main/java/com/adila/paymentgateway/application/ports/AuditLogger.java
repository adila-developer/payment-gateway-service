package com.adila.paymentgateway.application.ports;

import java.util.UUID;

/**
 * Port for audit logging operations.
 * Captures all state changes for payment sessions and related entities.
 */
public interface AuditLogger {

    /**
     * Log entity creation.
     *
     * @param entityType Type of entity (e.g., "PaymentSession", "LinkingSession")
     * @param entityId   ID of the created entity
     * @param entity     The created entity (will be serialized to JSON)
     * @param userId     User who created the entity (null for system actions)
     */
    void logCreate(String entityType, UUID entityId, Object entity, UUID userId);

    /**
     * Log status change.
     *
     * @param entityType Type of entity
     * @param entityId   ID of the entity
     * @param oldStatus  Previous status
     * @param newStatus  New status
     * @param reason     Reason for the change (optional)
     * @param userId     User who made the change (null for system actions)
     */
    void logStatusChange(String entityType, UUID entityId, String oldStatus,
                         String newStatus, String reason, UUID userId);

    /**
     * Log failed operation attempt.
     *
     * @param entityType Type of entity
     * @param entityId   ID of the entity
     * @param reason     Reason for failure
     * @param errorCode  Error code (e.g., "PG-3001")
     * @param userId     User who attempted the operation (null for system actions)
     */
    void logFailedAttempt(String entityType, UUID entityId, String reason,
                          String errorCode, UUID userId);

    /**
     * Log webhook received.
     *
     * @param webhookId    Webhook transmission ID
     * @param provider     Provider name (e.g., "PAYPAL")
     * @param eventType    Webhook event type
     * @param success      Whether processing was successful
     * @param errorMessage Error message if failed (null if successful)
     */
    void logWebhookReceived(String webhookId, String provider, String eventType,
                            boolean success, String errorMessage);

    /**
     * Log provider interaction.
     *
     * @param operation   Operation name (e.g., "CREATE_ORDER", "CAPTURE_ORDER")
     * @param provider    Provider name
     * @param sessionId   Related session ID
     * @param success     Whether the operation was successful
     * @param duration    Duration in milliseconds
     * @param errorCode   Error code if failed (null if successful)
     */
    void logProviderInteraction(String operation, String provider, UUID sessionId,
                                boolean success, long duration, String errorCode);
}
