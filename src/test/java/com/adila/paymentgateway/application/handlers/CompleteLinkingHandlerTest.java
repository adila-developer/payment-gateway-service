package com.adila.paymentgateway.application.handlers;

import com.adila.paymentgateway.application.handlers.CompleteLinkingHandler.*;
import com.adila.paymentgateway.application.ports.PayPalClientPort;
import com.adila.paymentgateway.application.ports.PayPalClientPort.BillingAgreement;
import com.adila.paymentgateway.domain.repositories.LinkingSessionRepository;
import com.adila.paymentgateway.infrastructure.persistence.LinkingSessionEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CompleteLinkingHandler Unit Tests")
class CompleteLinkingHandlerTest {

    @Mock
    private PayPalClientPort payPalClient;

    @Mock
    private LinkingSessionRepository linkingSessionRepository;

    private CompleteLinkingHandler handler;

    private static final String SESSION_ID = "test-session-id";
    private static final String TOKEN = "EC-TOKEN-123";
    private static final String BILLING_AGREEMENT_ID = "B-1234567890";
    private static final String PAYER_ID = "PAYER-123";
    private static final String PAYER_EMAIL = "john@example.com";

    @BeforeEach
    void setUp() {
        handler = new CompleteLinkingHandler(payPalClient, linkingSessionRepository);
    }

    @Nested
    @DisplayName("Handle Complete Linking")
    class HandleCompleteLinking {

        @Test
        @DisplayName("should successfully complete linking")
        void shouldSuccessfullyCompleteLinking() {
            CompleteLinkingCommand command = new CompleteLinkingCommand(SESSION_ID, TOKEN);

            LinkingSessionEntity session = createPendingSession();
            when(linkingSessionRepository.findById(SESSION_ID)).thenReturn(Optional.of(session));

            when(payPalClient.executeBillingAgreement(TOKEN))
                    .thenReturn(new BillingAgreement(
                            BILLING_AGREEMENT_ID, PAYER_ID, PAYER_EMAIL, "ACTIVE"
                    ));

            LinkingCompletionResult result = handler.handle(command);

            assertThat(result.billingAgreementId()).isEqualTo(BILLING_AGREEMENT_ID);
            assertThat(result.payerId()).isEqualTo(PAYER_ID);
            assertThat(result.payerEmail()).isEqualTo(PAYER_EMAIL);
            assertThat(result.status()).isEqualTo("ACTIVE");

            ArgumentCaptor<LinkingSessionEntity> sessionCaptor = ArgumentCaptor.forClass(LinkingSessionEntity.class);
            verify(linkingSessionRepository).save(sessionCaptor.capture());

            LinkingSessionEntity savedSession = sessionCaptor.getValue();
            assertThat(savedSession.getStatus()).isEqualTo("COMPLETED");
            assertThat(savedSession.getBillingAgreementId()).isEqualTo(BILLING_AGREEMENT_ID);
            assertThat(savedSession.getCompletedAt()).isNotNull();
        }

        @Test
        @DisplayName("should throw exception when session not found")
        void shouldThrowExceptionWhenSessionNotFound() {
            CompleteLinkingCommand command = new CompleteLinkingCommand(SESSION_ID, TOKEN);

            when(linkingSessionRepository.findById(SESSION_ID)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> handler.handle(command))
                    .isInstanceOf(LinkingSessionNotFoundException.class)
                    .hasMessageContaining(SESSION_ID);

            verify(payPalClient, never()).executeBillingAgreement(any());
        }

        @Test
        @DisplayName("should throw exception when session is not pending")
        void shouldThrowExceptionWhenSessionNotPending() {
            CompleteLinkingCommand command = new CompleteLinkingCommand(SESSION_ID, TOKEN);

            LinkingSessionEntity session = createPendingSession();
            session.setStatus("COMPLETED");
            when(linkingSessionRepository.findById(SESSION_ID)).thenReturn(Optional.of(session));

            assertThatThrownBy(() -> handler.handle(command))
                    .isInstanceOf(InvalidLinkingSessionStateException.class)
                    .hasMessageContaining("not in PENDING state");

            verify(payPalClient, never()).executeBillingAgreement(any());
        }

        @Test
        @DisplayName("should throw exception when session is expired")
        void shouldThrowExceptionWhenSessionExpired() {
            CompleteLinkingCommand command = new CompleteLinkingCommand(SESSION_ID, TOKEN);

            LinkingSessionEntity session = createPendingSession();
            session.setExpiresAt(Instant.now().minusSeconds(600)); // Expired
            when(linkingSessionRepository.findById(SESSION_ID)).thenReturn(Optional.of(session));

            assertThatThrownBy(() -> handler.handle(command))
                    .isInstanceOf(LinkingSessionExpiredException.class)
                    .hasMessageContaining(SESSION_ID);

            verify(linkingSessionRepository).save(any()); // Should mark as expired
            verify(payPalClient, never()).executeBillingAgreement(any());
        }

        @Test
        @DisplayName("should throw exception when token does not match")
        void shouldThrowExceptionWhenTokenDoesNotMatch() {
            CompleteLinkingCommand command = new CompleteLinkingCommand(SESSION_ID, "WRONG-TOKEN");

            LinkingSessionEntity session = createPendingSession();
            when(linkingSessionRepository.findById(SESSION_ID)).thenReturn(Optional.of(session));

            assertThatThrownBy(() -> handler.handle(command))
                    .isInstanceOf(InvalidLinkingTokenException.class)
                    .hasMessageContaining("mismatch");

            verify(payPalClient, never()).executeBillingAgreement(any());
        }

        @Test
        @DisplayName("should mark session as failed when PayPal execution fails")
        void shouldMarkSessionAsFailedWhenPayPalFails() {
            CompleteLinkingCommand command = new CompleteLinkingCommand(SESSION_ID, TOKEN);

            LinkingSessionEntity session = createPendingSession();
            when(linkingSessionRepository.findById(SESSION_ID)).thenReturn(Optional.of(session));

            when(payPalClient.executeBillingAgreement(TOKEN))
                    .thenThrow(new RuntimeException("PayPal error"));

            assertThatThrownBy(() -> handler.handle(command))
                    .isInstanceOf(LinkingExecutionException.class)
                    .hasMessageContaining("Failed to execute billing agreement");

            ArgumentCaptor<LinkingSessionEntity> sessionCaptor = ArgumentCaptor.forClass(LinkingSessionEntity.class);
            verify(linkingSessionRepository).save(sessionCaptor.capture());

            assertThat(sessionCaptor.getValue().getStatus()).isEqualTo("FAILED");
        }
    }

    private LinkingSessionEntity createPendingSession() {
        LinkingSessionEntity session = new LinkingSessionEntity();
        session.setSessionId(SESSION_ID);
        session.setUserId("user-123");
        session.setProvider("PAYPAL");
        session.setTokenId(TOKEN);
        session.setStatus("PENDING");
        session.setExpiresAt(Instant.now().plusSeconds(600)); // Not expired
        return session;
    }
}
