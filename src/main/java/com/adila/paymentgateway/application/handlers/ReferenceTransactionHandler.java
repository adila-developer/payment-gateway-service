package com.adila.paymentgateway.application.handlers;

import com.adila.paymentgateway.application.exception.TransactionException;
import com.adila.paymentgateway.application.ports.PayPalClientPort;
import com.adila.paymentgateway.application.ports.paypal.dto.ReferenceTransactionResponse;
import com.adila.paymentgateway.domain.valueobjects.Money;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * Handler for processing reference transactions using existing billing agreements.
 * This allows charging users without requiring them to approve each payment.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ReferenceTransactionHandler {

    private final PayPalClientPort payPalClient;

    public ReferenceTransactionResult handle(ReferenceTransactionCommand command) {
        log.info("Processing reference transaction: billingAgreementId={}, amount={} {}, transactionId={}",
                command.billingAgreementId(), command.amount(), command.currency(), command.transactionId());

        try {
            Money amount = Money.of(command.amount(), command.currency());

            ReferenceTransactionResponse response = payPalClient.chargeByBillingAgreement(
                    command.billingAgreementId(),
                    amount,
                    command.transactionId()
            );

            log.info("Reference transaction completed: captureId={}, status={}",
                    response.captureId(), response.status());

            return new ReferenceTransactionResult(
                    response.transactionId(),
                    response.captureId(),
                    response.status(),
                    response.amount().amount(),
                    response.amount().currency()
            );

        } catch (TransactionException e) {
            // Re-throw our own exceptions
            throw e;
        } catch (Exception e) {
            log.error("Reference transaction failed: billingAgreementId={}, transactionId={}, error={}",
                    command.billingAgreementId(), command.transactionId(), e.getMessage(), e);
            throw TransactionException.referenceTransactionFailed(command.transactionId(), e);
        }
    }

    public record ReferenceTransactionCommand(
            String billingAgreementId,
            BigDecimal amount,
            String currency,
            String transactionId
    ) {
    }

    public record ReferenceTransactionResult(
            String transactionId,
            String captureId,
            String status,
            BigDecimal amount,
            String currency
    ) {
    }
}
