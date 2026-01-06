package com.adila.paymentgateway.infrastructure.repositories;

import com.adila.paymentgateway.infrastructure.persistence.LinkingSessionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for LinkingSessionEntity.
 */
@Repository
public interface JpaSpringLinkingSessionRepository extends JpaRepository<LinkingSessionEntity, String> {

    Optional<LinkingSessionEntity> findByTokenId(String tokenId);

    List<LinkingSessionEntity> findByUserId(String userId);

    @Query("SELECT l FROM LinkingSessionEntity l WHERE l.userId = :userId AND l.provider = :provider AND l.status = 'PENDING'")
    Optional<LinkingSessionEntity> findPendingByUserIdAndProvider(@Param("userId") String userId, @Param("provider") String provider);
}
