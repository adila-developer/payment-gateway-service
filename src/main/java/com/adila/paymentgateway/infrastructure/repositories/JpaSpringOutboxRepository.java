package com.adila.paymentgateway.infrastructure.repositories;

import com.adila.paymentgateway.infrastructure.persistence.OutboxEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

/**
 * Spring Data JPA repository for OutboxEntity.
 */
@Repository
public interface JpaSpringOutboxRepository extends JpaRepository<OutboxEntity, String> {

    @Query("SELECT o FROM OutboxEntity o WHERE o.publishedAt IS NULL ORDER BY o.createdAt ASC")
    List<OutboxEntity> findUnpublishedOrderByCreatedAtAsc();

    @Query("SELECT o FROM OutboxEntity o WHERE o.publishedAt IS NULL ORDER BY o.createdAt ASC LIMIT :limit")
    List<OutboxEntity> findUnpublishedWithLimit(@Param("limit") int limit);

    @Modifying
    @Query("DELETE FROM OutboxEntity o WHERE o.publishedAt IS NOT NULL AND o.publishedAt < :cutoff")
    int deletePublishedBefore(@Param("cutoff") Instant cutoff);
}
