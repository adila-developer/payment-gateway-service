package com.adila.paymentgateway.presentation.controllers;

import com.adila.paymentgateway.application.commands.CreatePGSessionForFundingCommand;
import com.adila.paymentgateway.application.handlers.*;
import com.adila.paymentgateway.domain.aggregates.PaymentSession;
import com.adila.paymentgateway.domain.valueobjects.IdempotencyKey;
import com.adila.paymentgateway.domain.valueobjects.Money;
import com.adila.paymentgateway.domain.valueobjects.ProviderType;
import com.adila.paymentgateway.domain.valueobjects.ReturnUrl;
import com.adila.paymentgateway.presentation.dtos.*;
import com.adila.paymentgateway.presentation.mappers.PaymentSessionDtoMapper;

import java.util.UUID;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for payment gateway operations.
 * Handles funding session creation, payment capture, account linking, and reference transactions.
 */
@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
@Slf4j
public class PaymentGatewayController {

    private final CreatePGSessionForFundingHandler createSessionHandler;
    private final GetSessionHandler getSessionHandler;
    private final PaymentSessionDtoMapper sessionDtoMapper;
    private final InitiateLinkingHandler initiateLinkingHandler;
    private final CompleteLinkingHandler completeLinkingHandler;
    private final ReferenceTransactionHandler referenceTransactionHandler;

