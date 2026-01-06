package com.adila.paymentgateway.infrastructure.integrations.paypal;

import com.adila.paymentgateway.application.exception.ProviderException;
import com.adila.paymentgateway.application.ports.PayPalClientPort;
import com.adila.paymentgateway.application.ports.paypal.dto.*;
import com.adila.paymentgateway.domain.valueobjects.Money;
import com.adila.paymentgateway.domain.valueobjects.Signature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/**
 * PayPal API client adapter implementing PayPalClientPort.
 */
@Component
@Slf4j
public class PayPalClientAdapter implements PayPalClientPort {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${paypal.base-url:https://api-m.sandbox.paypal.com}")
    private String baseUrl;

    @Value("${paypal.client-id}")
    private String clientId;

    @Value("${paypal.client-secret}")
    private String clientSecret;

    @Value("${paypal.webhook.id:}")
    private String webhookId;

    private String cachedAccessToken;
    private long tokenExpiresAt;

    public PayPalClientAdapter(RestTemplate restTemplate, ObjectMapper objectMapper) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public CreateOrderResponse createOrder(CreateOrderRequest request) {
        log.info("Creating PayPal order for transaction: {}, amount: {}",
                request.transactionId(), request.amount());

        String accessToken = getAccessToken();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(accessToken);
        headers.set("PayPal-Request-Id", request.transactionId().toString());

        Map<String, Object> orderRequest = buildOrderRequest(request);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(orderRequest, headers);

        try {
            ResponseEntity<JsonNode> response = restTemplate.exchange(
                    baseUrl + "/v2/checkout/orders",
                    HttpMethod.POST,
                    entity,
                    JsonNode.class
            );

            JsonNode body = response.getBody();
            if (body == null) {
                throw ProviderException.invalidResponse("PayPal", "Empty response");
            }

            String orderId = body.path("id").asText();
            String status = body.path("status").asText();
            String approveUrl = extractApproveUrl(body);

            log.info("PayPal order created: orderId={}, status={}", orderId, status);

            return new CreateOrderResponse(orderId, status, approveUrl, null);

        } catch (ProviderException e) {
            throw e;
        } catch (ResourceAccessException e) {
            log.error("PayPal timeout creating order: {}", e.getMessage(), e);
            throw ProviderException.timeout("PayPal", e.getMessage());
        } catch (Exception e) {
            log.error("Failed to create PayPal order: {}", e.getMessage(), e);
            throw ProviderException.error("PayPal", "Failed to create order: " + e.getMessage(), e);
        }
    }

    @Override
    public CaptureOrderResponse captureOrder(String orderId) {
        log.info("Capturing PayPal order: {}", orderId);

        String accessToken = getAccessToken();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(accessToken);

        HttpEntity<String> entity = new HttpEntity<>("{}", headers);

        try {
            ResponseEntity<JsonNode> response = restTemplate.exchange(
                    baseUrl + "/v2/checkout/orders/" + orderId + "/capture",
                    HttpMethod.POST,
                    entity,
                    JsonNode.class
            );

            JsonNode body = response.getBody();
            if (body == null) {
                throw ProviderException.invalidResponse("PayPal", "Empty capture response");
            }

            String status = body.path("status").asText();
            JsonNode capture = body.path("purchase_units").get(0).path("payments").path("captures").get(0);
            String captureId = capture.path("id").asText();
            String amountValue = capture.path("amount").path("value").asText();
            String currency = capture.path("amount").path("currency_code").asText();
            Money capturedAmount = new Money(new BigDecimal(amountValue), currency);

            JsonNode payer = body.path("payer");
            String payerId = payer.path("payer_id").asText();
            String payerEmail = payer.path("email_address").asText();

            log.info("PayPal order captured: orderId={}, captureId={}, status={}",
                    orderId, captureId, status);

            return new CaptureOrderResponse(orderId, captureId, status, capturedAmount, payerId, payerEmail);

        } catch (ProviderException e) {
            throw e;
        } catch (ResourceAccessException e) {
            log.error("PayPal timeout capturing order: {}", e.getMessage(), e);
            throw ProviderException.timeout("PayPal", e.getMessage());
        } catch (Exception e) {
            log.error("Failed to capture PayPal order: {}", e.getMessage(), e);
            throw ProviderException.error("PayPal", "Failed to capture order: " + e.getMessage(), e);
        }
    }

