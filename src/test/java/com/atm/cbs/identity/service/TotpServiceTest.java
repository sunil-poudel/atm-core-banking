package com.atm.cbs.identity.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TotpServiceTest {

    private TotpService totpService;

    @BeforeEach
    void setUp() {
        totpService = new TotpService();
    }

    @Test
    @DisplayName("Should generate valid Base32 secret")
    void testSecretGeneration() {
        String secret = totpService.generateSecret();
        assertThat(secret).isNotNull().hasSize(32);
    }

    @Test
    @DisplayName("Should verify valid TOTP code for active time window")
    void testVerifyValidCode() {
        String secret = "JBSWY3DPEHPK3PXP"; // Standard test secret
        Instant now = Instant.ofEpochSecond(1729766400L); // Fixed timestamp

        String code = totpService.generateCode(secret, now);
        assertThat(code).hasSize(6).matches("^[0-9]{6}$");

        boolean isValid = totpService.verifyCode(secret, code, now);
        assertThat(isValid).isTrue();
    }

    @Test
    @DisplayName("Should reject incorrect TOTP code")
    void testRejectInvalidCode() {
        String secret = "JBSWY3DPEHPK3PXP";
        Instant now = Instant.ofEpochSecond(1729766400L);

        boolean isValid = totpService.verifyCode(secret, "999999", now);
        assertThat(isValid).isFalse();
    }
}
