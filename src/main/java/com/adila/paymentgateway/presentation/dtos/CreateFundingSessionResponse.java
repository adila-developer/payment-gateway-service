package com.adila.paymentgateway.presentation.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response DTO for creating a funding session.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateFundingSessionResponse {

    private String sessionId;
    private String status;
    private String approveUrl;
    private String providerOrderId;
    private String message;
}