    @Override
    public OrderDetails getOrderDetails(String orderId) {
        log.debug("Getting PayPal order details: {}", orderId);

        String accessToken = getAccessToken();

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);

        HttpEntity<Void> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<JsonNode> response = restTemplate.exchange(
                    baseUrl + "/v2/checkout/orders/" + orderId,
                    HttpMethod.GET,
                    entity,
                    JsonNode.class
            );

            JsonNode body = response.getBody();
            if (body == null) {
                throw ProviderException.invalidResponse("PayPal", "Empty response");
            }

            String status = body.path("status").asText();
            JsonNode amountNode = body.path("purchase_units").get(0).path("amount");
            String amountValue = amountNode.path("value").asText();
            String currency = amountNode.path("currency_code").asText();
            Money amount = new Money(new BigDecimal(amountValue), currency);

            JsonNode payer = body.path("payer");
            String payerId = payer.isMissingNode() ? null : payer.path("payer_id").asText();
            String payerEmail = payer.isMissingNode() ? null : payer.path("email_address").asText();

            return new OrderDetails(orderId, status, amount, payerId, payerEmail);

        } catch (Exception e) {
            log.error("Failed to get PayPal order details: {}", e.getMessage(), e);
            throw ProviderException.error("PayPal", "Failed to get PayPal order details: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean verifyWebhookSignature(Signature signature, String body, String configuredWebhookId) {
        log.debug("Verifying PayPal webhook signature");

        if (signature == null || !signature.isCompleteForPayPal()) {
            log.warn("Incomplete signature data for webhook verification");
            return false;
        }

        String accessToken = getAccessToken();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(accessToken);

        Map<String, Object> verifyRequest = new HashMap<>();
        verifyRequest.put("auth_algo", signature.authAlgo());
        verifyRequest.put("cert_url", signature.certUrl());
        verifyRequest.put("transmission_id", signature.transmissionId());
        verifyRequest.put("transmission_sig", signature.transmissionSig());
        verifyRequest.put("transmission_time", signature.transmissionTime());
        verifyRequest.put("webhook_id", configuredWebhookId != null ? configuredWebhookId : webhookId);
        verifyRequest.put("webhook_event", parseWebhookBody(body));

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(verifyRequest, headers);

        try {
            ResponseEntity<JsonNode> response = restTemplate.exchange(
                    baseUrl + "/v1/notifications/verify-webhook-signature",
                    HttpMethod.POST,
                    entity,
                    JsonNode.class
            );

            JsonNode responseBody = response.getBody();
            if (responseBody == null) {
                return false;
            }

            String verificationStatus = responseBody.path("verification_status").asText();
            boolean verified = "SUCCESS".equals(verificationStatus);

            log.debug("PayPal webhook signature verification: {}", verificationStatus);
            return verified;

        } catch (Exception e) {
            log.error("Failed to verify PayPal webhook signature: {}", e.getMessage(), e);
            return false;
        }
    }

    // ==================== Billing Agreement Methods ====================

    @Override
    public BillingAgreementTokenResponse createBillingAgreementToken(CreateBillingAgreementRequest request) {
        log.info("Creating billing agreement token for user: {}", request.userId());

        String accessToken = getAccessToken();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(accessToken);

        Map<String, Object> agreementRequest = buildBillingAgreementTokenRequest(request);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(agreementRequest, headers);

        try {
            ResponseEntity<JsonNode> response = restTemplate.exchange(
                    baseUrl + "/v1/billing-agreements/agreement-tokens",
                    HttpMethod.POST,
                    entity,
                    JsonNode.class
            );

            JsonNode body = response.getBody();
            if (body == null) {
                throw ProviderException.invalidResponse("PayPal", "Empty billing agreement token response");
            }

            String tokenId = body.path("token_id").asText();
            String approveUrl = extractLinkByRel(body, "approval_url");

            log.info("Billing agreement token created: tokenId={}", tokenId);

            return new BillingAgreementTokenResponse(tokenId, approveUrl);

        } catch (Exception e) {
            log.error("Failed to create billing agreement token: {}", e.getMessage(), e);
            throw ProviderException.error("PayPal", "Failed to create billing agreement token: " + e.getMessage(), e);
        }
    }

    @Override
    public BillingAgreement executeBillingAgreement(String token) {
        log.info("Executing billing agreement for token: {}", token);

        String accessToken = getAccessToken();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(accessToken);

        HttpEntity<String> entity = new HttpEntity<>("{}", headers);

        try {
            ResponseEntity<JsonNode> response = restTemplate.exchange(
                    baseUrl + "/v1/billing-agreements/agreements",
                    HttpMethod.POST,
                    entity,
                    JsonNode.class
            );

            JsonNode body = response.getBody();
            if (body == null) {
                throw ProviderException.invalidResponse("PayPal", "Empty billing agreement execution response");
            }

            String billingAgreementId = body.path("id").asText();
            String status = body.path("state").asText();
            JsonNode payer = body.path("payer").path("payer_info");
            String payerId = payer.path("payer_id").asText();
            String payerEmail = payer.path("email").asText();

            log.info("Billing agreement executed: billingAgreementId={}, status={}", billingAgreementId, status);

            return new BillingAgreement(billingAgreementId, payerId, payerEmail, status);

        } catch (Exception e) {
            log.error("Failed to execute billing agreement: {}", e.getMessage(), e);
            throw ProviderException.error("PayPal", "Failed to execute billing agreement: " + e.getMessage(), e);
        }
    }

    @Override
    public ReferenceTransactionResponse chargeByBillingAgreement(String billingAgreementId, Money amount, String transactionId) {
        log.info("Charging via billing agreement: billingAgreementId={}, amount={}, transactionId={}",
                billingAgreementId, amount, transactionId);

        String accessToken = getAccessToken();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(accessToken);
        headers.set("PayPal-Request-Id", transactionId);

        Map<String, Object> paymentRequest = buildReferenceTransactionRequest(billingAgreementId, amount, transactionId);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(paymentRequest, headers);

        try {
            ResponseEntity<JsonNode> response = restTemplate.exchange(
                    baseUrl + "/v1/payments/payment",
                    HttpMethod.POST,
                    entity,
                    JsonNode.class
            );

            JsonNode body = response.getBody();
            if (body == null) {
                throw ProviderException.invalidResponse("PayPal", "Empty reference transaction response");
            }

            String paymentId = body.path("id").asText();
            String state = body.path("state").asText();

            // Extract capture ID from transactions
            JsonNode transactions = body.path("transactions");
            String captureId = null;
            if (transactions.isArray() && transactions.size() > 0) {
                JsonNode relatedResources = transactions.get(0).path("related_resources");
                if (relatedResources.isArray() && relatedResources.size() > 0) {
                    captureId = relatedResources.get(0).path("sale").path("id").asText();
                }
            }

            log.info("Reference transaction completed: paymentId={}, captureId={}, status={}",
                    paymentId, captureId, state);

            return new ReferenceTransactionResponse(transactionId, captureId, state, amount);

        } catch (Exception e) {
            log.error("Failed to charge via billing agreement: {}", e.getMessage(), e);
            throw ProviderException.error("PayPal", "Failed to charge via billing agreement: " + e.getMessage(), e);
        }
    }

    @Override
    public void cancelBillingAgreement(String billingAgreementId) {
        log.info("Cancelling billing agreement: {}", billingAgreementId);

        String accessToken = getAccessToken();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(accessToken);

        Map<String, String> cancelRequest = new HashMap<>();
        cancelRequest.put("note", "User requested cancellation");

        HttpEntity<Map<String, String>> entity = new HttpEntity<>(cancelRequest, headers);

        try {
            restTemplate.exchange(
                    baseUrl + "/v1/billing-agreements/agreements/" + billingAgreementId + "/cancel",
                    HttpMethod.POST,
                    entity,
                    Void.class
            );

            log.info("Billing agreement cancelled: {}", billingAgreementId);

        } catch (Exception e) {
            log.error("Failed to cancel billing agreement: {}", e.getMessage(), e);
            throw ProviderException.error("PayPal", "Failed to cancel billing agreement: " + e.getMessage(), e);
        }
    }

    @Override
    public BillingAgreementDetails getBillingAgreementDetails(String billingAgreementId) {
        log.debug("Getting billing agreement details: {}", billingAgreementId);

        String accessToken = getAccessToken();

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);

        HttpEntity<Void> entity = new HttpEntity<>(headers);

        try {
            ResponseEntity<JsonNode> response = restTemplate.exchange(
                    baseUrl + "/v1/billing-agreements/agreements/" + billingAgreementId,
                    HttpMethod.GET,
                    entity,
                    JsonNode.class
            );

            JsonNode body = response.getBody();
            if (body == null) {
                throw ProviderException.invalidResponse("PayPal", "Empty billing agreement details response");
            }

            String status = body.path("state").asText();
            String description = body.path("description").asText();
            JsonNode payer = body.path("payer").path("payer_info");
            String payerId = payer.path("payer_id").asText();
            String payerEmail = payer.path("email").asText();

            return new BillingAgreementDetails(billingAgreementId, status, payerId, payerEmail, description);

        } catch (Exception e) {
            log.error("Failed to get billing agreement details: {}", e.getMessage(), e);
            throw ProviderException.error("PayPal", "Failed to get billing agreement details: " + e.getMessage(), e);
        }
    }

