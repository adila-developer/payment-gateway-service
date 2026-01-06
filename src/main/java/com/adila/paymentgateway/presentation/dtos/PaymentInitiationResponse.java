package com.adila.paymentgateway.presentation.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response DTO from Payment Gateway after initiating a payment.
 * This matches the format expected by Transaction Management Service.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentInitiationResponse {

    /**
     * Provider's reference ID (e.g., PayPal Order ID).
     */
    private String providerReference;

    /**
     * Current payment status.
     */
    private String status;

    /**
     * URL to redirect user for payment approval.
     */
    private String redirectUrl;

    /**
     * When the payment session expires (ISO 8601).
     */
    private String expiresAt;

    /**
     * Internal session ID.
     */
    private String sessionId;
}
