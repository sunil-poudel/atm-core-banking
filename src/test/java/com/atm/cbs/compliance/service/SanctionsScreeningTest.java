package com.atm.cbs.compliance.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SanctionsScreeningTest {

    private SanctionsScreeningService sanctionsScreeningService;

    @BeforeEach
    void setUp() {
        sanctionsScreeningService = new SanctionsScreeningService();
    }

    @Test
    @DisplayName("Example 32: 'Viktor Ivanov Bout' matches OFAC blocked entity 'VIKTOR BOUT' with >= 85% similarity")
    void testSanctionsMatchWithMiddleName() {
        SanctionsScreeningService.ScreeningResult result =
                sanctionsScreeningService.screenCustomer("Viktor Ivanov Bout");

        assertThat(result.matched()).isTrue();
        assertThat(result.similarityScore()).isGreaterThanOrEqualTo(0.85);
        assertThat(result.matchedEntity()).isEqualTo("VIKTOR BOUT");
    }

    @Test
    @DisplayName("Exact match yields 1.0 (100%) similarity")
    void testExactMatch() {
        SanctionsScreeningService.ScreeningResult result = sanctionsScreeningService.screenCustomer("OSAMA BIN LADEN");

        assertThat(result.matched()).isTrue();
        assertThat(result.similarityScore()).isEqualTo(1.0);
        assertThat(result.matchedEntity()).isEqualTo("OSAMA BIN LADEN");
    }

    @Test
    @DisplayName("Minor typo / transliteration 'Viktor Boute' scores >= 85% similarity")
    void testFuzzyTypoMatch() {
        SanctionsScreeningService.ScreeningResult result = sanctionsScreeningService.screenCustomer("Viktor Boute");

        assertThat(result.matched()).isTrue();
        assertThat(result.similarityScore()).isGreaterThanOrEqualTo(0.85);
        assertThat(result.matchedEntity()).isEqualTo("VIKTOR BOUT");
    }

    @Test
    @DisplayName("Clean non-sanctioned name produces no match (similarity < 0.85)")
    void testCleanNameNoMatch() {
        SanctionsScreeningService.ScreeningResult result = sanctionsScreeningService.screenCustomer("Johnathan Doe");

        assertThat(result.matched()).isFalse();
        assertThat(result.similarityScore()).isLessThan(0.85);
    }

    @Test
    @DisplayName("Blank or null input returns matched=false")
    void testBlankOrNullInput() {
        assertThat(sanctionsScreeningService.screenCustomer("").matched()).isFalse();
        assertThat(sanctionsScreeningService.screenCustomer("   ").matched()).isFalse();
        assertThat(sanctionsScreeningService.screenCustomer(null).matched()).isFalse();
    }
}
