package com.adila.paymentgateway.application.handlers;

import com.adila.paymentgateway.application.exception.SessionNotFoundException;
import com.adila.paymentgateway.domain.aggregates.PaymentSession;
import com.adila.paymentgateway.domain.repositories.PGSessionRepository;
import com.adila.paymentgateway.domain.valueobjects.SessionId;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Query handler for retrieving payment sessions.
 * Provides a clean application layer interface for session retrieval,
 * keeping the presentation layer decoupled from domain repositories.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class GetSessionHandler {

    private final PGSessionRepository sessionRepository;

    /**
     * Find a payment session by its ID.
     *
     * @param sessionId the session ID as string
     * @return the payment session
     * @throws SessionNotFoundException if session not found
     */
    public PaymentSession findById(String sessionId) {
        log.debug("Finding session by ID: {}", sessionId);

        SessionId id = SessionId.of(sessionId);
        return sessionRepository.findById(id)
                .orElseThrow(() -> new SessionNotFoundException(sessionId));
    }

    /**
     * Find a payment session by transaction ID.
     *
     * @param transactionId the transaction ID
     * @return the payment session
     * @throws SessionNotFoundException if session not found
     */
    public PaymentSession findByTransactionId(UUID transactionId) {
        log.debug("Finding session by transaction ID: {}", transactionId);

        return sessionRepository.findByTransactionId(transactionId)
                .orElseThrow(() -> new SessionNotFoundException("transaction:" + transactionId));
    }

    /**
     * Find a payment session by transaction ID string.
     *
     * @param transactionId the transaction ID as string
     * @return the payment session
     * @throws SessionNotFoundException if session not found
     */
    public PaymentSession findByTransactionId(String transactionId) {
        return findByTransactionId(UUID.fromString(transactionId));
    }

    /**
     * Check if a session exists by ID.
     *
     * @param sessionId the session ID
     * @return true if session exists
     */
    public boolean existsById(String sessionId) {
        SessionId id = SessionId.of(sessionId);
        return sessionRepository.findById(id).isPresent();
    }
}
