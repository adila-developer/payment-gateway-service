package com.adila.paymentgateway.application.ports.paypal.dto;

import com.adila.paymentgateway.domain.valueobjects.Money;

/**
 * Response DTO for PayPal order capture.
 */
public record CaptureOrderResponse(
        String orderId,
        String captureId,
        String status,
        Money capturedAmount,
        String payerId,
        String payerEmail
) {
}
