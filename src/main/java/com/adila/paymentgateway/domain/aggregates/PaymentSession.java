package com.adila.paymentgateway.domain.aggregates;

import com.adila.paymentgateway.domain.entities.RedirectStep;
import com.adila.paymentgateway.domain.entities.ThreeDSChallenge;
import com.adila.paymentgateway.domain.events.*;
import com.adila.paymentgateway.domain.valueobjects.*;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * PaymentSession Aggregate Root.
 * <p>
 * Encapsulates a single provider flow (e.g., 3DS or PayPal approval) until terminal outcome.
 * Normalizes intermediate and final statuses.
 * <p>
 * State Machine:
 * CREATED -> PENDING_REDIRECT -> AUTHORIZED -> SETTLED
 *                             -> FAILED
 */
@Getter
@Builder
public class PaymentSession {

    /**
     * Unique session identifier.
     */
    private final SessionId sessionId;

    /**
     * Payment provider (PAYPAL, CARD, BANK).
     */
    private final ProviderType provider;

    /**
     * Transaction ID from Transaction Management service.
     */
    private final UUID transactionId;

    /**
     * Customer's wallet ID.
     */
    private final UUID walletId;

    /**
     * Customer's user ID.
     */
    private final UUID userId;

    /**
     * Payment amount in minor units (cents).
     */
    private final Money amount;

    /**
     * Current session status.
     */
    private Status status;

    /**
     * Provider-specific order/transaction ID.
     */
    private ProviderOrderId providerOrderId;

    /**
     * URL where user approves payment.
     */
    private ApproveUrl approveUrl;

    /**
     * Provider reference IDs (authorization, capture, etc.).
     */
    private ProviderRef providerRef;

    /**
     * Failure reason code (if failed).
     */
    private ReasonCode failureReason;

    /**
     * Client-provided idempotency key.
     */
    private final IdempotencyKey idempotencyKey;

    /**
     * Redirect step for user redirection.
     */
    private RedirectStep redirectStep;

    /**
     * 3DS challenge data (for card payments).
     */
    private ThreeDSChallenge threeDSChallenge;

    /**
     * When the session was created.
     */
    private final Instant createdAt;

    /**
     * When the session was last updated.
     */
    private Instant updatedAt;

    /**
     * Version for optimistic locking.
     */
    private Long version;

    /**
     * Domain events raised by this aggregate.
     */
    @Builder.Default
    private final List<Object> domainEvents = new ArrayList<>();

    // ==================== Factory Methods ====================

    /**
     * Create a new payment session for funding (deposit).
     */
    public static PaymentSession createForFunding(
            UUID transactionId,
            UUID walletId,
            UUID userId,
            Money amount,
            ProviderType provider,
            IdempotencyKey idempotencyKey) {

        return PaymentSession.builder()
                .sessionId(SessionId.generate())
                .transactionId(transactionId)
                .walletId(walletId)
                .userId(userId)
                .amount(amount)
                .provider(provider)
                .status(Status.CREATED)
                .idempotencyKey(idempotencyKey)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .domainEvents(new ArrayList<>())
                .build();
    }

    // ==================== State Transitions ====================

    /**
     * Set provider order details after creating order with provider.
     * Transitions: CREATED -> PENDING_REDIRECT
     */
    public void setProviderOrder(ProviderOrderId orderId, ApproveUrl approveUrl) {
        validateState(Status.CREATED, "set provider order");

        this.providerOrderId = orderId;
        this.approveUrl = approveUrl;
        this.redirectStep = RedirectStep.get(approveUrl.value(), Instant.now().plusSeconds(3600));
        this.status = Status.PENDING_REDIRECT;
        this.updatedAt = Instant.now();
    }

    /**
     * Mark as authorized after user approves payment.
     * Transitions: PENDING_REDIRECT -> AUTHORIZED
     */
    public void markAuthorized(ProviderRef providerRef) {
        validateState(Status.PENDING_REDIRECT, "mark authorized");

        this.providerRef = providerRef;
        this.status = Status.AUTHORIZED;
        this.updatedAt = Instant.now();

        domainEvents.add(ProviderAuthorizationHeld.create(
                sessionId,
                transactionId,
                providerRef,
                Instant.now()
        ));
    }

