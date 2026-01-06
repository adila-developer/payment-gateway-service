package com.adila.paymentgateway.presentation.dtos;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for capturing an authorized payment.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CapturePaymentRequest {

    @NotBlank(message = "PayPal token is required")
    private String token;

    @NotBlank(message = "Payer ID is required")
    private String payerId;
}
