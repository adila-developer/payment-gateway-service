package com.adila.paymentgateway.domain.valueobjects;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Value object representing monetary amount with currency.
 * Immutable and supports basic arithmetic operations.
 */
public record Money(BigDecimal amount, String currency) {

    public static final String DEFAULT_CURRENCY = "USD";
    public static final String FC_CURRENCY = "FC"; // Farha Coin

    public Money {
        Objects.requireNonNull(amount, "Amount cannot be null");
        Objects.requireNonNull(currency, "Currency cannot be null");
        if (currency.length() != 3) {
            throw new IllegalArgumentException("Currency must be 3-character ISO code");
        }
        // Ensure 2 decimal places
        amount = amount.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Create Money from amount in minor units (cents).
     */
    public static Money fromMinorUnits(long minorUnits, String currency) {
        BigDecimal amount = BigDecimal.valueOf(minorUnits)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        return new Money(amount, currency);
    }

    /**
     * Create Money with default USD currency.
     */
    public static Money usd(BigDecimal amount) {
        return new Money(amount, DEFAULT_CURRENCY);
    }

    /**
     * Create Money with default USD currency from string.
     */
    public static Money usd(String amount) {
        return new Money(new BigDecimal(amount), DEFAULT_CURRENCY);
    }

    /**
     * Create Money in Farha Coin currency.
     */
    public static Money fc(BigDecimal amount) {
        return new Money(amount, FC_CURRENCY);
    }

    /**
     * Create Money with specified amount and currency.
     */
    public static Money of(BigDecimal amount, String currency) {
        if (amount == null) {
            throw new IllegalArgumentException("Amount cannot be null");
        }
        if (amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Amount must be non-negative");
        }
        if (currency == null || currency.isBlank()) {
            throw new IllegalArgumentException("Currency cannot be blank");
        }
        return new Money(amount, currency);
    }

    /**
     * Convert to minor units (cents).
     */
    public long toMinorUnits() {
        return amount.multiply(BigDecimal.valueOf(100)).longValue();
    }

    /**
     * Check if amount is positive.
     */
    public boolean isPositive() {
        return amount.compareTo(BigDecimal.ZERO) > 0;
    }

    /**
     * Check if amount is zero.
     */
    public boolean isZero() {
        return amount.compareTo(BigDecimal.ZERO) == 0;
    }

    /**
     * Add two money values (must be same currency).
     */
    public Money add(Money other) {
        validateSameCurrency(other);
        return new Money(amount.add(other.amount), currency);
    }

    /**
     * Subtract money value (must be same currency).
     */
    public Money subtract(Money other) {
        validateSameCurrency(other);
        return new Money(amount.subtract(other.amount), currency);
    }

    private void validateSameCurrency(Money other) {
        if (!currency.equals(other.currency)) {
            throw new IllegalArgumentException(
                    "Cannot operate on different currencies: " + currency + " vs " + other.currency);
        }
    }

    @Override
    public String toString() {
        return currency + " " + amount.toPlainString();
    }
}
