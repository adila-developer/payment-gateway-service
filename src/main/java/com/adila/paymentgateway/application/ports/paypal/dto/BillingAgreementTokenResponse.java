package com.adila.paymentgateway.application.ports.paypal.dto;

/**
 * Response DTO for billing agreement token creation.
 */
public record BillingAgreementTokenResponse(
        String tokenId,
        String approveUrl
) {
}
