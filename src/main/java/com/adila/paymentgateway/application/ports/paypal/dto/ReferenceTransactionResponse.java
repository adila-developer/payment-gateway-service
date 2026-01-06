package com.adila.paymentgateway.application.ports.paypal.dto;

import com.adila.paymentgateway.domain.valueobjects.Money;

/**
 * Response DTO for reference transaction (billing agreement charge).
 */
public record ReferenceTransactionResponse(
        String transactionId,
        String captureId,
        String status,
        Money amount
) {
}
