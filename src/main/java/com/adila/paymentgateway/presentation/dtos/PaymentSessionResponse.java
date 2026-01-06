package com.adila.paymentgateway.presentation.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Response DTO for payment session details.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentSessionResponse {

    private String sessionId;
    private UUID transactionId;
    private UUID walletId;
    private UUID userId;
    private String status;
    private String provider;
    private BigDecimal amount;
    private String currency;
    private String providerOrderId;
    private String providerCaptureId;
    private String failureReason;
    private Instant createdAt;
    private Instant updatedAt;
}
