package com.adila.paymentgateway.infrastructure.audit;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Repository for audit log persistence.
 */
@Repository
public interface AuditLogRepository extends JpaRepository<AuditLogEntity, UUID> {

    /**
     * Find audit logs for a specific entity.
     */
    List<AuditLogEntity> findByEntityTypeAndEntityIdOrderByTimestampDesc(
            String entityType, String entityId);

    /**
     * Find audit logs by correlation ID for distributed tracing.
     */
    List<AuditLogEntity> findByCorrelationIdOrderByTimestampAsc(String correlationId);

    /**
     * Find recent failed attempts for monitoring.
     */
    @Query("SELECT a FROM AuditLogEntity a WHERE a.action = 'FAILED_ATTEMPT' " +
           "AND a.timestamp > :since ORDER BY a.timestamp DESC")
    List<AuditLogEntity> findRecentFailures(@Param("since") Instant since);

    /**
     * Find webhook audit logs by provider.
     */
    @Query("SELECT a FROM AuditLogEntity a WHERE a.entityType = 'Webhook' " +
           "AND a.provider = :provider AND a.timestamp > :since ORDER BY a.timestamp DESC")
    List<AuditLogEntity> findWebhookLogsByProvider(
            @Param("provider") String provider, @Param("since") Instant since);

    /**
     * Count failed operations by error code for metrics.
     */
    @Query("SELECT a.errorCode, COUNT(a) FROM AuditLogEntity a " +
           "WHERE a.action = 'FAILED_ATTEMPT' AND a.timestamp > :since " +
           "GROUP BY a.errorCode")
    List<Object[]> countFailuresByErrorCode(@Param("since") Instant since);
}
