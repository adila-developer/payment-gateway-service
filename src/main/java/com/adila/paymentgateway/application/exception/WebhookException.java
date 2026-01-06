package com.adila.paymentgateway.application.exception;

/**
 * Exception for webhook processing errors.
 */
public class WebhookException extends PaymentGatewayException {

    private final String webhookId;
    private final boolean retryable;

    public WebhookException(ErrorCode errorCode, String webhookId, String details, boolean retryable) {
        super(errorCode, details);
        this.webhookId = webhookId;
        this.retryable = retryable;
    }

    public WebhookException(ErrorCode errorCode, String webhookId, Throwable cause, boolean retryable) {
        super(errorCode, cause);
        this.webhookId = webhookId;
        this.retryable = retryable;
    }

    public String getWebhookId() {
        return webhookId;
    }

    @Override
    public boolean isRetryable() {
        return retryable;
    }

    /**
     * Webhook signature verification failed.
     */
    public static WebhookException invalidSignature(String webhookId) {
        return new WebhookException(ErrorCode.WEBHOOK_SIGNATURE_INVALID, webhookId,
            "signature verification failed", false);
    }

    /**
     * Invalid webhook payload.
     */
    public static WebhookException invalidPayload(String webhookId, String details) {
        return new WebhookException(ErrorCode.WEBHOOK_PAYLOAD_INVALID, webhookId, details, false);
    }

    /**
     * Webhook processing failed (retryable).
     */
    public static WebhookException processingFailed(String webhookId, Throwable cause) {
        return new WebhookException(ErrorCode.WEBHOOK_PROCESSING_FAILED, webhookId, cause, true);
    }

    /**
     * Webhook processing failed (non-retryable).
     */
    public static WebhookException processingFailedNonRetryable(String webhookId, String details) {
        return new WebhookException(ErrorCode.WEBHOOK_PROCESSING_FAILED, webhookId, details, false);
    }

    /**
     * Duplicate webhook received.
     */
    public static WebhookException duplicate(String webhookId) {
        return new WebhookException(ErrorCode.WEBHOOK_DUPLICATE, webhookId,
            "webhook already processed", false);
    }
}
