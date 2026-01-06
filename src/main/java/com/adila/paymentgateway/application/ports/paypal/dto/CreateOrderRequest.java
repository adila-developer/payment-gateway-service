package com.adila.paymentgateway.application.ports.paypal.dto;

import com.adila.paymentgateway.domain.valueobjects.Money;
import com.adila.paymentgateway.domain.valueobjects.ReturnUrl;

import java.util.UUID;

/**
 * Request DTO for creating a PayPal order.
 */
public record CreateOrderRequest(
        UUID transactionId,
        Money amount,
        ReturnUrl returnUrl,
        ReturnUrl cancelUrl
) {
}
