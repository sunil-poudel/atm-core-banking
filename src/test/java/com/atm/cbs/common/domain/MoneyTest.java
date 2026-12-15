package com.atm.cbs.common.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MoneyTest {

    @Test
    @DisplayName("Should create Money instance with minor units and currency")
    void testMoneyCreation() {
        Money money = Money.of(1050, "USD");
        assertThat(money.amountMinorUnits()).isEqualTo(1050L);
        assertThat(money.currency()).isEqualTo("USD");
        assertThat(money.toFormattedString()).isEqualTo("USD 10.50");
    }

    @Test
    @DisplayName("Should add money of same currency safely")
    void testMoneyAddition() {
        Money a = Money.of(500, "USD");
        Money b = Money.of(350, "USD");
        Money sum = a.plus(b);
        assertThat(sum.amountMinorUnits()).isEqualTo(850L);
    }

    @Test
    @DisplayName("Should reject addition of different currencies")
    void testDifferentCurrenciesAddition() {
        Money a = Money.of(500, "USD");
        Money b = Money.of(350, "EUR");
        assertThatThrownBy(() -> a.plus(b))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Currency mismatch");
    }

    @Test
    @DisplayName("Should subtract money safely")
    void testMoneySubtraction() {
        Money a = Money.of(1000, "USD");
        Money b = Money.of(350, "USD");
        Money diff = a.minus(b);
        assertThat(diff.amountMinorUnits()).isEqualTo(650L);
    }

    @Test
    @DisplayName("Should detect arithmetic overflow")
    void testArithmeticOverflow() {
        Money max = Money.of(Long.MAX_VALUE, "USD");
        Money extra = Money.of(1, "USD");
        assertThatThrownBy(() -> max.plus(extra)).isInstanceOf(ArithmeticException.class);
    }

    @Test
    @DisplayName("Should multiply by factor with HALF_UP rounding")
    void testMultiplication() {
        Money principal = Money.of(10000, "USD"); // $100.00
        BigDecimal factor = new BigDecimal("0.0525");
        Money result = principal.multipliedBy(factor, RoundingMode.HALF_UP);
        assertThat(result.amountMinorUnits()).isEqualTo(525L); // $5.25
    }

    @Test
    @DisplayName("Comparison and zero checks")
    void testComparisons() {
        Money zero = Money.zero("USD");
        Money positive = Money.of(100, "USD");
        Money negative = Money.of(-50, "USD");

        assertThat(zero.isZero()).isTrue();
        assertThat(positive.isPositive()).isTrue();
        assertThat(negative.isNegative()).isTrue();
        assertThat(positive.isGreaterThan(zero)).isTrue();
        assertThat(negative.isLessThan(zero)).isTrue();
    }
}