    // ==================== Private Methods ====================

    private String getAccessToken() {
        if (cachedAccessToken != null && System.currentTimeMillis() < tokenExpiresAt) {
            return cachedAccessToken;
        }

        log.debug("Obtaining new PayPal access token");

        String credentials = clientId + ":" + clientSecret;
        String encodedCredentials = Base64.getEncoder()
                .encodeToString(credentials.getBytes(StandardCharsets.UTF_8));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        headers.set("Authorization", "Basic " + encodedCredentials);

        HttpEntity<String> entity = new HttpEntity<>("grant_type=client_credentials", headers);

        try {
            ResponseEntity<JsonNode> response = restTemplate.exchange(
                    baseUrl + "/v1/oauth2/token",
                    HttpMethod.POST,
                    entity,
                    JsonNode.class
            );

            JsonNode body = response.getBody();
            if (body == null) {
                throw ProviderException.invalidResponse("PayPal", "Empty OAuth token response");
            }

            cachedAccessToken = body.path("access_token").asText();
            int expiresIn = body.path("expires_in").asInt(3600);
            // Expire 60 seconds early to be safe
            tokenExpiresAt = System.currentTimeMillis() + (expiresIn - 60) * 1000L;

            log.debug("PayPal access token obtained, expires in {} seconds", expiresIn);
            return cachedAccessToken;

        } catch (Exception e) {
            log.error("Failed to obtain PayPal access token: {}", e.getMessage(), e);
            throw ProviderException.error("PayPal", "Failed to obtain PayPal access token: " + e.getMessage(), e);
        }
    }