    /**
     * Initiates a payment with the payment gateway.
     * This endpoint is called by Transaction Management Service.
     * Returns provider reference and redirect URL.
     */
    @PostMapping("/initiate")
    public ResponseEntity<PaymentInitiationResponse> initiatePayment(
            @Valid @RequestBody PaymentInitiationRequest request) {

        log.info("Initiating payment: transactionId={}, provider={}, amount={} {}",
                request.getTransactionId(), request.getProvider(),
                request.getAmount(), request.getCurrencyCode());

        // Convert to internal command
        CreatePGSessionForFundingCommand command = CreatePGSessionForFundingCommand.builder()
                .transactionId(UUID.fromString(request.getTransactionId()))
                .walletId(UUID.fromString(request.getWalletId()))
                .userId(request.getUserId() != null ? UUID.fromString(request.getUserId()) : null)
                .amount(Money.of(request.getAmount(), request.getCurrencyCode()))
                .provider(ProviderType.valueOf(request.getProvider().toUpperCase()))
                .idempotencyKey(IdempotencyKey.of(request.getTransactionId()))
                .returnUrl(ReturnUrl.from(request.getReturnUrl()))
                .cancelUrl(ReturnUrl.from(request.getCancelUrl()))
                .build();

        var result = createSessionHandler.handle(command);

        PaymentInitiationResponse response = PaymentInitiationResponse.builder()
                .sessionId(result.sessionId().value().toString())
                .providerReference(result.providerOrderId())
                .status(result.status().name())
                .redirectUrl(result.approveUrl())
                .expiresAt(java.time.Instant.now().plusSeconds(3600).toString())
                .build();

        log.info("Payment initiated: sessionId={}, providerReference={}, redirectUrl={}",
                result.sessionId().value(), result.providerOrderId(), result.approveUrl());

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Create a new funding session with PayPal.
     * Returns an approve URL for user redirect.
     */
    @PostMapping("/funding-sessions")
    public ResponseEntity<CreateFundingSessionResponse> createFundingSession(
            @Valid @RequestBody CreateFundingSessionRequest request,
            @RequestHeader(value = "X-Idempotency-Key", required = false) String idempotencyHeader) {

        log.info("Creating funding session: transactionId={}, walletId={}, amount={} {}",
                request.getTransactionId(), request.getWalletId(),
                request.getAmount(), request.getCurrency());

        // Use header idempotency key or generate from request
        String idempotencyKeyValue = idempotencyHeader != null ? idempotencyHeader :
                request.getIdempotencyKey() != null ? request.getIdempotencyKey() :
                        request.getTransactionId().toString();

        CreatePGSessionForFundingCommand command = CreatePGSessionForFundingCommand.builder()
                .transactionId(request.getTransactionId())
                .walletId(request.getWalletId())
                .userId(request.getUserId())
                .amount(Money.of(request.getAmount(), request.getCurrency()))
                .provider(ProviderType.PAYPAL)
                .idempotencyKey(IdempotencyKey.of(idempotencyKeyValue))
                .returnUrl(ReturnUrl.from(request.getReturnUrl()))
                .cancelUrl(ReturnUrl.from(request.getCancelUrl()))
                .build();

        var result = createSessionHandler.handle(command);

        CreateFundingSessionResponse response = CreateFundingSessionResponse.builder()
                .sessionId(result.sessionId().value().toString())
                .status(result.status().name())
                .approveUrl(result.approveUrl())
                .providerOrderId(result.providerOrderId())
                .message("Redirect user to approveUrl to complete payment")
                .build();

        log.info("Funding session created: sessionId={}, status={}",
                result.sessionId().value(), result.status());

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Get payment session details by ID.
     */
    @GetMapping("/sessions/{sessionId}")
    public ResponseEntity<PaymentSessionResponse> getSession(@PathVariable String sessionId) {
        log.debug("Getting session: sessionId={}", sessionId);

        PaymentSession session = getSessionHandler.findById(sessionId);
        PaymentSessionResponse response = sessionDtoMapper.toResponse(session);
        return ResponseEntity.ok(response);
    }

    /**
     * Get payment session by transaction ID.
     */
    @GetMapping("/sessions/by-transaction/{transactionId}")
    public ResponseEntity<PaymentSessionResponse> getSessionByTransaction(
            @PathVariable String transactionId) {
        log.debug("Getting session by transactionId={}", transactionId);

        PaymentSession session = getSessionHandler.findByTransactionId(transactionId);
        PaymentSessionResponse response = sessionDtoMapper.toResponse(session);
        return ResponseEntity.ok(response);
    }

    /**
     * Capture an authorized payment after user returns from PayPal.
     * Called by the frontend after user approves payment.
     */
    @PostMapping("/sessions/{sessionId}/capture")
    public ResponseEntity<CapturePaymentResponse> capturePayment(
            @PathVariable String sessionId,
            @Valid @RequestBody CapturePaymentRequest request) {

        log.info("Capturing payment: sessionId={}, token={}", sessionId, request.getToken());

        PaymentSession session = getSessionHandler.findById(sessionId);

        // Note: Actual capture is handled by PayPal webhook (CHECKOUT.ORDER.APPROVED)
        // This endpoint is for frontend callback processing
        // The webhook will update the session status to SETTLED

        CapturePaymentResponse response = CapturePaymentResponse.builder()
                .sessionId(session.getSessionId().value().toString())
                .status(session.getStatus().name())
                .captureId(session.getProviderRef() != null ? session.getProviderRef().captureId() : null)
                .capturedAmount(session.getAmount() != null ? session.getAmount().amount() : null)
                .currency(session.getAmount() != null ? session.getAmount().currency() : null)
                .message("Payment capture initiated - await webhook confirmation")
                .build();

        return ResponseEntity.ok(response);
    }

    // ==================== Account Linking Endpoints ====================

    /**
     * Initiate PayPal account linking.
     * Creates a billing agreement token and returns an approval URL.
     */
    @PostMapping("/linking/initiate")
    public ResponseEntity<InitiateLinkingResponse> initiateLinking(
            @Valid @RequestBody InitiateLinkingRequest request) {

        log.info("Initiating PayPal account linking for user: {}", request.getUserId());

        var command = new InitiateLinkingHandler.InitiateLinkingCommand(
                UUID.fromString(request.getUserId()),
                ReturnUrl.from(request.getReturnUrl()),
                ReturnUrl.from(request.getCancelUrl())
        );

        var result = initiateLinkingHandler.handle(command);

        InitiateLinkingResponse response = InitiateLinkingResponse.builder()
                .sessionId(result.sessionId())
                .approveUrl(result.approveUrl())
                .expiresAt(result.expiresAt())
                .message("Redirect user to approveUrl to link PayPal account")
                .build();

        log.info("Linking initiated: sessionId={}, expiresAt={}", result.sessionId(), result.expiresAt());

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Complete PayPal account linking after user approval.
     * Executes the billing agreement and returns the billing agreement ID.
     */
    @PostMapping("/linking/complete")
    public ResponseEntity<CompleteLinkingResponse> completeLinking(
            @Valid @RequestBody CompleteLinkingRequest request) {

        log.info("Completing PayPal account linking: sessionId={}", request.getSessionId());

        var command = new CompleteLinkingHandler.CompleteLinkingCommand(
                request.getSessionId(),
                request.getToken()
        );

        var result = completeLinkingHandler.handle(command);

        CompleteLinkingResponse response = CompleteLinkingResponse.builder()
                .billingAgreementId(result.billingAgreementId())
                .payerId(result.payerId())
                .payerEmail(result.payerEmail())
                .status(result.status())
                .message("PayPal account linked successfully")
                .build();

        log.info("Linking completed: billingAgreementId={}, payerEmail={}",
                result.billingAgreementId(), result.payerEmail());

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Revoke a billing agreement (unlink PayPal account).
     */
    @DeleteMapping("/linking/{billingAgreementId}")
    public ResponseEntity<Void> revokeLinking(@PathVariable String billingAgreementId) {
        log.info("Revoking billing agreement: {}", billingAgreementId);

        // This would call PayPal to cancel the billing agreement
        // For now, just log and return success
        // In production, call: payPalClient.cancelBillingAgreement(billingAgreementId)

        log.info("Billing agreement revoked: {}", billingAgreementId);
        return ResponseEntity.noContent().build();
    }

    // ==================== Reference Transaction Endpoint ====================

    /**
     * Process a reference transaction using an existing billing agreement.
     * This endpoint allows charging users without requiring them to approve each payment.
     * Called by Transaction Service for linked account payments.
     */
    @PostMapping("/reference-transaction")
    public ResponseEntity<ReferenceTransactionResponse> processReferenceTransaction(
            @Valid @RequestBody ReferenceTransactionRequest request) {

        log.info("Processing reference transaction: billingAgreementId={}, amount={} {}, transactionId={}",
                request.getBillingAgreementId(), request.getAmount(),
                request.getCurrency(), request.getTransactionId());

        var command = new ReferenceTransactionHandler.ReferenceTransactionCommand(
                request.getBillingAgreementId(),
                request.getAmount(),
                request.getCurrency(),
                request.getTransactionId()
        );

        var result = referenceTransactionHandler.handle(command);

        ReferenceTransactionResponse response = ReferenceTransactionResponse.builder()
                .transactionId(result.transactionId())
                .captureId(result.captureId())
                .status(result.status())
                .amount(result.amount())
                .currency(result.currency())
                .message("Reference transaction completed successfully")
                .build();

        log.info("Reference transaction completed: captureId={}, status={}",
                result.captureId(), result.status());

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
