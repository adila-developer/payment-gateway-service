package com.adila.paymentgateway.application.handlers;

import com.adila.paymentgateway.application.commands.ProcessWebhookCommand;
import com.adila.paymentgateway.application.ports.DomainEventPublisher;
import com.adila.paymentgateway.application.ports.PayPalClientPort;
import com.adila.paymentgateway.domain.aggregates.PaymentSession;
import com.adila.paymentgateway.domain.aggregates.WebhookReceipt;
import com.adila.paymentgateway.domain.entities.WebhookDeliveryLog;
import com.adila.paymentgateway.domain.events.PGSettlementConfirmed;
import com.adila.paymentgateway.domain.repositories.PGSessionRepository;
import com.adila.paymentgateway.domain.repositories.WebhookInboxRepository;
import com.adila.paymentgateway.domain.services.StatusNormalizer;
import com.adila.paymentgateway.domain.services.WebhookVerifier;
import com.adila.paymentgateway.domain.valueobjects.*;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handler for processing PayPal webhooks.
 * <p>
 * Flow:
 * 1. Verify webhook signature (via PayPal API)
 * 2. Check timestamp skew (≤ 5 minutes)
 * 3. Check for duplicate delivery (dedup key)
 * 4. Parse webhook and find associated session
 * 5. Update session status based on event type
 * 6. Publish domain events
 * 7. Return HTTP 200 only after outbox write
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class HandlePayPalWebhookHandler {

    private final PGSessionRepository sessionRepository;
    private final WebhookInboxRepository webhookInboxRepository;
    private final PayPalClientPort payPalClient;
    private final DomainEventPublisher eventPublisher;
    private final StatusNormalizer statusNormalizer;
    private final WebhookVerifier webhookVerifier;
    private final ObjectMapper objectMapper;

    @Value("${paypal.webhook.id:}")
    private String configuredWebhookId;

    @Value("${security.webhook.max-skew-seconds:300}")
    private int maxSkewSeconds;

    /**
     * Handle PayPal webhook.
     *
     * @return WebhookResult with HTTP status to return
     */
    @Transactional
    public WebhookResult handle(ProcessWebhookCommand command) {
        log.info("Processing PayPal webhook: eventType={}, webhookId={}",
                command.getEventType(), command.getWebhookId());

        // Create webhook receipt for tracking
        WebhookReceipt receipt = WebhookReceipt.create(
                ProviderType.PAYPAL,
                command.getEventType(),
                command.getWebhookId(),
                command.getBody()
        );

        try {
            // 1. Verify webhook signature via PayPal API
            boolean signatureValid = payPalClient.verifyWebhookSignature(
                    command.getSignature(),
                    command.getBody(),
                    configuredWebhookId
            );

            if (!signatureValid) {
                log.warn("PayPal webhook signature verification failed");
                receipt.markProcessed(401, "Signature verification failed");
                saveWebhookLog(receipt, false);
                return WebhookResult.unauthorized("Signature verification failed");
            }

            // 2. Check timestamp skew
            int skewSeconds = webhookVerifier.calculateTimestampSkew(
                    command.getSignature().transmissionTime()
            );

            if (Math.abs(skewSeconds) > maxSkewSeconds) {
                log.warn("PayPal webhook timestamp skew exceeded: {} seconds", skewSeconds);
                receipt.recordTimestampSkew(skewSeconds, maxSkewSeconds);
                saveWebhookLog(receipt, true);
                return WebhookResult.timestampSkewExceeded(skewSeconds, maxSkewSeconds);
            }

            // 3. Check for duplicate delivery
            DedupKey dedupKey = DedupKey.generate(command.getWebhookId(), command.getBody());
            if (webhookInboxRepository.existsByDedupKey(dedupKey)) {
                log.info("Duplicate PayPal webhook detected: {}", dedupKey);
                receipt.markDuplicate();
                return WebhookResult.duplicate();
            }

            // 4. Parse webhook and process
            JsonNode webhookBody = objectMapper.readTree(command.getBody());
            processWebhookEvent(command.getEventType(), webhookBody, receipt);

            // 5. Save webhook log (for deduplication)
            saveWebhookLog(receipt, true);

            // 6. Publish domain events from receipt
            if (!receipt.getDomainEvents().isEmpty()) {
                receipt.getDomainEvents().forEach(event -> {
                    if (event instanceof PGSettlementConfirmed settlementEvent) {
                        eventPublisher.publish(settlementEvent);
                    }
                });
            }

            log.info("PayPal webhook processed successfully: eventType={}", command.getEventType());
            return WebhookResult.success();

        } catch (Exception e) {
            log.error("Error processing PayPal webhook: {}", e.getMessage(), e);
            receipt.markProcessed(500, e.getMessage());
            saveWebhookLog(receipt, false);
            return WebhookResult.error(e.getMessage());
        }
    }

    private void processWebhookEvent(String eventType, JsonNode body, WebhookReceipt receipt) {
        switch (eventType) {
            case "CHECKOUT.ORDER.APPROVED" -> handleOrderApproved(body, receipt);
            case "PAYMENT.CAPTURE.COMPLETED" -> handleCaptureCompleted(body, receipt);
            case "PAYMENT.CAPTURE.DECLINED" -> handleCaptureDeclined(body, receipt);
            case "CHECKOUT.ORDER.COMPLETED" -> handleOrderCompleted(body, receipt);
            default -> log.info("Ignoring unhandled PayPal event type: {}", eventType);
        }
    }

    private void handleOrderApproved(JsonNode body, WebhookReceipt receipt) {
        String orderId = extractOrderId(body);
        log.info("Processing ORDER.APPROVED for order: {}", orderId);

        sessionRepository.findByProviderOrderId(ProviderOrderId.from(orderId))
                .ifPresentOrElse(
                        session -> {
                            // Order approved - now capture it
                            // For auto-capture intent, this might be followed by CAPTURE.COMPLETED
                            session.markAuthorized(ProviderRef.withAuthorization(orderId));
                            sessionRepository.save(session);
                            receipt.markVerified(session.getSessionId());
                            log.info("Session {} marked as AUTHORIZED", session.getSessionId());
                        },
                        () -> log.warn("No session found for PayPal order: {}", orderId)
                );
    }

    private void handleCaptureCompleted(JsonNode body, WebhookReceipt receipt) {
        String captureId = extractCaptureId(body);
        String orderId = extractOrderIdFromCapture(body);
        Money capturedAmount = extractCapturedAmount(body);

        log.info("Processing CAPTURE.COMPLETED: captureId={}, orderId={}, amount={}",
                captureId, orderId, capturedAmount);

        sessionRepository.findByProviderOrderId(ProviderOrderId.from(orderId))
                .ifPresentOrElse(
                        session -> {
                            ProviderRef providerRef = ProviderRef.withAuthAndCapture(orderId, captureId);
                            session.markSettledFromCallback(providerRef);
                            sessionRepository.save(session);
                            receipt.markVerified(session.getSessionId());

                            // The PGSettlementConfirmed event is added by markSettledFromCallback
                            // Copy events from session to receipt for publishing
                            session.getDomainEvents().forEach(event -> {
                                if (event instanceof PGSettlementConfirmed) {
                                    receipt.getDomainEvents().add(event);
                                }
                            });

                            log.info("Session {} marked as SETTLED", session.getSessionId());
                        },
                        () -> log.warn("No session found for PayPal order: {}", orderId)
                );
    }

    private void handleCaptureDeclined(JsonNode body, WebhookReceipt receipt) {
        String orderId = extractOrderIdFromCapture(body);
        String reason = extractDeclineReason(body);

        log.info("Processing CAPTURE.DECLINED: orderId={}, reason={}", orderId, reason);

        sessionRepository.findByProviderOrderId(ProviderOrderId.from(orderId))
                .ifPresentOrElse(
                        session -> {
                            ReasonCode reasonCode = ReasonCode.fromPayPalError(reason);
                            session.markFailed(reasonCode);
                            sessionRepository.save(session);
                            receipt.markVerified(session.getSessionId());
                            log.info("Session {} marked as FAILED: {}", session.getSessionId(), reasonCode);
                        },
                        () -> log.warn("No session found for PayPal order: {}", orderId)
                );
    }

    private void handleOrderCompleted(JsonNode body, WebhookReceipt receipt) {
        // ORDER.COMPLETED is sent when order with CAPTURE intent is fully processed
        String orderId = extractOrderId(body);
        log.info("Processing ORDER.COMPLETED for order: {}", orderId);

        // Check if we already processed via CAPTURE.COMPLETED
        sessionRepository.findByProviderOrderId(ProviderOrderId.from(orderId))
                .ifPresent(session -> {
                    if (!session.isTerminal()) {
                        session.markSettledFromCallback(ProviderRef.withTransaction(orderId));
                        sessionRepository.save(session);
                        receipt.markVerified(session.getSessionId());

                        session.getDomainEvents().forEach(event -> {
                            if (event instanceof PGSettlementConfirmed) {
                                receipt.getDomainEvents().add(event);
                            }
                        });

                        log.info("Session {} marked as SETTLED via ORDER.COMPLETED", session.getSessionId());
                    }
                });
    }

    // ==================== Helper Methods ====================

    private String extractOrderId(JsonNode body) {
        return body.path("resource").path("id").asText();
    }

    private String extractCaptureId(JsonNode body) {
        return body.path("resource").path("id").asText();
    }

    private String extractOrderIdFromCapture(JsonNode body) {
        // Capture events have order ID in supplementary_data or we need to look it up
        JsonNode orderRef = body.path("resource").path("supplementary_data")
                .path("related_ids").path("order_id");
        if (!orderRef.isMissingNode()) {
            return orderRef.asText();
        }
        // Fallback: use capture ID to look up (would need additional call)
        return body.path("resource").path("id").asText();
    }

    private Money extractCapturedAmount(JsonNode body) {
        JsonNode amount = body.path("resource").path("amount");
        String value = amount.path("value").asText("0");
        String currency = amount.path("currency_code").asText("USD");
        return new Money(new java.math.BigDecimal(value), currency);
    }

    private String extractDeclineReason(JsonNode body) {
        return body.path("resource").path("status_details").path("reason").asText("UNKNOWN");
    }

    private void saveWebhookLog(WebhookReceipt receipt, boolean signatureOk) {
        WebhookDeliveryLog log = WebhookDeliveryLog.create(
                receipt.getProvider(),
                receipt.getDedupKey(),
                signatureOk,
                receipt.getTimestampSkewSeconds()
        );
        log.markProcessed(receipt.getResponseStatus());
        webhookInboxRepository.save(log);
    }

    /**
     * Result of webhook processing.
     */
    public record WebhookResult(
            int httpStatus,
            String status,
            String message
    ) {
        public static WebhookResult success() {
            return new WebhookResult(200, "ACCEPTED", null);
        }

        public static WebhookResult unauthorized(String message) {
            return new WebhookResult(401, "SIGNATURE_INVALID", message);
        }

        public static WebhookResult timestampSkewExceeded(int skew, int max) {
            return new WebhookResult(422, "TIMESTAMP_SKEW_EXCEEDED",
                    String.format("Timestamp skew %d seconds exceeds maximum %d seconds", skew, max));
        }

        public static WebhookResult duplicate() {
            return new WebhookResult(409, "DUPLICATE_WEBHOOK", "Webhook already processed");
        }

        public static WebhookResult error(String message) {
            return new WebhookResult(500, "PROCESSING_ERROR", message);
        }

        public boolean isSuccess() {
            return httpStatus == 200;
        }
    }
}
