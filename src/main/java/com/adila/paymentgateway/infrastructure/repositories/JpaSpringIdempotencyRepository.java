package com.adila.paymentgateway.infrastructure.repositories;

import com.adila.paymentgateway.infrastructure.persistence.IdempotencyRecordEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;

/**
 * Spring Data JPA repository for IdempotencyRecordEntity.
 */
@Repository
public interface JpaSpringIdempotencyRepository extends JpaRepository<IdempotencyRecordEntity, String> {

    @Modifying
    @Query("DELETE FROM IdempotencyRecordEntity i WHERE i.expiresAt < :now")
    int deleteByExpiresAtBefore(@Param("now") Instant now);
}