    private Map<String, Object> buildOrderRequest(CreateOrderRequest request) {
        Map<String, Object> orderRequest = new HashMap<>();
        orderRequest.put("intent", "CAPTURE");

        Map<String, Object> purchaseUnit = new HashMap<>();
        purchaseUnit.put("reference_id", request.transactionId().toString());

        Map<String, String> amount = new HashMap<>();
        amount.put("currency_code", request.amount().currency());
        amount.put("value", request.amount().amount().toPlainString());
        purchaseUnit.put("amount", amount);

        orderRequest.put("purchase_units", new Object[]{purchaseUnit});

        Map<String, Object> appContext = new HashMap<>();
        appContext.put("return_url", request.returnUrl().value());
        appContext.put("cancel_url", request.cancelUrl().value());
        appContext.put("brand_name", "Adila Wallet");
        appContext.put("landing_page", "LOGIN");
        appContext.put("user_action", "PAY_NOW");
        orderRequest.put("application_context", appContext);

        return orderRequest;
    }

    private Map<String, Object> buildBillingAgreementTokenRequest(CreateBillingAgreementRequest request) {
        Map<String, Object> agreementRequest = new HashMap<>();

        Map<String, String> payer = new HashMap<>();
        payer.put("payment_method", "PAYPAL");
        agreementRequest.put("payer", payer);

        Map<String, Object> plan = new HashMap<>();
        plan.put("type", "MERCHANT_INITIATED_BILLING");
        plan.put("merchant_preferences", buildMerchantPreferences(request));
        agreementRequest.put("plan", plan);

        String description = request.description() != null ? request.description() : "Adila Wallet - PayPal Account Linking";
        agreementRequest.put("description", description);

        return agreementRequest;
    }

