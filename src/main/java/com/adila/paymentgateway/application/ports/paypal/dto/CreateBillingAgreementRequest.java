package com.adila.paymentgateway.application.ports.paypal.dto;

import com.adila.paymentgateway.domain.valueobjects.ReturnUrl;

import java.util.UUID;

/**
 * Request DTO for creating a PayPal billing agreement.
 */
public record CreateBillingAgreementRequest(
        UUID userId,
        ReturnUrl returnUrl,
        ReturnUrl cancelUrl,
        String description
) {
}
