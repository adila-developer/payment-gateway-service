package com.adila.paymentgateway.application.handlers;

import com.adila.paymentgateway.application.exception.LinkingException;
import com.adila.paymentgateway.application.ports.PayPalClientPort;
import com.adila.paymentgateway.application.ports.paypal.dto.BillingAgreement;
import com.adila.paymentgateway.domain.repositories.LinkingSessionRepository;
import com.adila.paymentgateway.infrastructure.persistence.LinkingSessionEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Handler for completing PayPal account linking after user approval.
 * Executes the billing agreement and stores the billing agreement ID.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CompleteLinkingHandler {

    private final PayPalClientPort payPalClient;
    private final LinkingSessionRepository linkingSessionRepository;

    @Transactional
    public LinkingCompletionResult handle(CompleteLinkingCommand command) {
        log.info("Completing PayPal account linking: sessionId={}, token={}",
                command.sessionId(), command.token());

        // Find the linking session
        LinkingSessionEntity session = linkingSessionRepository.findById(command.sessionId())
                .orElseThrow(() -> new LinkingException.SessionNotFound(command.sessionId()));

        // Validate session state
        if (!"PENDING".equals(session.getStatus())) {
            throw new LinkingException.InvalidState(command.sessionId(), session.getStatus());
        }

        // Check expiration
        if (session.getExpiresAt() != null && session.getExpiresAt().isBefore(Instant.now())) {
            session.setStatus("EXPIRED");
            linkingSessionRepository.save(session);
            throw new LinkingException.SessionExpired(command.sessionId());
        }

        // Validate token matches
        if (!command.token().equals(session.getTokenId())) {
            throw new LinkingException.InvalidToken(command.sessionId());
        }

        try {
            // Execute billing agreement with PayPal
            BillingAgreement agreement = payPalClient.executeBillingAgreement(command.token());

            // Update session with agreement details
            session.setBillingAgreementId(agreement.billingAgreementId());
            session.setPayerId(agreement.payerId());
            session.setPayerEmail(agreement.payerEmail());
            session.setStatus("COMPLETED");
            session.setCompletedAt(Instant.now());

            linkingSessionRepository.save(session);

            log.info("PayPal account linking completed: billingAgreementId={}, payerEmail={}",
                    agreement.billingAgreementId(), agreement.payerEmail());

            return new LinkingCompletionResult(
                    agreement.billingAgreementId(),
                    agreement.payerId(),
                    agreement.payerEmail(),
                    agreement.status()
            );

        } catch (LinkingException e) {
            // Re-throw our own exceptions
            throw e;
        } catch (Exception e) {
            log.error("Failed to execute billing agreement: sessionId={}, error={}",
                    command.sessionId(), e.getMessage(), e);
            session.setStatus("FAILED");
            linkingSessionRepository.save(session);
            throw new LinkingException.ExecutionFailed(command.sessionId(), e);
        }
    }

    public record CompleteLinkingCommand(
            String sessionId,
            String token
    ) {
    }

    public record LinkingCompletionResult(
            String billingAgreementId,
            String payerId,
            String payerEmail,
            String status
    ) {
    }
}
