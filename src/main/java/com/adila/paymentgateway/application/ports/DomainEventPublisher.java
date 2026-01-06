package com.adila.paymentgateway.application.ports;

import com.adila.paymentgateway.domain.events.DomainEvent;

import java.util.List;

/**
 * Port interface for publishing domain events.
 * Implementation uses transactional outbox pattern.
 */
public interface DomainEventPublisher {

    /**
     * Publish a single domain event.
     * Event is written to outbox table for reliable delivery.
     */
    void publish(DomainEvent event);

    /**
     * Publish multiple domain events.
     */
    void publishAll(List<? extends DomainEvent> events);
}
