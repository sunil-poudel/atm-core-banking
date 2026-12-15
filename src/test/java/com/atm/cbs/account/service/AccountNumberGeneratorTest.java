package com.atm.cbs.account.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AccountNumberGeneratorTest {

    private AccountNumberGenerator generator;

    @BeforeEach
    void setUp() {
        generator = new AccountNumberGenerator();
    }

    @Test
    @DisplayName("Should generate valid account number with Luhn Mod 10 check digit")
    void testGenerateValidAccountNumber() {
        // branch 101 (3 digits), product 20 (2 digits), serial 100001 (6 digits) -> total 11 payload + 1 check digit =
        // 12 digits
        String accountNumber = generator.generate("101", "20", 100001L);

        assertThat(accountNumber).isNotNull();
        assertThat(accountNumber).hasSize(12);
        assertThat(accountNumber).startsWith("10120100001");
        assertThat(generator.isValidLuhn(accountNumber)).isTrue();
    }

    @Test
    @DisplayName("Should detect tampered or invalid check digit")
    void testDetectInvalidLuhn() {
        String validAcc = generator.generate("101", "20", 100001L);
        assertThat(generator.isValidLuhn(validAcc)).isTrue();

        // Alter the last digit
        char lastChar = validAcc.charAt(validAcc.length() - 1);
        char alteredLast = (lastChar == '9') ? '0' : (char) (lastChar + 1);
        String invalidAcc = validAcc.substring(0, validAcc.length() - 1) + alteredLast;

        assertThat(generator.isValidLuhn(invalidAcc)).isFalse();
    }

    @Test
    @DisplayName("Should verify known Luhn numbers")
    void testKnownLuhnNumbers() {
        assertThat(generator.isValidLuhn("79927398713")).isTrue();
        assertThat(generator.isValidLuhn("79927398714")).isFalse();
    }
}
