package com.adila.paymentgateway.presentation.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InitiateLinkingResponse {

    private String sessionId;
    private String approveUrl;
    private Instant expiresAt;
    private String message;
}
