package com.adila.paymentgateway.infrastructure.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * Configuration properties for payment limits.
 * <p>
 * Supports:
 * - Global minimum/maximum amounts
 * - Currency-specific limits
 * - Daily transaction limits (future use)
 */
@Configuration
@ConfigurationProperties(prefix = "payment.limits")
@Getter
@Setter
public class PaymentLimitProperties {

    /**
     * Default minimum transaction amount (applies to all currencies unless overridden).
     */
    private BigDecimal minAmount = new BigDecimal("0.01");

    /**
     * Default maximum transaction amount (applies to all currencies unless overridden).
     */
    private BigDecimal maxAmount = new BigDecimal("100000.00");

    /**
     * Daily transaction limit per user (future use).
     */
    private BigDecimal dailyLimit = new BigDecimal("500000.00");

    /**
     * Currency-specific minimum amounts.
     * Key: currency code (e.g., "USD", "EUR")
     * Value: minimum amount
     */
    private Map<String, BigDecimal> currencyMinAmounts = new HashMap<>();

    /**
     * Currency-specific maximum amounts.
     * Key: currency code (e.g., "USD", "EUR")
     * Value: maximum amount
     */
    private Map<String, BigDecimal> currencyMaxAmounts = new HashMap<>();

    /**
     * Get minimum amount for a specific currency, falling back to default.
     */
    public BigDecimal getMinAmountForCurrency(String currency) {
        return currencyMinAmounts.getOrDefault(currency.toUpperCase(), minAmount);
    }

    /**
     * Get maximum amount for a specific currency, falling back to default.
     */
    public BigDecimal getMaxAmountForCurrency(String currency) {
        return currencyMaxAmounts.getOrDefault(currency.toUpperCase(), maxAmount);
    }
}
