package com.atm.cbs.deposit.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.domain.AccountStatus;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.deposit.domain.DepositStatus;
import com.atm.cbs.deposit.domain.InstalmentStatus;
import com.atm.cbs.deposit.domain.RdInstalmentSchedule;
import com.atm.cbs.deposit.domain.RecurringDeposit;
import com.atm.cbs.deposit.repository.RdInstalmentScheduleRepository;
import com.atm.cbs.deposit.repository.RecurringDepositRepository;
import com.atm.cbs.posting.domain.JournalEntry;
import com.atm.cbs.posting.service.PostingEngineService;
import com.atm.cbs.product.domain.Product;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RecurringDepositServiceTest {

    @Mock
    private RecurringDepositRepository rdRepository;

    @Mock
    private RdInstalmentScheduleRepository scheduleRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private PostingEngineService postingEngineService;

    private RecurringDepositService rdService;

    @BeforeEach
    void setUp() {
        rdService =
                new RecurringDepositService(rdRepository, scheduleRepository, accountRepository, postingEngineService);
    }

    @Test
    @DisplayName("Should successfully book recurring deposit and create monthly instalment schedule")
    void testBookRecurringDeposit() {
        Product rdProduct = new Product();
        rdProduct.setGlControlAccountNumber("201003");

        Account rdAccount = new Account();
        rdAccount.setId(30L);
        rdAccount.setAccountNumber("RD-10101");
        rdAccount.setAccountStatus(AccountStatus.ACTIVE);
        rdAccount.setProduct(rdProduct);

        Account fundingAccount = new Account();
        fundingAccount.setId(10L);
        fundingAccount.setAccountNumber("SA-10101");
        fundingAccount.setAccountStatus(AccountStatus.ACTIVE);
        fundingAccount.setProduct(rdProduct);
        fundingAccount.setLedgerBalance(500000L); // $5,000

        when(accountRepository.findById(30L)).thenReturn(Optional.of(rdAccount));
        when(accountRepository.findById(10L)).thenReturn(Optional.of(fundingAccount));
        when(accountRepository.findWithLockById(10L)).thenReturn(Optional.of(fundingAccount));
        when(accountRepository.findWithLockById(30L)).thenReturn(Optional.of(rdAccount));
        when(postingEngineService.postJournal(any())).thenReturn(mock(JournalEntry.class));

        when(rdRepository.save(any(RecurringDeposit.class))).thenAnswer(i -> {
            RecurringDeposit rd = i.getArgument(0);
            rd.setId(1L);
            return rd;
        });

        RecurringDeposit rd = rdService.bookRecurringDeposit(
                30L,
                10L,
                50000L, // $500 monthly
                12, // 12 months
                new BigDecimal("6.0000"), // 6.00%
                5, // 5th of each month
                LocalDate.of(2026, 10, 24));

        assertThat(rd).isNotNull();
        assertThat(rd.getMonthlyInstalmentAmount()).isEqualTo(50000L);
        assertThat(rd.getTenureMonths()).isEqualTo(12);
        assertThat(rd.getDepositStatus()).isEqualTo(DepositStatus.ACTIVE);
        assertThat(rd.getTotalInstalmentsPaid()).isEqualTo(1); // 1st instalment paid upfront

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<RdInstalmentSchedule>> captor = ArgumentCaptor.forClass(List.class);
        verify(scheduleRepository).saveAll(captor.capture());
        List<RdInstalmentSchedule> schedules = captor.getValue();

        assertThat(schedules).hasSize(12);
        assertThat(schedules.getFirst().getStatus()).isEqualTo(InstalmentStatus.PAID);
        assertThat(schedules.get(1).getStatus()).isEqualTo(InstalmentStatus.PENDING);
    }

    @Test
    @DisplayName("Should successfully pay due instalment")
    void testPayDueInstalment() {
        Product prod = new Product();
        prod.setGlControlAccountNumber("201003");

        Account rdAccount = new Account();
        rdAccount.setId(30L);
        rdAccount.setProduct(prod);
        rdAccount.setLedgerBalance(50000L);

        Account fundingAccount = new Account();
        fundingAccount.setId(10L);
        fundingAccount.setProduct(prod);
        fundingAccount.setLedgerBalance(450000L);

        RecurringDeposit rd = new RecurringDeposit();
        rd.setId(1L);
        rd.setAccount(rdAccount);
        rd.setFundingAccount(fundingAccount);
        rd.setMonthlyInstalmentAmount(50000L);
        rd.setTotalInstalmentsPaid(1);

        RdInstalmentSchedule instalment2 = new RdInstalmentSchedule(rd, 2, LocalDate.of(2026, 11, 5), 50000L);
        instalment2.setId(202L);

        when(rdRepository.findById(1L)).thenReturn(Optional.of(rd));
        when(scheduleRepository.findByRecurringDepositIdAndInstalmentNumber(1L, 2))
                .thenReturn(Optional.of(instalment2));
        when(accountRepository.findWithLockById(10L)).thenReturn(Optional.of(fundingAccount));
        when(accountRepository.findWithLockById(30L)).thenReturn(Optional.of(rdAccount));
        when(postingEngineService.postJournal(any())).thenReturn(mock(JournalEntry.class));

        rdService.payInstalment(1L, 2, LocalDate.of(2026, 11, 5));

        assertThat(instalment2.getStatus()).isEqualTo(InstalmentStatus.PAID);
        assertThat(instalment2.getAmountPaid()).isEqualTo(50000L);
        assertThat(rd.getTotalInstalmentsPaid()).isEqualTo(2);
        assertThat(rdAccount.getLedgerBalance()).isEqualTo(100000L);
        assertThat(fundingAccount.getLedgerBalance()).isEqualTo(400000L);

        verify(scheduleRepository).save(instalment2);
        verify(rdRepository).save(rd);
    }
}
