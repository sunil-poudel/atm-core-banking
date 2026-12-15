package com.atm.cbs.common.domain;

import java.util.Set;

public enum CurrencyCode {
    USD(2),
    EUR(2),
    GBP(2),
    JPY(0),
    INR(2),
    NPR(2),
    CAD(2),
    AUD(2);

    private final int defaultFractionDigits;

    CurrencyCode(int defaultFractionDigits) {
        this.defaultFractionDigits = defaultFractionDigits;
    }

    public int getDefaultFractionDigits() {
        return defaultFractionDigits;
    }

    private static final Set<String> VALID_CODES = Set.of("USD", "EUR", "GBP", "JPY", "INR", "NPR", "CAD", "AUD");

    public static boolean isValid(String code) {
        return code != null && VALID_CODES.contains(code.toUpperCase());
    }

    public static void validate(String code) {
        if (!isValid(code)) {
            throw new IllegalArgumentException("Unsupported or invalid currency code: " + code);
        }
    }
}
