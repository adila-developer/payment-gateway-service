package com.adila.paymentgateway.presentation.controllers;

import com.adila.paymentgateway.application.handlers.CompleteLinkingHandler;
import com.adila.paymentgateway.application.handlers.CreatePGSessionForFundingHandler;
import com.adila.paymentgateway.application.handlers.InitiateLinkingHandler;
import com.adila.paymentgateway.application.handlers.ReferenceTransactionHandler;
import com.adila.paymentgateway.application.handlers.CreatePGSessionForFundingHandler.FundingSessionResult;
import com.adila.paymentgateway.domain.aggregates.PaymentSession;
import com.adila.paymentgateway.domain.repositories.PGSessionRepository;
import com.adila.paymentgateway.domain.valueobjects.*;
import com.adila.paymentgateway.presentation.dtos.CreateFundingSessionRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PaymentGatewayController.class)
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("PaymentGatewayController")
class PaymentGatewayControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private CreatePGSessionForFundingHandler createSessionHandler;

    @MockBean
    private PGSessionRepository sessionRepository;

    @MockBean
    private InitiateLinkingHandler initiateLinkingHandler;

    @MockBean
    private CompleteLinkingHandler completeLinkingHandler;

    @MockBean
    private ReferenceTransactionHandler referenceTransactionHandler;

    @Test
    @DisplayName("POST /api/v1/payments/funding-sessions - should create funding session")
    void shouldCreateFundingSession() throws Exception {
        // Given
        UUID transactionId = UUID.randomUUID();
        UUID walletId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        SessionId sessionId = SessionId.generate();

        CreateFundingSessionRequest request = CreateFundingSessionRequest.builder()
                .transactionId(transactionId)
                .walletId(walletId)
                .userId(userId)
                .amount(BigDecimal.valueOf(100))
                .currency("USD")
                .returnUrl("https://app.adila.com/callback")
                .cancelUrl("https://app.adila.com/cancel")
                .build();

        FundingSessionResult mockResult = new FundingSessionResult(
                sessionId,
                Status.PENDING_REDIRECT,
                "https://paypal.com/approve/123",
                "PAYPAL-ORDER-123"
        );

        when(createSessionHandler.handle(any())).thenReturn(mockResult);

        // When & Then
        mockMvc.perform(post("/api/v1/payments/funding-sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sessionId").value(sessionId.value().toString()))
                .andExpect(jsonPath("$.status").value("PENDING_REDIRECT"))
                .andExpect(jsonPath("$.approveUrl").value("https://paypal.com/approve/123"))
                .andExpect(jsonPath("$.providerOrderId").value("PAYPAL-ORDER-123"));
    }

    @Test
    @DisplayName("POST /api/v1/payments/funding-sessions - should return 400 for invalid request")
    void shouldReturn400ForInvalidRequest() throws Exception {
        // Given - missing required fields
        CreateFundingSessionRequest request = CreateFundingSessionRequest.builder()
                .amount(BigDecimal.valueOf(100))
                .build();

        // When & Then
        mockMvc.perform(post("/api/v1/payments/funding-sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors").isArray());
    }

    @Test
    @DisplayName("GET /api/v1/payments/sessions/{sessionId} - should return session")
    void shouldReturnSession() throws Exception {
        // Given
        UUID transactionId = UUID.randomUUID();
        UUID walletId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        SessionId sessionId = SessionId.generate();

        PaymentSession mockSession = PaymentSession.builder()
                .sessionId(sessionId)
                .transactionId(transactionId)
                .walletId(walletId)
                .userId(userId)
                .status(Status.PENDING_REDIRECT)
                .provider(ProviderType.PAYPAL)
                .amount(Money.of(BigDecimal.valueOf(100), "USD"))
                .providerOrderId(ProviderOrderId.from("ORDER-123"))
                .build();

        when(sessionRepository.findById(any(SessionId.class))).thenReturn(Optional.of(mockSession));

        // When & Then
        mockMvc.perform(get("/api/v1/payments/sessions/" + sessionId.value()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").value(sessionId.value().toString()))
                .andExpect(jsonPath("$.status").value("PENDING_REDIRECT"))
                .andExpect(jsonPath("$.provider").value("PAYPAL"));
    }

    @Test
    @DisplayName("GET /api/v1/payments/sessions/{sessionId} - should return 404 for not found")
    void shouldReturn404ForNotFound() throws Exception {
        // Given
        when(sessionRepository.findById(any(SessionId.class))).thenReturn(Optional.empty());

        // When & Then
        mockMvc.perform(get("/api/v1/payments/sessions/" + UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Not Found"));
    }
}
