package com.adila.paymentgateway.infrastructure.repositories;

import com.adila.paymentgateway.infrastructure.persistence.WebhookDeliveryLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for WebhookDeliveryLogEntity.
 */
@Repository
public interface JpaSpringWebhookInboxRepository extends JpaRepository<WebhookDeliveryLogEntity, Long> {

    boolean existsByDedupKey(String dedupKey);

    Optional<WebhookDeliveryLogEntity> findByDedupKey(String dedupKey);

    List<WebhookDeliveryLogEntity> findByProviderAndReceivedAtAfterOrderByReceivedAtDesc(
            String provider, Instant since);

    @Modifying
    @Query("DELETE FROM WebhookDeliveryLogEntity w WHERE w.receivedAt < :cutoff")
    int deleteByReceivedAtBefore(@Param("cutoff") Instant cutoff);
}
