package com.adila.paymentgateway.presentation.controllers;

import com.adila.paymentgateway.application.handlers.CompleteLinkingHandler;
import com.adila.paymentgateway.application.handlers.CompleteLinkingHandler.LinkingCompletionResult;
import com.adila.paymentgateway.application.handlers.InitiateLinkingHandler;
import com.adila.paymentgateway.application.handlers.InitiateLinkingHandler.LinkingInitiationResult;
import com.adila.paymentgateway.application.handlers.ReferenceTransactionHandler;
import com.adila.paymentgateway.application.handlers.ReferenceTransactionHandler.ReferenceTransactionResult;
import com.adila.paymentgateway.domain.repositories.PGSessionRepository;
import com.adila.paymentgateway.presentation.dtos.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PaymentGatewayController.class)
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("Linking API Integration Tests")
class LinkingApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private InitiateLinkingHandler initiateLinkingHandler;

    @MockBean
    private CompleteLinkingHandler completeLinkingHandler;

    @MockBean
    private ReferenceTransactionHandler referenceTransactionHandler;

    @MockBean
    private PGSessionRepository sessionRepository;

    @MockBean
    private com.adila.paymentgateway.application.handlers.CreatePGSessionForFundingHandler createSessionHandler;

    private static final UUID USER_ID = UUID.randomUUID();

    @Nested
    @DisplayName("POST /api/v1/payments/linking/initiate")
    class InitiateLinkingTests {

        @Test
        @DisplayName("should successfully initiate linking")
        void shouldSuccessfullyInitiateLinking() throws Exception {
            InitiateLinkingRequest request = new InitiateLinkingRequest(
                    USER_ID.toString(),
                    "https://app.adila.com/linking/complete",
                    "https://app.adila.com/linking/cancel"
            );

            when(initiateLinkingHandler.handle(any()))
                    .thenReturn(new LinkingInitiationResult(
                            "session-123",
                            "https://paypal.com/billing/authorize?token=TOKEN",
                            Instant.now().plusSeconds(900)
                    ));

            mockMvc.perform(post("/api/v1/payments/linking/initiate")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.sessionId").value("session-123"))
                    .andExpect(jsonPath("$.approveUrl").value("https://paypal.com/billing/authorize?token=TOKEN"))
                    .andExpect(jsonPath("$.expiresAt").isNotEmpty());

            verify(initiateLinkingHandler).handle(any());
        }

        @Test
        @DisplayName("should return 400 for missing userId")
        void shouldReturn400ForMissingUserId() throws Exception {
            String invalidRequest = """
                    {
                        "returnUrl": "https://app.adila.com/complete",
                        "cancelUrl": "https://app.adila.com/cancel"
                    }
                    """;

            mockMvc.perform(post("/api/v1/payments/linking/initiate")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(invalidRequest))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("POST /api/v1/payments/linking/complete")
    class CompleteLinkingTests {

        @Test
        @DisplayName("should successfully complete linking")
        void shouldSuccessfullyCompleteLinking() throws Exception {
            CompleteLinkingRequest request = new CompleteLinkingRequest(
                    "session-123",
                    "EC-TOKEN-456"
            );

            when(completeLinkingHandler.handle(any()))
                    .thenReturn(new LinkingCompletionResult(
                            "B-1234567890",
                            "PAYER-123",
                            "john@example.com",
                            "ACTIVE"
                    ));

            mockMvc.perform(post("/api/v1/payments/linking/complete")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.billingAgreementId").value("B-1234567890"))
                    .andExpect(jsonPath("$.payerId").value("PAYER-123"))
                    .andExpect(jsonPath("$.payerEmail").value("john@example.com"))
                    .andExpect(jsonPath("$.status").value("ACTIVE"));

            verify(completeLinkingHandler).handle(any());
        }

        @Test
        @DisplayName("should return 404 for session not found")
        void shouldReturn404ForSessionNotFound() throws Exception {
            CompleteLinkingRequest request = new CompleteLinkingRequest(
                    "non-existent-session",
                    "EC-TOKEN"
            );

            when(completeLinkingHandler.handle(any()))
                    .thenThrow(new CompleteLinkingHandler.LinkingSessionNotFoundException("non-existent-session"));

            mockMvc.perform(post("/api/v1/payments/linking/complete")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("should return 400 for expired session")
        void shouldReturn400ForExpiredSession() throws Exception {
            CompleteLinkingRequest request = new CompleteLinkingRequest(
                    "expired-session",
                    "EC-TOKEN"
            );

            when(completeLinkingHandler.handle(any()))
                    .thenThrow(new CompleteLinkingHandler.LinkingSessionExpiredException("expired-session"));

            mockMvc.perform(post("/api/v1/payments/linking/complete")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }
    }

    @Nested
    @DisplayName("POST /api/v1/payments/reference-transaction")
    class ReferenceTransactionTests {

        @Test
        @DisplayName("should successfully process reference transaction")
        void shouldSuccessfullyProcessReferenceTransaction() throws Exception {
            ReferenceTransactionRequest request = new ReferenceTransactionRequest(
                    "B-1234567890",
                    new BigDecimal("100.00"),
                    "USD",
                    UUID.randomUUID().toString()
            );

            when(referenceTransactionHandler.handle(any()))
                    .thenReturn(new ReferenceTransactionResult(
                            request.getTransactionId(),
                            "CAPTURE-789",
                            "COMPLETED",
                            new BigDecimal("100.00"),
                            "USD"
                    ));

            mockMvc.perform(post("/api/v1/payments/reference-transaction")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.captureId").value("CAPTURE-789"))
                    .andExpect(jsonPath("$.status").value("COMPLETED"))
                    .andExpect(jsonPath("$.amount").value(100.00));

            verify(referenceTransactionHandler).handle(any());
        }

        @Test
        @DisplayName("should return 400 for missing billing agreement ID")
        void shouldReturn400ForMissingBillingAgreementId() throws Exception {
            String invalidRequest = """
                    {
                        "amount": 100.00,
                        "currencyCode": "USD",
                        "transactionId": "txn-123"
                    }
                    """;

            mockMvc.perform(post("/api/v1/payments/reference-transaction")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(invalidRequest))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("should return 500 when reference transaction fails")
        void shouldReturn500WhenReferenceTransactionFails() throws Exception {
            ReferenceTransactionRequest request = new ReferenceTransactionRequest(
                    "B-INVALID",
                    new BigDecimal("100.00"),
                    "USD",
                    UUID.randomUUID().toString()
            );

            when(referenceTransactionHandler.handle(any()))
                    .thenThrow(new ReferenceTransactionHandler.ReferenceTransactionException(
                            "Billing agreement not found", new RuntimeException()));

            mockMvc.perform(post("/api/v1/payments/reference-transaction")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isInternalServerError());
        }
    }

    @Nested
    @DisplayName("DELETE /api/v1/payments/linking/{billingAgreementId}")
    class RevokeLinkingTests {

        @Test
        @DisplayName("should successfully revoke billing agreement")
        void shouldSuccessfullyRevokeBillingAgreement() throws Exception {
            mockMvc.perform(delete("/api/v1/payments/linking/B-1234567890"))
                    .andExpect(status().isNoContent());
        }
    }
}
