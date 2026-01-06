package com.adila.paymentgateway.application.handlers;

import com.adila.paymentgateway.application.handlers.InitiateLinkingHandler.InitiateLinkingCommand;
import com.adila.paymentgateway.application.handlers.InitiateLinkingHandler.LinkingInitiationResult;
import com.adila.paymentgateway.application.ports.PayPalClientPort;
import com.adila.paymentgateway.application.ports.PayPalClientPort.BillingAgreementTokenResponse;
import com.adila.paymentgateway.application.ports.PayPalClientPort.CreateBillingAgreementRequest;
import com.adila.paymentgateway.domain.repositories.LinkingSessionRepository;
import com.adila.paymentgateway.domain.valueobjects.ReturnUrl;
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
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("InitiateLinkingHandler Unit Tests")
class InitiateLinkingHandlerTest {

    @Mock
    private PayPalClientPort payPalClient;

    @Mock
    private LinkingSessionRepository linkingSessionRepository;

    private InitiateLinkingHandler handler;

    private static final UUID USER_ID = UUID.randomUUID();
    private static final String RETURN_URL = "https://app.adila.com/linking/complete";
    private static final String CANCEL_URL = "https://app.adila.com/linking/cancel";

    @BeforeEach
    void setUp() {
        handler = new InitiateLinkingHandler(payPalClient, linkingSessionRepository);
    }

    @Nested
    @DisplayName("Handle Initiate Linking")
    class HandleInitiateLinking {

        @Test
        @DisplayName("should create new linking session when no pending session exists")
        void shouldCreateNewLinkingSession() {
            InitiateLinkingCommand command = new InitiateLinkingCommand(
                    USER_ID,
                    ReturnUrl.from(RETURN_URL),
                    ReturnUrl.from(CANCEL_URL)
            );

            when(linkingSessionRepository.findPendingByUserId(USER_ID.toString(), "PAYPAL"))
                    .thenReturn(Optional.empty());

            when(payPalClient.createBillingAgreementToken(any(CreateBillingAgreementRequest.class)))
                    .thenReturn(new BillingAgreementTokenResponse(
                            "TOKEN-123",
                            "https://paypal.com/billing/authorize?token=TOKEN-123"
                    ));

            LinkingInitiationResult result = handler.handle(command);

            assertThat(result).isNotNull();
            assertThat(result.sessionId()).isNotNull();
            assertThat(result.approveUrl()).isEqualTo("https://paypal.com/billing/authorize?token=TOKEN-123");
            assertThat(result.expiresAt()).isAfter(Instant.now());

            ArgumentCaptor<LinkingSessionEntity> sessionCaptor = ArgumentCaptor.forClass(LinkingSessionEntity.class);
            verify(linkingSessionRepository).save(sessionCaptor.capture());

            LinkingSessionEntity savedSession = sessionCaptor.getValue();
            assertThat(savedSession.getUserId()).isEqualTo(USER_ID.toString());
            assertThat(savedSession.getProvider()).isEqualTo("PAYPAL");
            assertThat(savedSession.getTokenId()).isEqualTo("TOKEN-123");
            assertThat(savedSession.getStatus()).isEqualTo("PENDING");
        }

        @Test
        @DisplayName("should return existing pending session if not expired")
        void shouldReturnExistingPendingSession() {
            InitiateLinkingCommand command = new InitiateLinkingCommand(
                    USER_ID,
                    ReturnUrl.from(RETURN_URL),
                    ReturnUrl.from(CANCEL_URL)
            );

            LinkingSessionEntity existingSession = new LinkingSessionEntity();
            existingSession.setSessionId("existing-session-id");
            existingSession.setApproveUrl("https://paypal.com/existing");
            existingSession.setExpiresAt(Instant.now().plusSeconds(600)); // Not expired

            when(linkingSessionRepository.findPendingByUserId(USER_ID.toString(), "PAYPAL"))
                    .thenReturn(Optional.of(existingSession));

            LinkingInitiationResult result = handler.handle(command);

            assertThat(result.sessionId()).isEqualTo("existing-session-id");
            assertThat(result.approveUrl()).isEqualTo("https://paypal.com/existing");

            verify(payPalClient, never()).createBillingAgreementToken(any());
            verify(linkingSessionRepository, never()).save(any());
        }

        @Test
        @DisplayName("should delete expired session and create new one")
        void shouldDeleteExpiredSessionAndCreateNew() {
            InitiateLinkingCommand command = new InitiateLinkingCommand(
                    USER_ID,
                    ReturnUrl.from(RETURN_URL),
                    ReturnUrl.from(CANCEL_URL)
            );

            LinkingSessionEntity expiredSession = new LinkingSessionEntity();
            expiredSession.setSessionId("expired-session-id");
            expiredSession.setExpiresAt(Instant.now().minusSeconds(600)); // Expired

            when(linkingSessionRepository.findPendingByUserId(USER_ID.toString(), "PAYPAL"))
                    .thenReturn(Optional.of(expiredSession));

            when(payPalClient.createBillingAgreementToken(any(CreateBillingAgreementRequest.class)))
                    .thenReturn(new BillingAgreementTokenResponse(
                            "NEW-TOKEN",
                            "https://paypal.com/new"
                    ));

            LinkingInitiationResult result = handler.handle(command);

            assertThat(result.sessionId()).isNotEqualTo("expired-session-id");
            assertThat(result.approveUrl()).isEqualTo("https://paypal.com/new");

            verify(linkingSessionRepository).deleteById("expired-session-id");
            verify(linkingSessionRepository).save(any(LinkingSessionEntity.class));
        }

        @Test
        @DisplayName("should pass correct parameters to PayPal client")
        void shouldPassCorrectParametersToPayPalClient() {
            InitiateLinkingCommand command = new InitiateLinkingCommand(
                    USER_ID,
                    ReturnUrl.from(RETURN_URL),
                    ReturnUrl.from(CANCEL_URL)
            );

            when(linkingSessionRepository.findPendingByUserId(any(), any()))
                    .thenReturn(Optional.empty());

            when(payPalClient.createBillingAgreementToken(any(CreateBillingAgreementRequest.class)))
                    .thenReturn(new BillingAgreementTokenResponse("TOKEN", "URL"));

            handler.handle(command);

            ArgumentCaptor<CreateBillingAgreementRequest> requestCaptor =
                    ArgumentCaptor.forClass(CreateBillingAgreementRequest.class);
            verify(payPalClient).createBillingAgreementToken(requestCaptor.capture());

            CreateBillingAgreementRequest capturedRequest = requestCaptor.getValue();
            assertThat(capturedRequest.userId()).isEqualTo(USER_ID);
            assertThat(capturedRequest.returnUrl().value()).isEqualTo(RETURN_URL);
            assertThat(capturedRequest.cancelUrl().value()).isEqualTo(CANCEL_URL);
        }
    }
}
