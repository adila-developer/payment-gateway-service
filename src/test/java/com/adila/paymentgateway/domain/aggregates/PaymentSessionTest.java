package com.adila.paymentgateway.domain.aggregates;

import com.adila.paymentgateway.domain.events.*;
import com.adila.paymentgateway.domain.valueobjects.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

@DisplayName("PaymentSession Aggregate")
class PaymentSessionTest {

    private static final UUID TRANSACTION_ID = UUID.randomUUID();
    private static final UUID WALLET_ID = UUID.randomUUID();
    private static final UUID USER_ID = UUID.randomUUID();
    private static final Money AMOUNT = Money.of(BigDecimal.valueOf(100), "USD");
    private static final IdempotencyKey IDEMPOTENCY_KEY = IdempotencyKey.of("test-idempotency-key");

    @Nested
    @DisplayName("createForFunding")
    class CreateForFunding {

        @Test
        @DisplayName("should create session with CREATED status")
        void shouldCreateSessionWithCreatedStatus() {
            PaymentSession session = PaymentSession.createForFunding(
                    TRANSACTION_ID, WALLET_ID, USER_ID, AMOUNT, ProviderType.PAYPAL, IDEMPOTENCY_KEY
            );

            assertThat(session.getSessionId()).isNotNull();
            assertThat(session.getStatus()).isEqualTo(Status.CREATED);
            assertThat(session.getTransactionId()).isEqualTo(TRANSACTION_ID);
            assertThat(session.getWalletId()).isEqualTo(WALLET_ID);
            assertThat(session.getUserId()).isEqualTo(USER_ID);
            assertThat(session.getAmount()).isEqualTo(AMOUNT);
            assertThat(session.getProvider()).isEqualTo(ProviderType.PAYPAL);
        }

        @Test
        @DisplayName("should generate unique session ID")
        void shouldGenerateUniqueSessionId() {
            PaymentSession session1 = PaymentSession.createForFunding(
                    TRANSACTION_ID, WALLET_ID, USER_ID, AMOUNT, ProviderType.PAYPAL, IDEMPOTENCY_KEY
            );
            PaymentSession session2 = PaymentSession.createForFunding(
                    TRANSACTION_ID, WALLET_ID, USER_ID, AMOUNT, ProviderType.PAYPAL, IDEMPOTENCY_KEY
            );

            assertThat(session1.getSessionId()).isNotEqualTo(session2.getSessionId());
        }
    }

    @Nested
    @DisplayName("setProviderOrder")
    class SetProviderOrder {

        @Test
        @DisplayName("should transition from CREATED to PENDING_REDIRECT")
        void shouldTransitionToPendingRedirect() {
            PaymentSession session = createSession();
            ProviderOrderId orderId = ProviderOrderId.from("PAYPAL-ORDER-123");
            ApproveUrl approveUrl = ApproveUrl.from("https://paypal.com/approve");

            session.setProviderOrder(orderId, approveUrl);

            assertThat(session.getStatus()).isEqualTo(Status.PENDING_REDIRECT);
            assertThat(session.getProviderOrderId()).isEqualTo(orderId);
            assertThat(session.getApproveUrl()).isEqualTo(approveUrl);
        }

        @Test
        @DisplayName("should throw if already in PENDING_REDIRECT")
        void shouldThrowIfAlreadyPendingRedirect() {
            PaymentSession session = createSession();
            session.setProviderOrder(
                    ProviderOrderId.from("ORDER-1"),
                    ApproveUrl.from("https://paypal.com/approve")
            );

            assertThatThrownBy(() -> session.setProviderOrder(
                    ProviderOrderId.from("ORDER-2"),
                    ApproveUrl.from("https://paypal.com/approve2")
            ))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("Cannot");
        }
    }

    @Nested
    @DisplayName("markSettledFromCallback")
    class MarkSettledFromCallback {

        @Test
        @DisplayName("should transition from PENDING_REDIRECT to SETTLED")
        void shouldTransitionFromPendingRedirectToSettled() {
            PaymentSession session = createSessionInPendingRedirect();
            ProviderRef providerRef = new ProviderRef("ORDER-123", "CAPTURE-456", "PAYER-789");

            session.markSettledFromCallback(providerRef);

            assertThat(session.getStatus()).isEqualTo(Status.SETTLED);
            assertThat(session.getProviderRef()).isEqualTo(providerRef);
        }

        @Test
        @DisplayName("should add PGSettlementConfirmed event")
        void shouldAddSettlementConfirmedEvent() {
            PaymentSession session = createSessionInPendingRedirect();
            ProviderRef providerRef = new ProviderRef("ORDER-123", "CAPTURE-456", "PAYER-789");

            session.markSettledFromCallback(providerRef);

            assertThat(session.getDomainEvents())
                    .hasSize(1)
                    .first()
                    .isInstanceOf(PGSettlementConfirmed.class);

            PGSettlementConfirmed event = (PGSettlementConfirmed) session.getDomainEvents().get(0);
            assertThat(event.getSessionId()).isEqualTo(session.getSessionId());
            assertThat(event.getTransactionId()).isEqualTo(session.getTransactionId());
            assertThat(event.getWalletId()).isEqualTo(session.getWalletId());
        }

        @Test
        @DisplayName("should throw if session is already SETTLED")
        void shouldThrowIfAlreadySettled() {
            PaymentSession session = createSessionInPendingRedirect();
            ProviderRef providerRef = new ProviderRef("ORDER-123", "CAPTURE-456", "PAYER-789");
            session.markSettledFromCallback(providerRef);

            assertThatThrownBy(() -> session.markSettledFromCallback(providerRef))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Cannot");
        }
    }

    @Nested
    @DisplayName("markFailed")
    class MarkFailed {

        @Test
        @DisplayName("should transition to FAILED with reason code")
        void shouldTransitionToFailed() {
            PaymentSession session = createSession();
            ReasonCode reasonCode = ReasonCode.CARD_DECLINED;

            session.markFailed(reasonCode);

            assertThat(session.getStatus()).isEqualTo(Status.FAILED);
            assertThat(session.getFailureReason()).isEqualTo(reasonCode);
        }

        @Test
        @DisplayName("should add ProviderFailed event")
        void shouldAddProviderFailedEvent() {
            PaymentSession session = createSession();

            session.markFailed(ReasonCode.USER_CANCELLED);

            assertThat(session.getDomainEvents())
                    .hasSize(1)
                    .first()
                    .isInstanceOf(ProviderFailed.class);
        }
    }

    @Nested
    @DisplayName("clearDomainEvents")
    class ClearDomainEvents {

        @Test
        @DisplayName("should clear all domain events")
        void shouldClearAllDomainEvents() {
            PaymentSession session = createSession();
            session.markFailed(ReasonCode.INTERNAL_ERROR);

            assertThat(session.getDomainEvents()).hasSize(1);

            session.clearDomainEvents();

            assertThat(session.getDomainEvents()).isEmpty();
        }
    }

    private PaymentSession createSession() {
        return PaymentSession.createForFunding(
                TRANSACTION_ID, WALLET_ID, USER_ID, AMOUNT, ProviderType.PAYPAL, IDEMPOTENCY_KEY
        );
    }

    private PaymentSession createSessionInPendingRedirect() {
        PaymentSession session = createSession();
        session.setProviderOrder(
                ProviderOrderId.from("PAYPAL-ORDER-123"),
                ApproveUrl.from("https://paypal.com/approve")
        );
        return session;
    }
}
