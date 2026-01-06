package com.adila.paymentgateway.application.service;

import com.adila.paymentgateway.application.exception.LimitExceededException;
import com.adila.paymentgateway.infrastructure.config.PaymentLimitProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * Service for validating payment amounts against configured limits.
 * <p>
 * Validates:
 * - Minimum transaction amount
 * - Maximum transaction amount
 * - Daily transaction limits (future enhancement)
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class LimitCheckService {

    private final PaymentLimitProperties limitProperties;

    /**
     * Validate that the payment amount is within configured limits.
     *
     * @param amount   The payment amount
     * @param currency The currency code
     * @throws LimitExceededException if the amount exceeds any limit
     */
    public void validateAmount(BigDecimal amount, String currency) {
        if (amount == null) {
            throw new IllegalArgumentException("Amount cannot be null");
        }

        log.debug("Validating amount {} {} against limits", amount, currency);

        // Check minimum amount
        BigDecimal minimum = limitProperties.getMinAmount();
        if (amount.compareTo(minimum) < 0) {
            log.warn("Amount {} {} is below minimum limit {}", amount, currency, minimum);
            throw LimitExceededException.belowMinimum(amount, minimum, currency);
        }

        // Check maximum amount
        BigDecimal maximum = limitProperties.getMaxAmount();
        if (amount.compareTo(maximum) > 0) {
            log.warn("Amount {} {} exceeds maximum limit {}", amount, currency, maximum);
            throw LimitExceededException.aboveMaximum(amount, maximum, currency);
        }

        log.debug("Amount {} {} is within limits [{}, {}]", amount, currency, minimum, maximum);
    }

    /**
     * Validate amount with currency-specific limits.
     *
     * @param amount   The payment amount
     * @param currency The currency code
     * @throws LimitExceededException if the amount exceeds any limit
     */
    public void validateAmountForCurrency(BigDecimal amount, String currency) {
        if (amount == null) {
            throw new IllegalArgumentException("Amount cannot be null");
        }

        // Get currency-specific limits or fall back to defaults
        BigDecimal minimum = limitProperties.getMinAmountForCurrency(currency);
        BigDecimal maximum = limitProperties.getMaxAmountForCurrency(currency);

        log.debug("Validating amount {} {} against currency-specific limits [{}, {}]",
                amount, currency, minimum, maximum);

        if (amount.compareTo(minimum) < 0) {
            log.warn("Amount {} {} is below minimum limit {} for currency",
                    amount, currency, minimum);
            throw LimitExceededException.belowMinimum(amount, minimum, currency);
        }

        if (amount.compareTo(maximum) > 0) {
            log.warn("Amount {} {} exceeds maximum limit {} for currency",
                    amount, currency, maximum);
            throw LimitExceededException.aboveMaximum(amount, maximum, currency);
        }

        log.debug("Amount {} {} validated successfully", amount, currency);
    }

    /**
     * Check if an amount is within limits without throwing an exception.
     *
     * @param amount   The payment amount
     * @param currency The currency code
     * @return true if within limits, false otherwise
     */
    public boolean isWithinLimits(BigDecimal amount, String currency) {
        if (amount == null) {
            return false;
        }

        BigDecimal minimum = limitProperties.getMinAmountForCurrency(currency);
        BigDecimal maximum = limitProperties.getMaxAmountForCurrency(currency);

        return amount.compareTo(minimum) >= 0 && amount.compareTo(maximum) <= 0;
    }
}
