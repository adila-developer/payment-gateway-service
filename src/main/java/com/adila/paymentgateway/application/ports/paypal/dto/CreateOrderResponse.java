package com.adila.paymentgateway.application.ports.paypal.dto;

/**
 * Response DTO for PayPal order creation.
 */
public record CreateOrderResponse(
        String orderId,
        String status,
        String approveUrl,
        String captureUrl
) {
}
