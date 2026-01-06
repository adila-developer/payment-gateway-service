package com.adila.paymentgateway.infrastructure.audit;

/**
 * Types of audit actions for payment gateway operations.
 */
public enum AuditAction {
    /**
     * Entity was created (e.g., new payment session)
     */
    CREATE,

    /**
     * Entity status changed (e.g., PENDING -> AUTHORIZED)
     */
    STATUS_CHANGE,

    /**
     * Failed operation attempt (e.g., payment declined)
     */
    FAILED_ATTEMPT,

    /**
     * Webhook received from provider
     */
    WEBHOOK_RECEIVED,

    /**
     * Provider API interaction (e.g., PayPal API call)
     */
    PROVIDER_INTERACTION,

    /**
     * Entity was updated
     */
    UPDATE,

    /**
     * Entity was deleted or expired
     */
    DELETE
}