    private Map<String, Object> buildMerchantPreferences(CreateBillingAgreementRequest request) {
        Map<String, Object> preferences = new HashMap<>();
        preferences.put("return_url", request.returnUrl().value());
        preferences.put("cancel_url", request.cancelUrl().value());
        preferences.put("accepted_pymt_type", "INSTANT");
        preferences.put("skip_shipping_address", true);
        preferences.put("immutable_shipping_address", true);
        return preferences;
    }

    private Map<String, Object> buildReferenceTransactionRequest(String billingAgreementId, Money amount, String transactionId) {
        Map<String, Object> paymentRequest = new HashMap<>();
        paymentRequest.put("intent", "sale");

        Map<String, Object> payer = new HashMap<>();
        payer.put("payment_method", "PAYPAL");

        Map<String, String> fundingInstrument = new HashMap<>();
        fundingInstrument.put("billing_agreement_id", billingAgreementId);

        Map<String, Object> billingMap = new HashMap<>();
        billingMap.put("billing", fundingInstrument);
        payer.put("funding_instruments", new Object[]{billingMap});
        paymentRequest.put("payer", payer);

        Map<String, Object> transaction = new HashMap<>();
        Map<String, String> amountMap = new HashMap<>();
        amountMap.put("total", amount.amount().toPlainString());
        amountMap.put("currency", amount.currency());
        transaction.put("amount", amountMap);
        transaction.put("description", "Adila Wallet Deposit");
        transaction.put("invoice_number", transactionId);
        paymentRequest.put("transactions", new Object[]{transaction});

        return paymentRequest;
    }

    private String extractApproveUrl(JsonNode orderResponse) {
        JsonNode links = orderResponse.path("links");
        if (links.isArray()) {
            for (JsonNode link : links) {
                if ("approve".equals(link.path("rel").asText())) {
                    return link.path("href").asText();
                }
            }
        }
        return null;
    }

    private String extractLinkByRel(JsonNode response, String rel) {
        JsonNode links = response.path("links");
        if (links.isArray()) {
            for (JsonNode link : links) {
                if (rel.equals(link.path("rel").asText())) {
                    return link.path("href").asText();
                }
            }
        }
        return null;
    }

    private Object parseWebhookBody(String body) {
        try {
            return objectMapper.readValue(body, Object.class);
        } catch (Exception e) {
            log.warn("Failed to parse webhook body as JSON, using raw string");
            return body;
        }
    }
}
