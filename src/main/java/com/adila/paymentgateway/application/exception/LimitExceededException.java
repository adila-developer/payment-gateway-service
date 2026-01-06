package com.adila.paymentgateway.application.exception;

import java.math.BigDecimal;

/**
 * Exception thrown when a payment amount exceeds configured limits.
 */
public class LimitExceededException extends PaymentGatewayException {

    private final BigDecimal amount;
    private final BigDecimal limit;
    private final String currency;

    private LimitExceededException(ErrorCode errorCode, String message,
                                   BigDecimal amount, BigDecimal limit, String currency) {
        super(errorCode, message);
        this.amount = amount;
        this.limit = limit;
        this.currency = currency;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public BigDecimal getLimit() {
        return limit;
    }

    public String getCurrency() {
        return currency;
    }

    /**
     * Create exception for amount below minimum.
     */
    public static LimitExceededException belowMinimum(BigDecimal amount, BigDecimal minimum, String currency) {
        String message = String.format("Amount %s %s is below minimum limit of %s %s",
                amount, currency, minimum, currency);
        return new LimitExceededException(ErrorCode.AMOUNT_BELOW_MINIMUM, message, amount, minimum, currency);
    }

    /**
     * Create exception for amount above maximum.
     */
    public static LimitExceededException aboveMaximum(BigDecimal amount, BigDecimal maximum, String currency) {
        String message = String.format("Amount %s %s exceeds maximum limit of %s %s",
                amount, currency, maximum, currency);
        return new LimitExceededException(ErrorCode.AMOUNT_ABOVE_MAXIMUM, message, amount, maximum, currency);
    }

    /**
     * Create exception for daily limit exceeded.
     */
    public static LimitExceededException dailyLimitExceeded(BigDecimal requestedAmount,
                                                            BigDecimal dailyLimit,
                                                            BigDecimal usedToday,
                                                            String currency) {
        String message = String.format(
                "Daily limit exceeded. Requested: %s %s, Daily limit: %s %s, Already used today: %s %s",
                requestedAmount, currency, dailyLimit, currency, usedToday, currency);
        return new LimitExceededException(ErrorCode.DAILY_LIMIT_EXCEEDED, message, requestedAmount, dailyLimit, currency);
    }
}
