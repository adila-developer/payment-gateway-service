package com.adila.paymentgateway.infrastructure.repositories;

import com.adila.paymentgateway.domain.entities.WebhookDeliveryLog;
import com.adila.paymentgateway.domain.repositories.WebhookInboxRepository;
import com.adila.paymentgateway.domain.valueobjects.DedupKey;
import com.adila.paymentgateway.domain.valueobjects.ProviderType;
import com.adila.paymentgateway.infrastructure.persistence.WebhookDeliveryLogEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * JPA implementation of WebhookInboxRepository.
 */
@Repository
@RequiredArgsConstructor
public class JpaWebhookInboxRepository implements WebhookInboxRepository {

    private final JpaSpringWebhookInboxRepository springRepository;

    @Override
    public WebhookDeliveryLog save(WebhookDeliveryLog log) {
        WebhookDeliveryLogEntity entity = toEntity(log);
        WebhookDeliveryLogEntity saved = springRepository.save(entity);
        return toDomain(saved);
    }

    @Override
    public boolean existsByDedupKey(DedupKey dedupKey) {
        return springRepository.existsByDedupKey(dedupKey.value());
    }

    @Override
    public Optional<WebhookDeliveryLog> findByDedupKey(DedupKey dedupKey) {
        return springRepository.findByDedupKey(dedupKey.value())
                .map(this::toDomain);
    }

    @Override
    public List<WebhookDeliveryLog> findRecentByProvider(ProviderType provider, Instant since) {
        return springRepository.findByProviderAndReceivedAtAfterOrderByReceivedAtDesc(
                        provider.name(), since)
                .stream()
                .map(this::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public int deleteOlderThan(Instant cutoff) {
        return springRepository.deleteByReceivedAtBefore(cutoff);
    }

    private WebhookDeliveryLogEntity toEntity(WebhookDeliveryLog log) {
        return WebhookDeliveryLogEntity.builder()
                .id(log.getId())
                .provider(log.getProvider().name())
                .dedupKey(log.getDedupKey().value())
                .signatureOk(log.isSignatureOk())
                .skewSeconds(log.getSkewSeconds())
                .receivedAt(log.getReceivedAt())
                .processedAt(log.getProcessedAt())
                .httpStatus(log.getHttpStatus())
                .build();
    }

    private WebhookDeliveryLog toDomain(WebhookDeliveryLogEntity entity) {
        WebhookDeliveryLog log = WebhookDeliveryLog.builder()
                .id(entity.getId())
                .provider(ProviderType.valueOf(entity.getProvider()))
                .dedupKey(new DedupKey(entity.getDedupKey()))
                .signatureOk(entity.getSignatureOk())
                .skewSeconds(entity.getSkewSeconds())
                .receivedAt(entity.getReceivedAt())
                .build();

        if (entity.getProcessedAt() != null && entity.getHttpStatus() != null) {
            log.markProcessed(entity.getHttpStatus());
        }

        return log;
    }
}
