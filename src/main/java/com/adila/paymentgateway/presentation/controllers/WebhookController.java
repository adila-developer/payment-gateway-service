package com.adila.paymentgateway.presentation.controllers;

import com.adila.paymentgateway.application.commands.ProcessWebhookCommand;
import com.adila.paymentgateway.application.exception.WebhookException;
import com.adila.paymentgateway.application.handlers.HandlePayPalWebhookHandler;
import com.adila.paymentgateway.application.services.FailedWebhookService;
import com.adila.paymentgateway.domain.valueobjects.Signature;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

/**
 * REST controller for handling PayPal webhooks.
 * Receives webhook notifications and processes them.
 * Failed webhooks are stored in a dead letter queue for retry.
 */
@RestController
@RequestMapping("/api/v1/webhooks")
@RequiredArgsConstructor
@Slf4j
public class WebhookController {

    private final HandlePayPalWebhookHandler webhookHandler;
    private final FailedWebhookService failedWebhookService;

    /**
     * Receive PayPal webhook notification.
     * PayPal sends various events like CHECKOUT.ORDER.APPROVED, PAYMENT.CAPTURE.COMPLETED.
     *
     * Note: We always return 200 OK to prevent PayPal from retrying.
     * Failed webhooks are stored in our dead letter queue for internal retry.
     */
    @PostMapping("/paypal")
    public ResponseEntity<WebhookResponse> handlePayPalWebhook(
            @RequestHeader(value = "PAYPAL-TRANSMISSION-ID", required = false) String transmissionId,
            @RequestHeader(value = "PAYPAL-TRANSMISSION-TIME", required = false) String transmissionTime,
            @RequestHeader(value = "PAYPAL-TRANSMISSION-SIG", required = false) String transmissionSig,
            @RequestHeader(value = "PAYPAL-CERT-URL", required = false) String certUrl,
            @RequestHeader(value = "PAYPAL-AUTH-ALGO", required = false) String authAlgo,
            @RequestBody String payload) {

        String webhookId = transmissionId != null ? transmissionId : "unknown-" + System.currentTimeMillis();
        log.info("Received PayPal webhook: transmissionId={}", webhookId);
        log.debug("Webhook payload: {}", payload);

        // Build signature object for verification
        Signature signature = Signature.fromPayPalHeaders(
                transmissionId,
                transmissionTime,
                transmissionSig,
                authAlgo,
                certUrl
        );

        ProcessWebhookCommand command = ProcessWebhookCommand.builder()
                .signature(signature)
                .body(payload)
                .provider(com.adila.paymentgateway.domain.valueobjects.ProviderType.PAYPAL)
                .build();

        try {
            webhookHandler.handle(command);
            log.info("Webhook processed successfully: transmissionId={}", webhookId);
            return ResponseEntity.ok(new WebhookResponse("processed", "Webhook processed successfully"));

        } catch (WebhookException e) {
            // Known webhook processing error
            log.warn("[{}] Webhook processing failed: transmissionId={}, message={}",
                    e.getCode(), webhookId, e.getMessage());

            // Store in dead letter queue if retryable
            failedWebhookService.recordFailure(
                    webhookId,
                    "PAYPAL",
                    payload,
                    e.getMessage(),
                    e.getCode(),
                    e.isRetryable()
            );

            // Return 200 to prevent PayPal retries - we handle retries internally
            return ResponseEntity.ok(new WebhookResponse("queued",
                    e.isRetryable() ? "Webhook queued for retry" : "Webhook recorded for investigation"));

        } catch (Exception e) {
            // Unexpected error
            log.error("[PG-6003] Unexpected webhook error: transmissionId={}, error={}",
                    webhookId, e.getMessage(), e);

            // Store in dead letter queue (assume retryable for unexpected errors)
            failedWebhookService.recordFailure(
                    webhookId,
                    "PAYPAL",
                    payload,
                    e.getMessage(),
                    "PG-6003",
                    true
            );

            // Return 200 to prevent PayPal retries
            return ResponseEntity.ok(new WebhookResponse("queued", "Webhook queued for retry"));
        }
    }

    /**
     * Health check endpoint for webhook receiver.
     */
    @GetMapping("/paypal/health")
    public ResponseEntity<HealthResponse> webhookHealth() {
        long pendingCount = failedWebhookService.getPendingCount();
        long exhaustedCount = failedWebhookService.getExhaustedCount();

        String status = exhaustedCount > 0 ? "degraded" : "healthy";

        return ResponseEntity.ok(new HealthResponse(
                status,
                pendingCount,
                exhaustedCount,
                Instant.now()
        ));
    }

    /**
     * Webhook processing response.
     */
    public record WebhookResponse(String status, String message) {}

    /**
     * Health check response.
     */
    public record HealthResponse(
            String status,
            long pendingWebhooks,
            long exhaustedWebhooks,
            Instant timestamp
    ) {}
}
