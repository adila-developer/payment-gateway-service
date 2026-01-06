package com.adila.paymentgateway.application.commands;

import com.adila.paymentgateway.domain.valueobjects.IdempotencyKey;
import com.adila.paymentgateway.domain.valueobjects.Money;
import com.adila.paymentgateway.domain.valueobjects.ProviderType;
import com.adila.paymentgateway.domain.valueobjects.ReturnUrl;
import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

/**
 * Command to create a payment gateway session for funding (deposit).
 */
@Getter
@Builder
public class CreatePGSessionForFundingCommand {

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
     * Payment amount.
     */
    private final Money amount;

    /**
     * Payment provider (PAYPAL for MVP).
     */
    private final ProviderType provider;

    /**
     * Quote ID for fee/FX (from Transaction Management).
     */
    private final UUID quoteId;

    /**
     * URL to redirect user after successful payment.
     */
    private final ReturnUrl returnUrl;

    /**
     * URL to redirect user if they cancel.
     */
    private final ReturnUrl cancelUrl;

    /**
     * Client-provided idempotency key.
     */
    private final IdempotencyKey idempotencyKey;
}
