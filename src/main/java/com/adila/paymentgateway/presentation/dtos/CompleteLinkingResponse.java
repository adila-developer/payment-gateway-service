package com.adila.paymentgateway.presentation.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompleteLinkingResponse {

    private String billingAgreementId;
    private String payerId;
    private String payerEmail;
    private String status;
    private String message;
}
