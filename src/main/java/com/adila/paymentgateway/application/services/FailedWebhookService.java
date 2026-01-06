package com.adila.paymentgateway.application.services;

import com.adila.paymentgateway.infrastructure.persistence.FailedWebhookEntity;
import com.adila.paymentgateway.infrastructure.repositories.JpaSpringFailedWebhookRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Service for managing failed webhooks (dead letter queue).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class FailedWebhookService {

    private static final int DEFAULT_MAX_RETRIES = 5;

    private final JpaSpringFailedWebhookRepository repository;

    /**
     * Record a failed webhook for later retry.
     *
     * @param transmissionId The webhook transmission ID
     * @param provider       The payment provider
     * @param payload        The raw webhook payload
     * @param errorMessage   The error message
     * @param errorCode      The error code (if available)
     * @param retryable      Whether this failure is retryable
     */
    @Transactional
    public void recordFailure(String transmissionId, String provider, String payload,
                              String errorMessage, String errorCode, boolean retryable) {

        // Check if we already have this webhook
        if (repository.existsByTransmissionId(transmissionId)) {
            log.debug("Failed webhook already recorded: transmissionId={}", transmissionId);
            return;
        }

        FailedWebhookEntity entity = FailedWebhookEntity.builder()
                .transmissionId(transmissionId)
                .provider(provider)
                .payload(payload)
                .errorMessage(truncate(errorMessage, 2000))
                .errorCode(errorCode)
                .retryable(retryable)
                .retryCount(0)
                .maxRetries(retryable ? DEFAULT_MAX_RETRIES : 0)
                .status("PENDING")
                .receivedAt(Instant.now())
                .build();

        if (retryable) {
            // Schedule first retry in 1 minute
            entity.setNextRetryAt(Instant.now().plusSeconds(60));
        }

        repository.save(entity);

        log.info("Recorded failed webhook: transmissionId={}, provider={}, retryable={}, errorCode={}",
                transmissionId, provider, retryable, errorCode);
    }

    /**
     * Get count of pending failed webhooks.
     */
    public long getPendingCount() {
        return repository.countByStatus("PENDING");
    }

    /**
     * Get count of exhausted (max retries reached) webhooks.
     */
    public long getExhaustedCount() {
        return repository.countByStatus("EXHAUSTED");
    }

    private String truncate(String str, int maxLength) {
        if (str == null) {
            return null;
        }
        return str.length() <= maxLength ? str : str.substring(0, maxLength - 3) + "...";
    }
}
