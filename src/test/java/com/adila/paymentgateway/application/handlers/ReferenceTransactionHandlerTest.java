package com.adila.paymentgateway.application.handlers;

import com.adila.paymentgateway.application.handlers.ReferenceTransactionHandler.*;
import com.adila.paymentgateway.application.ports.PayPalClientPort;
import com.adila.paymentgateway.application.ports.PayPalClientPort.ReferenceTransactionResponse;
import com.adila.paymentgateway.domain.valueobjects.Money;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ReferenceTransactionHandler Unit Tests")
class ReferenceTransactionHandlerTest {

    @Mock
    private PayPalClientPort payPalClient;

    private ReferenceTransactionHandler handler;

    private static final String BILLING_AGREEMENT_ID = "B-1234567890";
    private static final String TRANSACTION_ID = "txn-123";
    private static final String CAPTURE_ID = "CAPTURE-456";
    private static final BigDecimal AMOUNT = new BigDecimal("100.00");
    private static final String CURRENCY = "USD";

    @BeforeEach
    void setUp() {
        handler = new ReferenceTransactionHandler(payPalClient);
    }

    @Nested
    @DisplayName("Handle Reference Transaction")
    class HandleReferenceTransaction {

        @Test
        @DisplayName("should successfully process reference transaction")
        void shouldSuccessfullyProcessReferenceTransaction() {
            ReferenceTransactionCommand command = new ReferenceTransactionCommand(
                    BILLING_AGREEMENT_ID, AMOUNT, CURRENCY, TRANSACTION_ID
            );

            when(payPalClient.chargeByBillingAgreement(
                    eq(BILLING_AGREEMENT_ID),
                    any(Money.class),
                    eq(TRANSACTION_ID)
            )).thenReturn(new ReferenceTransactionResponse(
                    TRANSACTION_ID,
                    CAPTURE_ID,
                    "COMPLETED",
                    Money.of(AMOUNT, CURRENCY)
            ));

            ReferenceTransactionResult result = handler.handle(command);

            assertThat(result.transactionId()).isEqualTo(TRANSACTION_ID);
            assertThat(result.captureId()).isEqualTo(CAPTURE_ID);
            assertThat(result.status()).isEqualTo("COMPLETED");
            assertThat(result.amount()).isEqualByComparingTo(AMOUNT);
            assertThat(result.currency()).isEqualTo(CURRENCY);

            verify(payPalClient).chargeByBillingAgreement(
                    eq(BILLING_AGREEMENT_ID),
                    any(Money.class),
                    eq(TRANSACTION_ID)
            );
        }

        @Test
        @DisplayName("should pass correct amount to PayPal client")
        void shouldPassCorrectAmountToPayPalClient() {
            ReferenceTransactionCommand command = new ReferenceTransactionCommand(
                    BILLING_AGREEMENT_ID, new BigDecimal("250.50"), "EUR", TRANSACTION_ID
            );

            when(payPalClient.chargeByBillingAgreement(any(), any(), any()))
                    .thenReturn(new ReferenceTransactionResponse(
                            TRANSACTION_ID,
                            CAPTURE_ID,
                            "COMPLETED",
                            Money.of(new BigDecimal("250.50"), "EUR")
                    ));

            handler.handle(command);

            ArgumentCaptor<Money> moneyCaptor = ArgumentCaptor.forClass(Money.class);
            verify(payPalClient).chargeByBillingAgreement(
                    eq(BILLING_AGREEMENT_ID),
                    moneyCaptor.capture(),
                    eq(TRANSACTION_ID)
            );

            Money capturedMoney = moneyCaptor.getValue();
            assertThat(capturedMoney.amount()).isEqualByComparingTo(new BigDecimal("250.50"));
            assertThat(capturedMoney.currency()).isEqualTo("EUR");
        }

        @Test
        @DisplayName("should throw exception when PayPal call fails")
        void shouldThrowExceptionWhenPayPalCallFails() {
            ReferenceTransactionCommand command = new ReferenceTransactionCommand(
                    BILLING_AGREEMENT_ID, AMOUNT, CURRENCY, TRANSACTION_ID
            );

            when(payPalClient.chargeByBillingAgreement(any(), any(), any()))
                    .thenThrow(new RuntimeException("PayPal service unavailable"));

            assertThatThrownBy(() -> handler.handle(command))
                    .isInstanceOf(ReferenceTransactionException.class)
                    .hasMessageContaining("Failed to process reference transaction")
                    .hasCauseInstanceOf(RuntimeException.class);
        }

        @Test
        @DisplayName("should handle pending status")
        void shouldHandlePendingStatus() {
            ReferenceTransactionCommand command = new ReferenceTransactionCommand(
                    BILLING_AGREEMENT_ID, AMOUNT, CURRENCY, TRANSACTION_ID
            );

            when(payPalClient.chargeByBillingAgreement(any(), any(), any()))
                    .thenReturn(new ReferenceTransactionResponse(
                            TRANSACTION_ID,
                            CAPTURE_ID,
                            "PENDING",
                            Money.of(AMOUNT, CURRENCY)
                    ));

            ReferenceTransactionResult result = handler.handle(command);

            assertThat(result.status()).isEqualTo("PENDING");
        }

        @Test
        @DisplayName("should handle declined transaction")
        void shouldHandleDeclinedTransaction() {
            ReferenceTransactionCommand command = new ReferenceTransactionCommand(
                    BILLING_AGREEMENT_ID, AMOUNT, CURRENCY, TRANSACTION_ID
            );

            when(payPalClient.chargeByBillingAgreement(any(), any(), any()))
                    .thenReturn(new ReferenceTransactionResponse(
                            TRANSACTION_ID,
                            null,
                            "DECLINED",
                            Money.of(AMOUNT, CURRENCY)
                    ));

            ReferenceTransactionResult result = handler.handle(command);

            assertThat(result.status()).isEqualTo("DECLINED");
            assertThat(result.captureId()).isNull();
        }
    }
}
