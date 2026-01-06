package com.adila.paymentgateway.domain.valueobjects;

/**
 * Supported payment providers.
 * MVP focuses on PayPal; others are for future expansion.
 */
public enum ProviderType {
    /**
     * PayPal payment provider (MVP).
     */
    PAYPAL,

    /**
     * Card payment processor with 3DS support (future).
     */
    CARD,

    /**
     * Bank connector for deposits/payouts (future).
     */
    BANK,

    /**
     * Merchant payment networks - QR/POS/USSD (future).
     */
    MERCHANT
}
