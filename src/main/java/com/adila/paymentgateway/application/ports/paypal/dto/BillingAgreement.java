package com.adila.paymentgateway.application.ports.paypal.dto;

/**
 * DTO for PayPal billing agreement details.
 */
public record BillingAgreement(
        String billingAgreementId,
        String payerId,
        String payerEmail,
        String status
) {
}
