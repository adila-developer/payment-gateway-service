package com.adila.paymentgateway.domain.valueobjects;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.*;

@DisplayName("Money Value Object")
class MoneyTest {

    @Nested
    @DisplayName("of")
    class Of {

        @Test
        @DisplayName("should create Money with amount and currency")
        void shouldCreateMoneyWithAmountAndCurrency() {
            Money money = Money.of(BigDecimal.valueOf(100.50), "USD");

            assertThat(money.amount()).isEqualByComparingTo(BigDecimal.valueOf(100.50));
            assertThat(money.currency()).isEqualTo("USD");
        }

        @Test
        @DisplayName("should throw if amount is null")
        void shouldThrowIfAmountIsNull() {
            assertThatThrownBy(() -> Money.of(null, "USD"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Amount cannot be null");
        }

        @Test
        @DisplayName("should throw if amount is negative")
        void shouldThrowIfAmountIsNegative() {
            assertThatThrownBy(() -> Money.of(BigDecimal.valueOf(-10), "USD"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("non-negative");
        }

        @Test
        @DisplayName("should throw if currency is blank")
        void shouldThrowIfCurrencyIsBlank() {
            assertThatThrownBy(() -> Money.of(BigDecimal.valueOf(100), ""))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Currency cannot be blank");
        }
    }

    @Nested
    @DisplayName("toMinorUnits")
    class ToMinorUnits {

        @Test
        @DisplayName("should convert to minor units (cents)")
        void shouldConvertToMinorUnits() {
            Money money = Money.of(BigDecimal.valueOf(100.50), "USD");

            assertThat(money.toMinorUnits()).isEqualTo(10050L);
        }

        @Test
        @DisplayName("should handle whole numbers")
        void shouldHandleWholeNumbers() {
            Money money = Money.of(BigDecimal.valueOf(50), "USD");

            assertThat(money.toMinorUnits()).isEqualTo(5000L);
        }
    }

    @Nested
    @DisplayName("equality")
    class Equality {

        @Test
        @DisplayName("should be equal with same amount and currency")
        void shouldBeEqualWithSameAmountAndCurrency() {
            Money money1 = Money.of(BigDecimal.valueOf(100), "USD");
            Money money2 = Money.of(BigDecimal.valueOf(100), "USD");

            assertThat(money1).isEqualTo(money2);
        }

        @Test
        @DisplayName("should not be equal with different amounts")
        void shouldNotBeEqualWithDifferentAmounts() {
            Money money1 = Money.of(BigDecimal.valueOf(100), "USD");
            Money money2 = Money.of(BigDecimal.valueOf(200), "USD");

            assertThat(money1).isNotEqualTo(money2);
        }

        @Test
        @DisplayName("should not be equal with different currencies")
        void shouldNotBeEqualWithDifferentCurrencies() {
            Money money1 = Money.of(BigDecimal.valueOf(100), "USD");
            Money money2 = Money.of(BigDecimal.valueOf(100), "EUR");

            assertThat(money1).isNotEqualTo(money2);
        }
    }
}
