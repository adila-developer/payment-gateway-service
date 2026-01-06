package com.adila.paymentgateway.domain.repositories;

import com.adila.paymentgateway.infrastructure.persistence.LinkingSessionEntity;

import java.util.List;
import java.util.Optional;

/**
 * Repository interface for LinkingSession.
 * Implementation in infrastructure layer.
 */
public interface LinkingSessionRepository {

    LinkingSessionEntity save(LinkingSessionEntity session);

    Optional<LinkingSessionEntity> findById(String sessionId);

    Optional<LinkingSessionEntity> findByTokenId(String tokenId);

    List<LinkingSessionEntity> findByUserId(String userId);

    Optional<LinkingSessionEntity> findPendingByUserId(String userId, String provider);

    void deleteById(String sessionId);
}
