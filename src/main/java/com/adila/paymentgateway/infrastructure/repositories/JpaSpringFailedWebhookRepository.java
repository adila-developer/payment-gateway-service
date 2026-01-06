package com.adila.paymentgateway.infrastructure.repositories;

import com.adila.paymentgateway.infrastructure.persistence.FailedWebhookEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for failed webhooks.
 */
@Repository
public interface JpaSpringFailedWebhookRepository extends JpaRepository<FailedWebhookEntity, Long> {

    /**
     * Find by transmission ID.
     */
    Optional<FailedWebhookEntity> findByTransmissionId(String transmissionId);

    /**
     * Check if a webhook with this transmission ID already exists.
     */
    boolean existsByTransmissionId(String transmissionId);

    /**
     * Find webhooks that are due for retry.
     */
    @Query("SELECT f FROM FailedWebhookEntity f WHERE f.status = 'PENDING' AND f.nextRetryAt <= :now ORDER BY f.nextRetryAt")
    List<FailedWebhookEntity> findDueForRetry(Instant now);

    /**
     * Find all pending webhooks (not yet exhausted or resolved).
     */
    List<FailedWebhookEntity> findByStatusOrderByReceivedAtDesc(String status);

    /**
     * Count webhooks by status.
     */
    long countByStatus(String status);

    /**
     * Find webhooks by provider.
     */
    List<FailedWebhookEntity> findByProviderOrderByReceivedAtDesc(String provider);
}
