package com.adila.paymentgateway.application.ports.paypal.dto;

import com.adila.paymentgateway.domain.valueobjects.Money;

/**
 * DTO for PayPal order details.
 */
public record OrderDetails(
        String orderId,
        String status,
        Money amount,
        String payerId,
        String payerEmail
) {
}
