package com.adila.paymentgateway.application.ports;

import com.adila.paymentgateway.application.ports.paypal.dto.*;
import com.adila.paymentgateway.domain.valueobjects.Money;
import com.adila.paymentgateway.domain.valueobjects.Signature;

/**
 * Port interface for PayPal API operations.
 * Implementation in infrastructure layer.
 */
public interface PayPalClientPort {

    /**
     * Create a PayPal order for deposit.
     */
    CreateOrderResponse createOrder(CreateOrderRequest request);

    /**
     * Capture a PayPal order (after user approval).
     */
    CaptureOrderResponse captureOrder(String orderId);

    /**
     * Get order details.
     */
    OrderDetails getOrderDetails(String orderId);

    /**
     * Verify webhook signature via PayPal API.
     */
    boolean verifyWebhookSignature(Signature signature, String body, String webhookId);

    // ==================== Billing Agreement Methods ====================

    /**
     * Create a billing agreement token for account linking.
     * User must approve this to establish the billing agreement.
     */
    BillingAgreementTokenResponse createBillingAgreementToken(CreateBillingAgreementRequest request);

    /**
     * Execute billing agreement after user approval.
     * Returns the billing agreement ID for future reference transactions.
     */
    BillingAgreement executeBillingAgreement(String token);

    /**
     * Charge user using an existing billing agreement (reference transaction).
     * No user interaction required - payment is processed immediately.
     */
    ReferenceTransactionResponse chargeByBillingAgreement(String billingAgreementId, Money amount, String transactionId);

    /**
     * Cancel/revoke a billing agreement.
     */
    void cancelBillingAgreement(String billingAgreementId);

    /**
     * Get billing agreement details.
     */
    BillingAgreementDetails getBillingAgreementDetails(String billingAgreementId);
}
