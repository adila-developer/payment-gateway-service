package com.adila.paymentgateway.application.handlers;

import com.adila.paymentgateway.application.commands.CreatePGSessionForFundingCommand;
import com.adila.paymentgateway.application.exception.PaymentGatewayException;
import com.adila.paymentgateway.application.exception.ErrorCode;
import com.adila.paymentgateway.application.ports.DomainEventPublisher;
import com.adila.paymentgateway.application.ports.PayPalClientPort;
import com.adila.paymentgateway.application.ports.paypal.dto.CreateOrderRequest;
import com.adila.paymentgateway.application.ports.paypal.dto.CreateOrderResponse;
import com.adila.paymentgateway.domain.aggregates.PaymentSession;
import com.adila.paymentgateway.domain.repositories.PGSessionRepository;
import com.adila.paymentgateway.domain.valueobjects.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handler for creating payment gateway sessions for funding (deposits).
 * <p>
 * Flow:
 * 1. Check idempotency key
 * 2. Create PaymentSession aggregate
 * 3. Call PayPal to create order
 * 4. Persist session with provider order details
 * 5. Return approve URL for user redirect
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CreatePGSessionForFundingHandler {

    private final PGSessionRepository sessionRepository;
    private final PayPalClientPort payPalClient;
    private final DomainEventPublisher eventPublisher;

    /**
     * Handle funding session creation.
     */
    @Transactional
    public FundingSessionResult handle(CreatePGSessionForFundingCommand command) {
        log.info("Creating funding session for transaction: {}, provider: {}",
                command.getTransactionId(), command.getProvider());

        // 1. Check idempotency
        if (command.getIdempotencyKey() != null) {
            var existingSession = sessionRepository.findByIdempotencyKey(command.getIdempotencyKey());
            if (existingSession.isPresent()) {
                log.info("Found existing session for idempotency key: {}", command.getIdempotencyKey());
                return toResult(existingSession.get());
            }
        }

        // 2. Create PaymentSession aggregate
        PaymentSession session = PaymentSession.createForFunding(
                command.getTransactionId(),
                command.getWalletId(),
                command.getUserId(),
                command.getAmount(),
                command.getProvider(),
                command.getIdempotencyKey()
        );

        // 3. Route to appropriate provider
        switch (command.getProvider()) {
            case PAYPAL -> createPayPalOrder(session, command);
            case CARD -> throw new UnsupportedOperationException("Card payments not yet supported");
            case BANK -> throw new UnsupportedOperationException("Bank payments not yet supported");
            case MERCHANT -> throw new UnsupportedOperationException("Merchant payments not yet supported");
        }

        // 4. Persist session
        PaymentSession savedSession = sessionRepository.save(session);
        log.info("Created funding session: {}, approveUrl: {}",
                savedSession.getSessionId(), savedSession.getApproveUrl());

        return toResult(savedSession);
    }

    private void createPayPalOrder(PaymentSession session, CreatePGSessionForFundingCommand command) {
        try {
            CreateOrderRequest request = new CreateOrderRequest(
                    command.getTransactionId(),
                    command.getAmount(),
                    command.getReturnUrl(),
                    command.getCancelUrl()
            );

            CreateOrderResponse response = payPalClient.createOrder(request);

            // Update session with provider order details
            session.setProviderOrder(
                    ProviderOrderId.from(response.orderId()),
                    ApproveUrl.from(response.approveUrl())
            );

            log.debug("Created PayPal order: {}, status: {}", response.orderId(), response.status());

        } catch (Exception e) {
            log.error("Failed to create PayPal order for transaction: {}", command.getTransactionId(), e);
            session.markFailed(ReasonCode.PROVIDER_ERROR);
            throw new PaymentGatewayException(ErrorCode.PROVIDER_ERROR, "Failed to create PayPal order: " + e.getMessage(), e);
        }
    }

    private FundingSessionResult toResult(PaymentSession session) {
        return new FundingSessionResult(
                session.getSessionId(),
                session.getStatus(),
                session.getApproveUrl() != null ? session.getApproveUrl().value() : null,
                session.getProviderOrderId() != null ? session.getProviderOrderId().value() : null
        );
    }

    /**
     * Result of funding session creation.
     */
    public record FundingSessionResult(
            SessionId sessionId,
            Status status,
            String approveUrl,
            String providerOrderId
    ) {
    }
}
