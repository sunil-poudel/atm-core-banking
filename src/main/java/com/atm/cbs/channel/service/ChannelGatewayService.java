package com.atm.cbs.channel.service;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.domain.AccountStatus;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.common.exception.AccountNotActiveException;
import com.atm.cbs.common.exception.InsufficientFundsException;
import com.atm.cbs.common.exception.ResourceNotFoundException;
import com.atm.cbs.posting.domain.DebitCredit;
import com.atm.cbs.posting.domain.IdempotencyRecord;
import com.atm.cbs.posting.domain.TransactionCode;
import com.atm.cbs.posting.repository.IdempotencyRecordRepository;
import com.atm.cbs.posting.service.PostingEngineService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChannelGatewayService {

    public static final String ATM_SETTLEMENT_GL = "101003";

    public record BalanceInquiryResponse(
            String accountNumber, long ledgerBalance, long availableBalance, String currency) {}

    public record ChannelDebitResponse(
            String channelAuthorizationCode,
            String accountNumber,
            long debitedAmount,
            long remainingAvailableBalance,
            Instant clearedAt) {}

    public record ChannelReversalResponse(
            String reversalReference, String accountNumber, long refundedAmount, long newAvailableBalance) {}

    private final AccountRepository accountRepository;
    private final IdempotencyRecordRepository idempotencyRepository;
    private final PostingEngineService postingEngineService;
    private final ObjectMapper objectMapper;

    public ChannelGatewayService(
            AccountRepository accountRepository,
            IdempotencyRecordRepository idempotencyRepository,
            PostingEngineService postingEngineService,
            ObjectMapper objectMapper) {
        this.accountRepository = accountRepository;
        this.idempotencyRepository = idempotencyRepository;
        this.postingEngineService = postingEngineService;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public BalanceInquiryResponse inquireBalance(String terminalId, String accountNumber) {
        Account account = accountRepository
                .findByAccountNumber(accountNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Account", accountNumber));

        long ledger = account.getLedgerBalance() != null ? account.getLedgerBalance() : 0L;
        long overdraft = account.getOverdraftLimit() != null ? account.getOverdraftLimit() : 0L;
        long available = ledger + overdraft;

        return new BalanceInquiryResponse(account.getAccountNumber(), ledger, available, account.getCurrency());
    }

    @Transactional
    public ChannelDebitResponse debit(
            String idempotencyKey,
            String terminalId,
            String accountNumber,
            Long amount,
            String currency,
            LocalDate businessDate) {

        // 1. Idempotency Check
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            Optional<IdempotencyRecord> existingRecord = idempotencyRepository.findByIdempotencyKey(idempotencyKey);
            if (existingRecord.isPresent()) {
                try {
                    return objectMapper.readValue(existingRecord.get().getResponseBody(), ChannelDebitResponse.class);
                } catch (JsonProcessingException e) {
                    throw new IllegalStateException("Failed to deserialize cached idempotency response", e);
                }
            }
        }

        // 2. Account locking and validation
        Account account = accountRepository
                .findByAccountNumber(accountNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Account", accountNumber));

        account = accountRepository.findWithLockById(account.getId()).orElse(account);

        if (account.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new AccountNotActiveException(
                    account.getAccountNumber(), account.getAccountStatus().name());
        }

        long ledger = account.getLedgerBalance() != null ? account.getLedgerBalance() : 0L;
        long overdraft = account.getOverdraftLimit() != null ? account.getOverdraftLimit() : 0L;
        long available = ledger + overdraft;

        if (available < amount) {
            throw new InsufficientFundsException(account.getAccountNumber(), available, amount);
        }

        // 3. Balance deduction
        long newLedger = ledger - amount;
        long newAvailable = available - amount;
        account.setLedgerBalance(newLedger);
        account.setLastTransactionDate(businessDate);
        accountRepository.save(account);

        // 4. Balanced journal entry
        String authCode =
                "AUTH-ATM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String customerGl = account.getProduct() != null ? account.getProduct().getGlControlAccountNumber() : "201001";

        List<PostingEngineService.LegInstruction> legs = List.of(
                new PostingEngineService.LegInstruction(
                        account.getId(), customerGl, DebitCredit.DEBIT, amount, "ATM Cash Withdrawal Debit"),
                new PostingEngineService.LegInstruction(
                        null, ATM_SETTLEMENT_GL, DebitCredit.CREDIT, amount, "ATM Cash Dispense Settlement"));

        postingEngineService.postJournal(new PostingEngineService.PostJournalCommand(
                "BATCH-" + authCode,
                "ATM_SWITCH",
                businessDate,
                businessDate,
                TransactionCode.CASH_WDL,
                "ATM cash withdrawal at " + terminalId,
                "TERMINAL-" + terminalId,
                legs));

        ChannelDebitResponse response =
                new ChannelDebitResponse(authCode, account.getAccountNumber(), amount, newAvailable, Instant.now());

        // 5. Save Idempotency Record
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            try {
                String responseBody = objectMapper.writeValueAsString(response);
                IdempotencyRecord record = new IdempotencyRecord(
                        idempotencyKey, "HASH-" + idempotencyKey, "/api/v1/channel/debit", 200, responseBody);
                idempotencyRepository.save(record);
            } catch (JsonProcessingException e) {
                throw new IllegalStateException("Failed to serialize idempotency response", e);
            }
        }

        return response;
    }

    @Transactional
    public ChannelReversalResponse reverse(
            String terminalId,
            String originalAuthCode,
            String accountNumber,
            Long amount,
            String reason,
            LocalDate businessDate) {
        Account account = accountRepository
                .findByAccountNumber(accountNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Account", accountNumber));

        account = accountRepository.findWithLockById(account.getId()).orElse(account);

        long newLedger = account.getLedgerBalance() + amount;
        long overdraft = account.getOverdraftLimit() != null ? account.getOverdraftLimit() : 0L;
        long newAvailable = newLedger + overdraft;

        account.setLedgerBalance(newLedger);
        accountRepository.save(account);

        String revRef =
                "REV-ATM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String customerGl = account.getProduct() != null ? account.getProduct().getGlControlAccountNumber() : "201001";

        List<PostingEngineService.LegInstruction> legs = List.of(
                new PostingEngineService.LegInstruction(
                        null, ATM_SETTLEMENT_GL, DebitCredit.DEBIT, amount, "ATM Reversal Settlement Debit"),
                new PostingEngineService.LegInstruction(
                        account.getId(),
                        customerGl,
                        DebitCredit.CREDIT,
                        amount,
                        "ATM Cash Withdrawal Reversal Refund"));

        postingEngineService.postJournal(new PostingEngineService.PostJournalCommand(
                "BATCH-" + revRef,
                "ATM_SWITCH",
                businessDate,
                businessDate,
                TransactionCode.REVERSAL,
                "ATM reversal: " + reason,
                "TERMINAL-" + terminalId,
                legs));

        return new ChannelReversalResponse(revRef, account.getAccountNumber(), amount, newAvailable);
    }
}
