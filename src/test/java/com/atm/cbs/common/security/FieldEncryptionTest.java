package com.atm.cbs.common.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FieldEncryptionTest {

    private FieldEncryptionConverter converter;

    @BeforeEach
    void setUp() {
        // 256-bit hex test key (64 hex characters)
        String masterKeyHex = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
        converter = new FieldEncryptionConverter(masterKeyHex);
    }

    @Test
    @DisplayName("Should encrypt plaintext into Base64 ciphertext different from original")
    void testEncryption() {
        String ssn = "123-45-6789";
        String encrypted = converter.convertToDatabaseColumn(ssn);

        assertThat(encrypted).isNotNull().isNotEqualTo(ssn);
        assertThat(encrypted).isNotEmpty();
    }

    @Test
    @DisplayName("Should decrypt ciphertext back into exact plaintext")
    void testDecryption() {
        String nationalId = "NID-992817264";
        String encrypted = converter.convertToDatabaseColumn(nationalId);
        String decrypted = converter.convertToEntityAttribute(encrypted);

        assertThat(decrypted).isEqualTo(nationalId);
    }

    @Test
    @DisplayName("Should generate different ciphertexts for same plaintext due to random IV")
    void testRandomIvProducesDifferentCiphertext() {
        String secret = "TAX-ID-SECRET";
        String cipher1 = converter.convertToDatabaseColumn(secret);
        String cipher2 = converter.convertToDatabaseColumn(secret);

        assertThat(cipher1).isNotEqualTo(cipher2);
        assertThat(converter.convertToEntityAttribute(cipher1)).isEqualTo(secret);
        assertThat(converter.convertToEntityAttribute(cipher2)).isEqualTo(secret);
    }
}