    /**
     * Mark as settled after successful capture.
     * Transitions: AUTHORIZED -> SETTLED
     */
    public void markSettled(ProviderRef captureRef) {
        validateState(Status.AUTHORIZED, "mark settled");

        this.providerRef = captureRef;
        this.status = Status.SETTLED;
        this.updatedAt = Instant.now();

        domainEvents.add(ProviderCaptureSucceeded.create(
                sessionId,
                transactionId,
                captureRef,
                amount,
                Instant.now()
        ));
    }

    /**
     * Mark session as settled directly from callback (combined auth+capture).
     * Used when provider auto-captures (e.g., PayPal with CAPTURE intent).
     * Transitions: PENDING_REDIRECT -> SETTLED
     */
    public void markSettledFromCallback(ProviderRef providerRef) {
        if (status != Status.PENDING_REDIRECT && status != Status.AUTHORIZED) {
            throw new IllegalStateException(
                    "Cannot mark settled from callback in status: " + status);
        }

        this.providerRef = providerRef;
        this.status = Status.SETTLED;
        this.updatedAt = Instant.now();

        domainEvents.add(PGSettlementConfirmed.create(
                sessionId,
                transactionId,
                walletId,
                provider,
                providerRef,
                amount,
                Instant.now()
        ));
    }

    /**
     * Mark as failed with reason.
     * Can transition from any non-terminal state.
     */
    public void markFailed(ReasonCode reason) {
        if (status.isTerminal()) {
            throw new IllegalStateException("Cannot fail session in terminal status: " + status);
        }

        this.failureReason = reason;
        this.status = Status.FAILED;
        this.updatedAt = Instant.now();

        domainEvents.add(ProviderFailed.create(
                sessionId,
                transactionId,
                reason,
                Instant.now()
        ));
    }

    // ==================== 3DS Support (Future) ====================

    /**
     * Set 3DS challenge data.
     * Transitions: CREATED -> PENDING_3DS
     */
    public void set3DSChallenge(ThreeDSChallenge challenge) {
        validateState(Status.CREATED, "set 3DS challenge");

        this.threeDSChallenge = challenge;
        this.status = Status.PENDING_3DS;
        this.updatedAt = Instant.now();
    }

    /**
     * Complete 3DS challenge.
     * Transitions: PENDING_3DS -> AUTHORIZED
     */
    public void complete3DSChallenge(String result, ProviderRef providerRef) {
        validateState(Status.PENDING_3DS, "complete 3DS challenge");

        if (threeDSChallenge != null) {
            threeDSChallenge.complete(result);
        }
        this.providerRef = providerRef;
        this.status = Status.AUTHORIZED;
        this.updatedAt = Instant.now();

        domainEvents.add(ProviderAuthorizationHeld.create(
                sessionId,
                transactionId,
                providerRef,
                Instant.now()
        ));
    }

    // ==================== Query Methods ====================

    /**
     * Check if session can be captured.
     */
    public boolean canCapture() {
        return status.canCapture();
    }

    /**
     * Check if session is in terminal state.
     */
    public boolean isTerminal() {
        return status.isTerminal();
    }

    /**
     * Check if session is successful.
     */
    public boolean isSuccess() {
        return status.isSuccess();
    }

    /**
     * Check if redirect has expired.
     */
    public boolean isRedirectExpired() {
        return redirectStep != null && redirectStep.isExpired();
    }

    /**
     * Clear domain events after publishing.
     */
    public void clearDomainEvents() {
        domainEvents.clear();
    }

    // ==================== Private Methods ====================

    private void validateState(Status expectedStatus, String operation) {
        if (this.status != expectedStatus) {
            throw new IllegalStateException(
                    String.format("Cannot %s in status %s, expected %s",
                            operation, this.status, expectedStatus));
        }
    }
}
