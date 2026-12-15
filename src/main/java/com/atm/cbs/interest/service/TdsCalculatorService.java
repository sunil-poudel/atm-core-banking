package com.atm.cbs.interest.service;

import com.atm.cbs.interest.domain.TdsBreakdown;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Service;

@Service
public class TdsCalculatorService {

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    public long calculateTds(long grossInterest, BigDecimal tdsRatePercentage) {
        if (grossInterest <= 0 || tdsRatePercentage == null || tdsRatePercentage.compareTo(BigDecimal.ZERO) <= 0) {
            return 0L;
        }

        BigDecimal gross = BigDecimal.valueOf(grossInterest);
        BigDecimal tds = gross.multiply(tdsRatePercentage).divide(ONE_HUNDRED, 0, RoundingMode.HALF_UP);
        long tdsAmount = tds.longValueExact();

        return Math.min(tdsAmount, grossInterest);
    }

    public TdsBreakdown calculateNetInterest(long grossInterest, BigDecimal tdsRatePercentage) {
        if (grossInterest <= 0) {
            return new TdsBreakdown(0L, 0L, 0L);
        }

        long tds = calculateTds(grossInterest, tdsRatePercentage);
        long net = grossInterest - tds;
        return new TdsBreakdown(grossInterest, tds, net);
    }
}
