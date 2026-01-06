package com.adila.paymentgateway.application.ports.paypal.dto;

/**
 * DTO for billing agreement details.
 */
public record BillingAgreementDetails(
        String billingAgreementId,
        String status,
        String payerId,
        String payerEmail,
        String description
) {
}
