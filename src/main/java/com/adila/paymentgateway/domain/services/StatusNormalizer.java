package com.adila.paymentgateway.domain.services;

import com.adila.paymentgateway.domain.valueobjects.ProviderType;
import com.adila.paymentgateway.domain.valueobjects.ReasonCode;
import com.adila.paymentgateway.domain.valueobjects.Status;
import org.springframework.stereotype.Service;

/**
 * Domain service for normalizing provider-specific statuses and reason codes
 * to internal domain values.
 */
@Service
public class StatusNormalizer {

    /**
     * Normalize PayPal order status to internal status.
     */
    public Status normalizePayPalOrderStatus(String paypalStatus) {
        if (paypalStatus == null) {
            return Status.FAILED;
        }

        return switch (paypalStatus.toUpperCase()) {
            case "CREATED" -> Status.CREATED;
            case "SAVED", "APPROVED", "PAYER_ACTION_REQUIRED" -> Status.PENDING_REDIRECT;
            case "VOIDED" -> Status.FAILED;
            case "COMPLETED" -> Status.SETTLED;
            default -> Status.FAILED;
        };
    }

    /**
     * Normalize PayPal capture status to internal status.
     */
    public Status normalizePayPalCaptureStatus(String captureStatus) {
        if (captureStatus == null) {
            return Status.FAILED;
        }

        return switch (captureStatus.toUpperCase()) {
            case "COMPLETED" -> Status.SETTLED;
            case "DECLINED", "FAILED" -> Status.FAILED;
            case "PENDING", "PARTIALLY_REFUNDED", "REFUNDED" -> Status.AUTHORIZED;
            default -> Status.FAILED;
        };
    }

    /**
     * Normalize provider status based on provider type.
     */
    public Status normalize(ProviderType provider, String providerStatus) {
        return switch (provider) {
            case PAYPAL -> normalizePayPalOrderStatus(providerStatus);
            case CARD -> normalizeCardStatus(providerStatus);
            case BANK -> normalizeBankStatus(providerStatus);
            case MERCHANT -> normalizeMerchantStatus(providerStatus);
        };
    }

    /**
     * Normalize card processor status (future).
     */
    public Status normalizeCardStatus(String cardStatus) {
        if (cardStatus == null) {
            return Status.FAILED;
        }

        return switch (cardStatus.toUpperCase()) {
            case "APPROVED", "AUTHORIZED" -> Status.AUTHORIZED;
            case "CAPTURED", "SETTLED" -> Status.SETTLED;
            case "DECLINED", "FAILED", "ERROR" -> Status.FAILED;
            case "PENDING_3DS" -> Status.PENDING_3DS;
            default -> Status.FAILED;
        };
    }

    /**
     * Normalize bank connector status (future).
     */
    public Status normalizeBankStatus(String bankStatus) {
        if (bankStatus == null) {
            return Status.FAILED;
        }

        return switch (bankStatus.toUpperCase()) {
            case "SUCCESS", "COMPLETED" -> Status.SETTLED;
            case "PENDING" -> Status.AUTHORIZED;
            case "REJECTED", "FAILED" -> Status.FAILED;
            default -> Status.FAILED;
        };
    }

    /**
     * Normalize merchant network status (future).
     */
    public Status normalizeMerchantStatus(String merchantStatus) {
        if (merchantStatus == null) {
            return Status.FAILED;
        }

        return switch (merchantStatus.toUpperCase()) {
            case "APPROVED", "AUTHORIZED" -> Status.AUTHORIZED;
            case "COMPLETED", "SETTLED" -> Status.SETTLED;
            case "DECLINED", "FAILED" -> Status.FAILED;
            default -> Status.FAILED;
        };
    }

    /**
     * Normalize provider error to reason code.
     */
    public ReasonCode normalizeReason(ProviderType provider, String providerError) {
        return switch (provider) {
            case PAYPAL -> ReasonCode.fromPayPalError(providerError);
            case CARD -> normalizeCardReason(providerError);
            case BANK -> normalizeBankReason(providerError);
            case MERCHANT -> normalizeMerchantReason(providerError);
        };
    }

    private ReasonCode normalizeCardReason(String error) {
        if (error == null) return ReasonCode.UNKNOWN;
        return switch (error.toUpperCase()) {
            case "INSUFFICIENT_FUNDS" -> ReasonCode.INSUFFICIENT_FUNDS;
            case "DECLINED" -> ReasonCode.CARD_DECLINED;
            case "EXPIRED" -> ReasonCode.EXPIRED_CARD;
            case "FRAUD" -> ReasonCode.FRAUD_DETECTED;
            default -> ReasonCode.UNKNOWN;
        };
    }

    private ReasonCode normalizeBankReason(String error) {
        if (error == null) return ReasonCode.UNKNOWN;
        return switch (error.toUpperCase()) {
            case "INVALID_ACCOUNT" -> ReasonCode.INVALID_ACCOUNT;
            case "INSUFFICIENT_FUNDS" -> ReasonCode.INSUFFICIENT_FUNDS;
            case "LIMIT_EXCEEDED" -> ReasonCode.LIMIT_EXCEEDED;
            default -> ReasonCode.UNKNOWN;
        };
    }

    private ReasonCode normalizeMerchantReason(String error) {
        if (error == null) return ReasonCode.UNKNOWN;
        return switch (error.toUpperCase()) {
            case "DECLINED" -> ReasonCode.CARD_DECLINED;
            case "TIMEOUT" -> ReasonCode.PROVIDER_TIMEOUT;
            default -> ReasonCode.UNKNOWN;
        };
    }
}
