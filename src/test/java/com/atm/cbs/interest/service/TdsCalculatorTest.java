package com.atm.cbs.interest.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.atm.cbs.interest.domain.TdsBreakdown;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TdsCalculatorTest {

    private TdsCalculatorService tdsCalculator;

    @BeforeEach
    void setUp() {
        tdsCalculator = new TdsCalculatorService();
    }

    @Test
    @DisplayName("Example 16 vector: $120.00 gross with 10% TDS yields $12.00 TDS and $108.00 net")
    void testExample16FixedVector() {
        long grossInterest = 12_000L; // $120.00
        BigDecimal tdsRate = new BigDecimal("10.00");

        TdsBreakdown breakdown = tdsCalculator.calculateNetInterest(grossInterest, tdsRate);

        assertThat(breakdown.grossInterest()).isEqualTo(12_000L);
        assertThat(breakdown.tdsAmount()).isEqualTo(1_200L); // $12.00
        assertThat(breakdown.netInterest()).isEqualTo(10_800L); // $108.00
    }

    @Test
    @DisplayName("Rounding HALF_UP on odd fractional TDS amounts")
    void testTdsRoundingHalfUp() {
        // 1235 minor units at 10% = 123.5 -> rounds to 124
        long grossInterest = 1_235L;
        BigDecimal tdsRate = new BigDecimal("10.00");

        TdsBreakdown breakdown = tdsCalculator.calculateNetInterest(grossInterest, tdsRate);

        assertThat(breakdown.tdsAmount()).isEqualTo(124L);
        assertThat(breakdown.netInterest()).isEqualTo(1_111L);
        assertThat(breakdown.tdsAmount() + breakdown.netInterest()).isEqualTo(grossInterest);
    }

    @Test
    @DisplayName("Zero or negative gross interest results in zero TDS")
    void testZeroOrNegativeGrossInterest() {
        TdsBreakdown zero = tdsCalculator.calculateNetInterest(0L, new BigDecimal("10.00"));
        assertThat(zero.grossInterest()).isEqualTo(0L);
        assertThat(zero.tdsAmount()).isEqualTo(0L);
        assertThat(zero.netInterest()).isEqualTo(0L);

        TdsBreakdown negative = tdsCalculator.calculateNetInterest(-500L, new BigDecimal("10.00"));
        assertThat(negative.grossInterest()).isEqualTo(0L);
        assertThat(negative.tdsAmount()).isEqualTo(0L);
        assertThat(negative.netInterest()).isEqualTo(0L);
    }

    @Test
    @DisplayName("Zero or null TDS rate results in zero withholding")
    void testZeroOrNullTdsRate() {
        TdsBreakdown noRate = tdsCalculator.calculateNetInterest(5_000L, null);
        assertThat(noRate.tdsAmount()).isEqualTo(0L);
        assertThat(noRate.netInterest()).isEqualTo(5_000L);

        TdsBreakdown zeroRate = tdsCalculator.calculateNetInterest(5_000L, BigDecimal.ZERO);
        assertThat(zeroRate.tdsAmount()).isEqualTo(0L);
        assertThat(zeroRate.netInterest()).isEqualTo(5_000L);
    }
}
