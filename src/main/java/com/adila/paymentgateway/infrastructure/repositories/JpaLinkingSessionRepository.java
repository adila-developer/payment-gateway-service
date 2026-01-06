package com.adila.paymentgateway.infrastructure.repositories;

import com.adila.paymentgateway.domain.repositories.LinkingSessionRepository;
import com.adila.paymentgateway.infrastructure.persistence.LinkingSessionEntity;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * JPA implementation of LinkingSessionRepository.
 */
@Repository
@RequiredArgsConstructor
public class JpaLinkingSessionRepository implements LinkingSessionRepository {

    private final JpaSpringLinkingSessionRepository springRepository;

    @Override
    public LinkingSessionEntity save(LinkingSessionEntity session) {
        return springRepository.save(session);
    }

    @Override
    public Optional<LinkingSessionEntity> findById(String sessionId) {
        return springRepository.findById(sessionId);
    }

    @Override
    public Optional<LinkingSessionEntity> findByTokenId(String tokenId) {
        return springRepository.findByTokenId(tokenId);
    }

    @Override
    public List<LinkingSessionEntity> findByUserId(String userId) {
        return springRepository.findByUserId(userId);
    }

    @Override
    public Optional<LinkingSessionEntity> findPendingByUserId(String userId, String provider) {
        return springRepository.findPendingByUserIdAndProvider(userId, provider);
    }

    @Override
    public void deleteById(String sessionId) {
        springRepository.deleteById(sessionId);
    }
}
