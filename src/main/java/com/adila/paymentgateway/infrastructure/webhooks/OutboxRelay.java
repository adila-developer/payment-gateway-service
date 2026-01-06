package com.adila.paymentgateway.infrastructure.webhooks;

import com.adila.paymentgateway.infrastructure.persistence.OutboxEntity;
import com.adila.paymentgateway.infrastructure.repositories.JpaSpringOutboxRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Outbox relay - polls outbox table and publishes events to Kafka.
 * Implements transactional outbox pattern for reliable event delivery.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class OutboxRelay {

    private final JpaSpringOutboxRepository outboxRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Value("${kafka.topics.payment-gateway-events:payment-gateway.events}")
    private String eventsTopic;

    @Value("${outbox.relay.batch-size:100}")
    private int batchSize;

    /**
     * Poll outbox and publish events to Kafka.
     * Runs every second by default.
     */
    @Scheduled(fixedDelayString = "${outbox.relay.interval-ms:1000}")
    @Transactional
    public void relayEvents() {
        List<OutboxEntity> unpublished = outboxRepository.findUnpublishedWithLimit(batchSize);

        if (unpublished.isEmpty()) {
            return;
        }

        log.debug("Relaying {} events from outbox", unpublished.size());

        for (OutboxEntity event : unpublished) {
            try {
                // Use aggregate ID as partition key for ordering
                kafkaTemplate.send(eventsTopic, event.getAggregateId(), event.getPayload())
                        .whenComplete((result, ex) -> {
                            if (ex != null) {
                                log.error("Failed to publish event to Kafka: eventId={}, type={}",
                                        event.getId(), event.getEventType(), ex);
                            } else {
                                log.debug("Event published to Kafka: eventId={}, type={}, partition={}, offset={}",
                                        event.getId(),
                                        event.getEventType(),
                                        result.getRecordMetadata().partition(),
                                        result.getRecordMetadata().offset());
                            }
                        });

                // Mark as published
                event.markPublished();
                outboxRepository.save(event);

            } catch (Exception e) {
                log.error("Error publishing event: eventId={}, type={}",
                        event.getId(), event.getEventType(), e);
                // Don't mark as published - will retry on next poll
            }
        }
    }

    /**
     * Cleanup old published events.
     * Runs daily.
     */
    @Scheduled(cron = "${outbox.cleanup.cron:0 0 2 * * ?}")
    @Transactional
    public void cleanupOldEvents() {
        // Keep published events for 7 days
        Instant cutoff = Instant.now().minusSeconds(7 * 24 * 60 * 60);
        int deleted = outboxRepository.deletePublishedBefore(cutoff);
        if (deleted > 0) {
            log.info("Cleaned up {} old outbox events", deleted);
        }
    }
}
