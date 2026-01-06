package com.adila.paymentgateway.application.commands;

import com.adila.paymentgateway.domain.valueobjects.ProviderType;
import com.adila.paymentgateway.domain.valueobjects.Signature;
import lombok.Builder;
import lombok.Getter;

/**
 * Command to process incoming webhook from payment provider.
 */
@Getter
@Builder
public class ProcessWebhookCommand {

    /**
     * Payment provider that sent the webhook.
     */
    private final ProviderType provider;

    /**
     * Webhook signature data from headers.
     */
    private final Signature signature;

    /**
     * Raw webhook body (JSON).
     */
    private final String body;

    /**
     * Webhook ID from provider headers.
     */
    private final String webhookId;

    /**
     * Webhook event type from provider.
     */
    private final String eventType;
}
