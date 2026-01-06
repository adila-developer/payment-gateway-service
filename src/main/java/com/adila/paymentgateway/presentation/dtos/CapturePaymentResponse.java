package com.adila.paymentgateway.presentation.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Response DTO for capturing a payment.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CapturePaymentResponse {

    private String sessionId;
    private String status;
    private String captureId;
    private BigDecimal capturedAmount;
    private String currency;
    private String message;
}
