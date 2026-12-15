package com.atm.cbs.ledger.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.atm.cbs.common.exception.ResourceNotFoundException;
import com.atm.cbs.ledger.domain.GlAccount;
import com.atm.cbs.ledger.domain.GlCategory;
import com.atm.cbs.ledger.domain.NormalBalance;
import com.atm.cbs.ledger.repository.GlAccountRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ChartOfAccountsServiceTest {

    @Mock
    private GlAccountRepository glAccountRepository;

    private ChartOfAccountsService coaService;

    @BeforeEach
    void setUp() {
        coaService = new ChartOfAccountsService(glAccountRepository);
    }

    @Test
    @DisplayName("Should retrieve GL account by code and verify category and normal balance")
    void testGetAccountByGlCode() {
        GlAccount vaultCash =
                new GlAccount("101001", "Central Vault Cash", GlCategory.ASSET, NormalBalance.DEBIT, "101000", true);
        when(glAccountRepository.findByGlCode("101001")).thenReturn(Optional.of(vaultCash));

        GlAccount result = coaService.getAccountByGlCode("101001");

        assertThat(result.getGlCode()).isEqualTo("101001");
        assertThat(result.getCategory()).isEqualTo(GlCategory.ASSET);
        assertThat(result.getNormalBalance()).isEqualTo(NormalBalance.DEBIT);
        assertThat(result.isControlAccount()).isTrue();
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException for unknown GL code")
    void testUnknownGlCode() {
        when(glAccountRepository.findByGlCode("999999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> coaService.getAccountByGlCode("999999"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("999999");
    }

    @Test
    @DisplayName("Should filter control accounts")
    void testFilterControlAccounts() {
        GlAccount vault = new GlAccount("101001", "Vault Cash", GlCategory.ASSET, NormalBalance.DEBIT, "101000", true);
        GlAccount till = new GlAccount("101002", "Till Cash", GlCategory.ASSET, NormalBalance.DEBIT, "101000", true);
        when(glAccountRepository.findByControlAccountTrue()).thenReturn(List.of(vault, till));

        List<GlAccount> controls = coaService.getControlAccounts();
        assertThat(controls).hasSize(2).extracting(GlAccount::getGlCode).containsExactly("101001", "101002");
    }
}
