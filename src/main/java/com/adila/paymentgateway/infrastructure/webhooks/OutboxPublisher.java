package com.adila.paymentgateway.infrastructure.webhooks;

import com.adila.paymentgateway.application.ports.DomainEventPublisher;
import com.adila.paymentgateway.domain.events.DomainEvent;
import com.adila.paymentgateway.infrastructure.persistence.OutboxEntity;
import com.adila.paymentgateway.infrastructure.repositories.JpaSpringOutboxRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Outbox publisher - writes domain events to outbox table.
 * Events are picked up by OutboxRelay and published to Kafka.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class OutboxPublisher implements DomainEventPublisher {

    private final JpaSpringOutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;

    @Override
    public void publish(DomainEvent event) {
        try {
            OutboxEntity outboxEntity = OutboxEntity.builder()
                    .id(UUID.randomUUID().toString())
                    .eventType(event.getEventType())
                    .aggregateId(event.getAggregateId())
                    .payload(objectMapper.writeValueAsString(event))
                    .build();

            outboxRepository.save(outboxEntity);
            log.debug("Event written to outbox: type={}, aggregateId={}",
                    event.getEventType(), event.getAggregateId());

        } catch (JsonProcessingException e) {
            log.error("Failed to serialize event for outbox: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to serialize event", e);
        }
    }

    @Override
    public void publishAll(List<? extends DomainEvent> events) {
        events.forEach(this::publish);
    }
}
