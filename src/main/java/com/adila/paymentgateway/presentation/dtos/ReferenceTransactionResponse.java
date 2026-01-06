package com.adila.paymentgateway.presentation.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReferenceTransactionResponse {

    private String transactionId;
    private String captureId;
    private String status;
    private BigDecimal amount;
    private String currency;
    private String message;
}
