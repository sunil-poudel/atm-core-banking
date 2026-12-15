package com.atm.cbs.clearing.service;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.domain.AccountStatus;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.clearing.domain.*;
import com.atm.cbs.clearing.repository.ClearingBatchRepository;
import com.atm.cbs.clearing.repository.InterbankTransferRepository;
import com.atm.cbs.common.exception.AccountFrozenException;
import com.atm.cbs.common.exception.AccountNotActiveException;
import com.atm.cbs.common.exception.InsufficientFundsException;
import com.atm.cbs.common.exception.ResourceNotFoundException;
import com.atm.cbs.posting.domain.DebitCredit;
import com.atm.cbs.posting.domain.TransactionCode;
import com.atm.cbs.posting.service.PostingEngineService;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClearingHouseService {

    public static final String CLEARING_SETTLEMENT_GL = "102002";

    private final AccountRepository accountRepository;
    private final ClearingBatchRepository batchRepository;
    private final InterbankTransferRepository transferRepository;
    private final PostingEngineService postingEngineService;

    public ClearingHouseService(
            AccountRepository accountRepository,
            ClearingBatchRepository batchRepository,
            InterbankTransferRepository transferRepository,
            PostingEngineService postingEngineService) {
        this.accountRepository = accountRepository;
        this.batchRepository = batchRepository;
        this.transferRepository = transferRepository;
        this.postingEngineService = postingEngineService;
    }

    @Transactional
    public InterbankTransfer initiateOutwardTransfer(
            Long sourceAccountId,
            String beneficiaryAccountNumber,
            String beneficiaryName,
            String beneficiaryBankRouting,
            Long amount,
            String currency,
            LocalDate businessDate) {
        Account source = accountRepository
                .findById(sourceAccountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account", sourceAccountId));

        if (source.getAccountStatus() == AccountStatus.FROZEN) {
            throw new AccountFrozenException(source.getAccountNumber());
        }
        if (source.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new AccountNotActiveException(
                    source.getAccountNumber(), source.getAccountStatus().name());
        }

        long available =
                source.getLedgerBalance() + (source.getOverdraftLimit() != null ? source.getOverdraftLimit() : 0L);
        if (available < amount) {
            throw new InsufficientFundsException(source.getAccountNumber(), available, amount);
        }

        source.setLedgerBalance(source.getLedgerBalance() - amount);
        source.setLastTransactionDate(businessDate);
        accountRepository.save(source);

        String ref = "EXT-DR-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
        String customerGl = source.getProduct() != null ? source.getProduct().getGlControlAccountNumber() : "201001";

        List<PostingEngineService.LegInstruction> legs = List.of(
                new PostingEngineService.LegInstruction(
                        source.getId(), customerGl, DebitCredit.DEBIT, amount, "Outward transfer debit"),
                new PostingEngineService.LegInstruction(
                        null, CLEARING_SETTLEMENT_GL, DebitCredit.CREDIT, amount, "Clearing house settlement credit"));

        postingEngineService.postJournal(new PostingEngineService.PostJournalCommand(
                "BATCH-" + ref,
                "CLEARING",
                businessDate,
                businessDate,
                TransactionCode.TRF_EXT_DR,
                "Outward transfer to " + beneficiaryName,
                "CLEARING_SYSTEM",
                legs));

        InterbankTransfer transfer = new InterbankTransfer(
                ref,
                source,
                beneficiaryAccountNumber,
                beneficiaryName,
                beneficiaryBankRouting,
                amount,
                currency,
                ClearingDirection.OUTWARD);

        return transferRepository.save(transfer);
    }

    @Transactional
    public ClearingBatch createOutwardClearingBatch(ClearingCycle cycle, LocalDate businessDate) {
        List<InterbankTransfer> pendingTransfers = transferRepository.findByDirectionAndStatus(
                ClearingDirection.OUTWARD, InterbankTransferStatus.INITIATED);

        String batchNumber = "ACH-OUT-" + businessDate + "-"
                + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        ClearingBatch batch = new ClearingBatch(batchNumber, cycle, ClearingDirection.OUTWARD, businessDate);

        long totalAmount = 0L;
        for (InterbankTransfer transfer : pendingTransfers) {
            totalAmount += transfer.getAmount();
            transfer.setClearingBatch(batch);
            transfer.setStatus(InterbankTransferStatus.PENDING_CLEARING);
        }

        batch.setTotalCount(pendingTransfers.size());
        batch.setTotalAmount(totalAmount);
        batch.setStatus(ClearingBatchStatus.TRANSMITTED);

        ClearingBatch savedBatch = batchRepository.save(batch);
        transferRepository.saveAll(pendingTransfers);
        return savedBatch;
    }

    @Transactional
    public InterbankTransfer processInwardTransfer(
            String transferRef,
            String destAccountNumber,
            String beneficiaryName,
            String sendingBankRouting,
            Long amount,
            String currency,
            LocalDate businessDate) {
        Account dest = accountRepository.findByAccountNumber(destAccountNumber).orElse(null);

        if (dest == null || dest.getAccountStatus() != AccountStatus.ACTIVE) {
            InterbankTransfer returned = new InterbankTransfer(
                    transferRef,
                    null,
                    destAccountNumber,
                    beneficiaryName,
                    sendingBankRouting,
                    amount,
                    currency,
                    ClearingDirection.INWARD);
            returned.setStatus(InterbankTransferStatus.RETURNED);
            returned.setReturnReasonCode(dest == null ? "ACCOUNT_NOT_FOUND" : "ACCOUNT_INACTIVE");
            return transferRepository.save(returned);
        }

        dest.setLedgerBalance(dest.getLedgerBalance() + amount);
        dest.setLastTransactionDate(businessDate);
        accountRepository.save(dest);

        String customerGl = dest.getProduct() != null ? dest.getProduct().getGlControlAccountNumber() : "201001";
        List<PostingEngineService.LegInstruction> legs = List.of(
                new PostingEngineService.LegInstruction(
                        null, CLEARING_SETTLEMENT_GL, DebitCredit.DEBIT, amount, "Clearing settlement debit"),
                new PostingEngineService.LegInstruction(
                        dest.getId(), customerGl, DebitCredit.CREDIT, amount, "Inward transfer credit"));

        postingEngineService.postJournal(new PostingEngineService.PostJournalCommand(
                "BATCH-" + transferRef,
                "CLEARING",
                businessDate,
                businessDate,
                TransactionCode.TRF_EXT_CR,
                "Inward transfer from " + sendingBankRouting,
                "CLEARING_SYSTEM",
                legs));

        InterbankTransfer transfer = new InterbankTransfer(
                transferRef,
                dest,
                destAccountNumber,
                beneficiaryName,
                sendingBankRouting,
                amount,
                currency,
                ClearingDirection.INWARD);
        transfer.setStatus(InterbankTransferStatus.SETTLED);
        return transferRepository.save(transfer);
    }

    @Transactional
    public ClearingBatch settleOutwardBatch(Long batchId, LocalDate businessDate) {
        ClearingBatch batch = batchRepository
                .findById(batchId)
                .orElseThrow(() -> new ResourceNotFoundException("ClearingBatch", batchId));

        batch.setStatus(ClearingBatchStatus.SETTLED);
        batch.setSettledAt(Instant.now());
        batchRepository.save(batch);

        List<InterbankTransfer> transfers = transferRepository.findByClearingBatchId(batchId);
        for (InterbankTransfer transfer : transfers) {
            if (transfer.getStatus() == InterbankTransferStatus.PENDING_CLEARING) {
                transfer.setStatus(InterbankTransferStatus.SETTLED);
            }
        }
        transferRepository.saveAll(transfers);
        return batch;
    }

    @Transactional
    public InterbankTransfer returnOutwardTransfer(Long transferId, String reasonCode, LocalDate businessDate) {
        InterbankTransfer transfer = transferRepository
                .findById(transferId)
                .orElseThrow(() -> new ResourceNotFoundException("InterbankTransfer", transferId));

        if (transfer.getDirection() != ClearingDirection.OUTWARD) {
            throw new IllegalStateException("Only outward transfers can be returned to sender");
        }

        transfer.setStatus(InterbankTransferStatus.RETURNED);
        transfer.setReturnReasonCode(reasonCode);
        transferRepository.save(transfer);

        // Refund sender account
        Account source = transfer.getSourceAccount();
        if (source != null) {
            source.setLedgerBalance(source.getLedgerBalance() + transfer.getAmount());
            accountRepository.save(source);

            String customerGl =
                    source.getProduct() != null ? source.getProduct().getGlControlAccountNumber() : "201001";
            List<PostingEngineService.LegInstruction> legs = List.of(
                    new PostingEngineService.LegInstruction(
                            null,
                            CLEARING_SETTLEMENT_GL,
                            DebitCredit.DEBIT,
                            transfer.getAmount(),
                            "Returned outward transfer refund"),
                    new PostingEngineService.LegInstruction(
                            source.getId(),
                            customerGl,
                            DebitCredit.CREDIT,
                            transfer.getAmount(),
                            "Customer refund for returned transfer"));

            postingEngineService.postJournal(new PostingEngineService.PostJournalCommand(
                    "REFUND-" + transfer.getTransferReference(),
                    "CLEARING",
                    businessDate,
                    businessDate,
                    TransactionCode.REVERSAL,
                    "Returned outward transfer refund: " + reasonCode,
                    "CLEARING_SYSTEM",
                    legs));
        }

        return transfer;
    }
}
