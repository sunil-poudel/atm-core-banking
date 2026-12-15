package com.atm.cbs.teller.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.atm.cbs.organization.domain.Till;
import com.atm.cbs.organization.domain.Vault;
import com.atm.cbs.organization.repository.TillRepository;
import com.atm.cbs.organization.repository.VaultRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TillManagementTest {

    @Mock
    private TillRepository tillRepository;

    @Mock
    private VaultRepository vaultRepository;

    private TillManagementService tillManagementService;

    @BeforeEach
    void setUp() {
        tillManagementService = new TillManagementService(tillRepository, vaultRepository);
    }

    @Test
    @DisplayName("Should successfully open till")
    void testOpenTill() {
        Till till = new Till(101L, "TILL-01", "USD");
        when(tillRepository.findById(1L)).thenReturn(Optional.of(till));
        when(tillRepository.save(any(Till.class))).thenAnswer(i -> i.getArgument(0));

        Till opened = tillManagementService.openTill(1L, 5L, 100000L); // Staff 5 opens with $1,000

        assertThat(opened.isOpen()).isTrue();
        assertThat(opened.getAssignedUserId()).isEqualTo(5L);
        assertThat(opened.getCurrentBalance()).isEqualTo(100000L);
        verify(tillRepository).save(till);
    }

    @Test
    @DisplayName("Should successfully close till")
    void testCloseTill() {
        Till till = new Till(101L, "TILL-01", "USD");
        till.openTill(5L, 100000L);
        when(tillRepository.findById(1L)).thenReturn(Optional.of(till));
        when(tillRepository.save(any(Till.class))).thenAnswer(i -> i.getArgument(0));

        Till closed = tillManagementService.closeTill(1L);

        assertThat(closed.isOpen()).isFalse();
        assertThat(closed.getAssignedUserId()).isNull();
        verify(tillRepository).save(till);
    }

    @Test
    @DisplayName("Should transfer cash from vault to till")
    void testVaultToTillTransfer() {
        Vault vault = new Vault(101L, "Main Vault", "USD");
        vault.setCashBalance(5000000L); // $50,000 in vault

        Till till = new Till(101L, "TILL-01", "USD");
        till.openTill(5L, 100000L); // $1,000 in till

        when(vaultRepository.findById(10L)).thenReturn(Optional.of(vault));
        when(tillRepository.findById(1L)).thenReturn(Optional.of(till));

        tillManagementService.transferVaultToTill(10L, 1L, 200000L); // transfer $2,000

        assertThat(vault.getCashBalance()).isEqualTo(4800000L);
        assertThat(till.getCurrentBalance()).isEqualTo(300000L);

        verify(vaultRepository).save(vault);
        verify(tillRepository).save(till);
    }

    @Test
    @DisplayName("Should reject vault transfer if vault has insufficient cash")
    void testVaultToTillTransferInsufficientCash() {
        Vault vault = new Vault(101L, "Main Vault", "USD");
        vault.setCashBalance(50000L); // only $500 in vault

        Till till = new Till(101L, "TILL-01", "USD");
        till.openTill(5L, 100000L);

        when(vaultRepository.findById(10L)).thenReturn(Optional.of(vault));
        when(tillRepository.findById(1L)).thenReturn(Optional.of(till));

        assertThatThrownBy(() -> tillManagementService.transferVaultToTill(10L, 1L, 200000L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Insufficient cash in vault");

        verify(vaultRepository, never()).save(any());
        verify(tillRepository, never()).save(any());
    }
}
