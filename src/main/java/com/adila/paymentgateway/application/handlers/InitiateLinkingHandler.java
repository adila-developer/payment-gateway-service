package com.adila.paymentgateway.application.handlers;

import com.adila.paymentgateway.application.ports.PayPalClientPort;
import com.adila.paymentgateway.application.ports.paypal.dto.BillingAgreementTokenResponse;
import com.adila.paymentgateway.application.ports.paypal.dto.CreateBillingAgreementRequest;
import com.adila.paymentgateway.domain.repositories.LinkingSessionRepository;
import com.adila.paymentgateway.domain.valueobjects.ReturnUrl;
import com.adila.paymentgateway.infrastructure.persistence.LinkingSessionEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Handler for initiating PayPal account linking.
 * Creates a billing agreement token and returns an approval URL.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class InitiateLinkingHandler {

    private final PayPalClientPort payPalClient;
    private final LinkingSessionRepository linkingSessionRepository;

    private static final long SESSION_TTL_MINUTES = 15;

    @Transactional
    public LinkingInitiationResult handle(InitiateLinkingCommand command) {
        log.info("Initiating PayPal account linking for user: {}", command.userId());

        // Check for existing pending session
        var existingSession = linkingSessionRepository.findPendingByUserId(
                command.userId().toString(), "PAYPAL");
        if (existingSession.isPresent()) {
            LinkingSessionEntity session = existingSession.get();
            if (session.getExpiresAt() != null && session.getExpiresAt().isAfter(Instant.now())) {
                log.info("Found existing pending linking session: {}", session.getSessionId());
                return new LinkingInitiationResult(
                        session.getSessionId(),
                        session.getApproveUrl(),
                        session.getExpiresAt()
                );
            } else {
                // Expired session, delete it
                linkingSessionRepository.deleteById(session.getSessionId());
            }
        }

        // Create billing agreement token with PayPal
        BillingAgreementTokenResponse tokenResponse = payPalClient.createBillingAgreementToken(
                new CreateBillingAgreementRequest(
                        command.userId(),
                        command.returnUrl(),
                        command.cancelUrl(),
                        "Adila Wallet - PayPal Account Linking"
                )
        );

        // Create linking session
        String sessionId = UUID.randomUUID().toString();
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(SESSION_TTL_MINUTES * 60);

        LinkingSessionEntity session = new LinkingSessionEntity();
        session.setSessionId(sessionId);
        session.setUserId(command.userId().toString());
        session.setProvider("PAYPAL");
        session.setTokenId(tokenResponse.tokenId());
        session.setApproveUrl(tokenResponse.approveUrl());
        session.setStatus("PENDING");
        session.setCreatedAt(now);
        session.setExpiresAt(expiresAt);

        linkingSessionRepository.save(session);

        log.info("Created linking session: sessionId={}, tokenId={}", sessionId, tokenResponse.tokenId());

        return new LinkingInitiationResult(sessionId, tokenResponse.approveUrl(), expiresAt);
    }

    public record InitiateLinkingCommand(
            UUID userId,
            ReturnUrl returnUrl,
            ReturnUrl cancelUrl
    ) {
    }

    public record LinkingInitiationResult(
            String sessionId,
            String approveUrl,
            Instant expiresAt
    ) {
    }
}
