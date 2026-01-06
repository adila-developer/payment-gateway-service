package com.adila.paymentgateway.domain.events;

import java.time.Instant;
import java.util.UUID;

/**
 * Base interface for all domain events.
 */
public interface DomainEvent {

    /**
     * Get the event type name.
     */
    String getEventType();

    /**
     * Get unique event identifier.
     */
    UUID getEventId();

    /**
     * Get when the event occurred.
     */
    Instant getOccurredAt();

    /**
     * Get the aggregate ID that raised this event.
     */
    String getAggregateId();
}
