package com.atm.cbs.common.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public record Money(long amountMinorUnits, String currency) implements Comparable<Money> {

    public Money {
        Objects.requireNonNull(currency, "Currency cannot be null");
        CurrencyCode.validate(currency);
    }

    public static Money of(long amountMinorUnits, String currency) {
        return new Money(amountMinorUnits, currency.toUpperCase());
    }

    public static Money zero(String currency) {
        return new Money(0L, currency.toUpperCase());
    }

    public Money plus(Money other) {
        ensureSameCurrency(other);
        return new Money(Math.addExact(this.amountMinorUnits, other.amountMinorUnits), this.currency);
    }

    public Money minus(Money other) {
        ensureSameCurrency(other);
        return new Money(Math.subtractExact(this.amountMinorUnits, other.amountMinorUnits), this.currency);
    }

    public Money multipliedBy(BigDecimal factor, RoundingMode roundingMode) {
        Objects.requireNonNull(factor, "Multiplication factor cannot be null");
        Objects.requireNonNull(roundingMode, "Rounding mode cannot be null");
        BigDecimal current = BigDecimal.valueOf(this.amountMinorUnits);
        long newAmount = current.multiply(factor).setScale(0, roundingMode).longValueExact();
        return new Money(newAmount, this.currency);
    }

    public boolean isPositive() {
        return this.amountMinorUnits > 0;
    }

    public boolean isZero() {
        return this.amountMinorUnits == 0;
    }

    public boolean isNegative() {
        return this.amountMinorUnits < 0;
    }

    public boolean isGreaterThan(Money other) {
        return compareTo(other) > 0;
    }

    public boolean isLessThan(Money other) {
        return compareTo(other) < 0;
    }

    public boolean isGreaterThanOrEqualTo(Money other) {
        return compareTo(other) >= 0;
    }

    public String toFormattedString() {
        CurrencyCode code = CurrencyCode.valueOf(this.currency);
        int scale = code.getDefaultFractionDigits();
        if (scale == 0) {
            return String.format("%s %d", this.currency, this.amountMinorUnits);
        }
        BigDecimal majorUnits = BigDecimal.valueOf(this.amountMinorUnits).scaleByPowerOfTen(-scale);
        return String.format("%s %." + scale + "f", this.currency, majorUnits);
    }

    @Override
    public int compareTo(Money other) {
        ensureSameCurrency(other);
        return Long.compare(this.amountMinorUnits, other.amountMinorUnits);
    }

    private void ensureSameCurrency(Money other) {
        Objects.requireNonNull(other, "Money operand cannot be null");
        if (!this.currency.equalsIgnoreCase(other.currency)) {
            throw new IllegalArgumentException(String.format(
                    "Currency mismatch: cannot perform operation between %s and %s", this.currency, other.currency));
        }
    }
}
