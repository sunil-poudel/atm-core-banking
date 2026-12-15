package com.atm.cbs.transfer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.transfer.domain.AmountHold;
import com.atm.cbs.transfer.domain.HoldStatus;
import com.atm.cbs.transfer.domain.Lien;
import com.atm.cbs.transfer.domain.LienStatus;
import com.atm.cbs.transfer.repository.AmountHoldRepository;
import com.atm.cbs.transfer.repository.LienRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class HoldManagementTest {

    @Mock
    private AmountHoldRepository holdRepository;

    @Mock
    private LienRepository lienRepository;

    @Mock
    private AccountRepository accountRepository;

    private HoldManagementService holdManagementService;

    @BeforeEach
    void setUp() {
        holdManagementService = new HoldManagementService(holdRepository, lienRepository, accountRepository);
    }

    @Test
    @DisplayName("Should successfully place and release an amount hold")
    void testPlaceAndReleaseHold() {
        Account account = new Account();
        account.setId(10L);

        when(accountRepository.findById(10L)).thenReturn(Optional.of(account));
        when(holdRepository.save(any(AmountHold.class))).thenAnswer(i -> {
            AmountHold h = i.getArgument(0);
            h.setId(101L);
            return h;
        });

        AmountHold hold = holdManagementService.placeHold(
                10L, 50000L, "Pre-authorization hold", Instant.now().plusSeconds(3600), "system");

        assertThat(hold).isNotNull();
        assertThat(hold.getHoldAmount()).isEqualTo(50000L);
        assertThat(hold.getStatus()).isEqualTo(HoldStatus.ACTIVE);

        when(holdRepository.findById(101L)).thenReturn(Optional.of(hold));

        AmountHold released = holdManagementService.releaseHold(101L, "system");
        assertThat(released.getStatus()).isEqualTo(HoldStatus.RELEASED);
        assertThat(released.getReleasedAt()).isNotNull();
    }

    @Test
    @DisplayName("Should place legal lien and calculate active liens total")
    void testPlaceLienAndCalculateTotal() {
        Account account = new Account();
        account.setId(10L);

        when(accountRepository.findById(10L)).thenReturn(Optional.of(account));
        when(lienRepository.save(any(Lien.class))).thenAnswer(i -> {
            Lien l = i.getArgument(0);
            l.setId(201L);
            return l;
        });

        Lien lien = holdManagementService.placeLien(
                10L, 100000L, "Tax Authority", "TAX-2026-99", "Court attachment", "compliance1");

        assertThat(lien).isNotNull();
        assertThat(lien.getLienAmount()).isEqualTo(100000L);
        assertThat(lien.getStatus()).isEqualTo(LienStatus.ACTIVE);

        when(lienRepository.findActiveLiensByAccountId(10L)).thenReturn(List.of(lien));

        long totalLiens = holdManagementService.getActiveLiensTotal(10L);
        assertThat(totalLiens).isEqualTo(100000L);
    }
}
