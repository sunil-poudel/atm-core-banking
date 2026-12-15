package com.atm.cbs.deposit.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.domain.AccountStatus;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.deposit.domain.DepositStatus;
import com.atm.cbs.deposit.domain.FixedDeposit;
import com.atm.cbs.deposit.domain.MaturityInstruction;
import com.atm.cbs.deposit.repository.FixedDepositRepository;
import com.atm.cbs.posting.domain.JournalEntry;
import com.atm.cbs.posting.service.PostingEngineService;
import com.atm.cbs.product.domain.Product;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class FixedDepositServiceTest {

    @Mock
    private FixedDepositRepository fdRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private PostingEngineService postingEngineService;

    private FixedDepositService fdService;

    @BeforeEach
    void setUp() {
        fdService = new FixedDepositService(fdRepository, accountRepository, postingEngineService);
    }

    @Test
    @DisplayName("Should successfully book fixed deposit with calculated maturity amount")
    void testBookFixedDeposit() {
        Product fdProduct = new Product();
        fdProduct.setGlControlAccountNumber("201002"); // Term deposit control

        Account fdAccount = new Account();
        fdAccount.setId(20L);
        fdAccount.setAccountNumber("FD-10101");
        fdAccount.setAccountStatus(AccountStatus.ACTIVE);
        fdAccount.setProduct(fdProduct);

        Account fundingAccount = new Account();
        fundingAccount.setId(10L);
        fundingAccount.setAccountNumber("SA-10101");
        fundingAccount.setAccountStatus(AccountStatus.ACTIVE);
        fundingAccount.setProduct(fdProduct);
        fundingAccount.setLedgerBalance(2000000L); // $20,000

        when(accountRepository.findById(20L)).thenReturn(Optional.of(fdAccount));
        when(accountRepository.findWithLockById(10L)).thenReturn(Optional.of(fundingAccount));
        when(accountRepository.findWithLockById(20L)).thenReturn(Optional.of(fdAccount));
        when(postingEngineService.postJournal(any())).thenReturn(mock(JournalEntry.class));

        when(fdRepository.save(any(FixedDeposit.class))).thenAnswer(i -> {
            FixedDeposit fd = i.getArgument(0);
            fd.setId(1L);
            return fd;
        });

        FixedDeposit booked = fdService.bookFixedDeposit(
                20L,
                10L,
                1000000L, // $10,000 principal
                12, // 12 months
                0,
                new BigDecimal("6.5000"), // 6.50% annual
                MaturityInstruction.PAYOUT_ALL,
                10L,
                LocalDate.of(2026, 10, 24));

        assertThat(booked).isNotNull();
        assertThat(booked.getPrincipalAmount()).isEqualTo(1000000L);
        assertThat(booked.getMaturityDate()).isEqualTo(LocalDate.of(2027, 10, 24));
        assertThat(booked.getExpectedMaturityAmount()).isGreaterThan(1000000L);
        assertThat(booked.getDepositStatus()).isEqualTo(DepositStatus.ACTIVE);

        assertThat(fundingAccount.getLedgerBalance()).isEqualTo(1000000L);
        assertThat(fdAccount.getLedgerBalance()).isEqualTo(1000000L);
        verify(postingEngineService).postJournal(any());
        verify(fdRepository).save(any(FixedDeposit.class));
    }

    @Test
    @DisplayName("Should successfully execute premature liquidation with penalty rate applied")
    void testPrematureLiquidation() {
        Product prod = new Product();
        prod.setGlControlAccountNumber("201002");

        Account fdAccount = new Account();
        fdAccount.setId(20L);
        fdAccount.setAccountNumber("FD-10101");
        fdAccount.setAccountStatus(AccountStatus.ACTIVE);
        fdAccount.setProduct(prod);
        fdAccount.setLedgerBalance(1000000L);

        Account payoutAccount = new Account();
        payoutAccount.setId(10L);
        payoutAccount.setAccountNumber("SA-10101");
        payoutAccount.setAccountStatus(AccountStatus.ACTIVE);
        payoutAccount.setProduct(prod);
        payoutAccount.setLedgerBalance(500000L);

        FixedDeposit fd = new FixedDeposit(
                fdAccount,
                1000000L,
                12,
                0,
                new BigDecimal("6.5000"),
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2027, 1, 1),
                MaturityInstruction.PAYOUT_ALL,
                payoutAccount,
                1065000L,
                new BigDecimal("1.00"));
        fd.setId(1L);

        when(fdRepository.findById(1L)).thenReturn(Optional.of(fd));
        when(accountRepository.findWithLockById(10L)).thenReturn(Optional.of(payoutAccount));
        when(accountRepository.findWithLockById(20L)).thenReturn(Optional.of(fdAccount));
        when(postingEngineService.postJournal(any())).thenReturn(mock(JournalEntry.class));
        when(fdRepository.save(any(FixedDeposit.class))).thenAnswer(i -> i.getArgument(0));

        // Liquidate on 2026-07-01 (6 months early)
        FixedDeposit liquidated = fdService.liquidatePremature(1L, LocalDate.of(2026, 7, 1), "emergency medical funds");

        assertThat(liquidated.getDepositStatus()).isEqualTo(DepositStatus.LIQUIDATED_PREMATURE);
        assertThat(liquidated.getClosedDate()).isEqualTo(LocalDate.of(2026, 7, 1));
        assertThat(fdAccount.getLedgerBalance()).isEqualTo(0L);
        assertThat(payoutAccount.getLedgerBalance()).isGreaterThan(1500000L);
        verify(postingEngineService).postJournal(any());
    }
}
