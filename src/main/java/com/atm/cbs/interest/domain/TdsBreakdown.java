package com.atm.cbs.interest.domain;

public record TdsBreakdown(long grossInterest, long tdsAmount, long netInterest) {
    public TdsBreakdown {
        if (tdsAmount < 0) {
            throw new IllegalArgumentException("TDS amount cannot be negative");
        }
        if (grossInterest - tdsAmount != netInterest) {
            throw new IllegalArgumentException("grossInterest - tdsAmount must equal netInterest");
        }
    }
}
