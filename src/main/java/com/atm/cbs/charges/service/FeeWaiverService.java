package com.atm.cbs.charges.service;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.charges.domain.FeeSchedule;
import com.atm.cbs.charges.domain.FeeWaiverRequest;
import com.atm.cbs.charges.domain.FeeWaiverStatus;
import com.atm.cbs.charges.repository.FeeScheduleRepository;
import com.atm.cbs.charges.repository.FeeWaiverRequestRepository;
import com.atm.cbs.common.exception.MakerCannotBeCheckerException;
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
public class FeeWaiverService {

    private final FeeWaiverRequestRepository waiverRepository;
    private final FeeScheduleRepository feeScheduleRepository;
    private final AccountRepository accountRepository;
    private final PostingEngineService postingEngineService;

    public FeeWaiverService(
            FeeWaiverRequestRepository waiverRepository,
            FeeScheduleRepository feeScheduleRepository,
            AccountRepository accountRepository,
            PostingEngineService postingEngineService) {
        this.waiverRepository = waiverRepository;
        this.feeScheduleRepository = feeScheduleRepository;
        this.accountRepository = accountRepository;
        this.postingEngineService = postingEngineService;
    }

    @Transactional
    public FeeWaiverRequest submitWaiverRequest(
            Long feeScheduleId, Long accountId, Long waivedAmount, String reason, Long makerUserId) {
        FeeSchedule feeSchedule = feeScheduleRepository
                .findById(feeScheduleId)
                .orElseThrow(() -> new ResourceNotFoundException("FeeSchedule", feeScheduleId));

        Account account = accountRepository
                .findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account", accountId));

        FeeWaiverRequest request = new FeeWaiverRequest(feeSchedule, account, waivedAmount, reason, makerUserId);
        return waiverRepository.save(request);
    }

    @Transactional
    public FeeWaiverRequest approveWaiverRequest(Long requestId, Long checkerUserId, LocalDate businessDate) {
        FeeWaiverRequest request = waiverRepository
                .findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("FeeWaiverRequest", requestId));

        if (request.getMakerUserId().equals(checkerUserId)) {
            throw new MakerCannotBeCheckerException(checkerUserId, requestId);
        }

        if (request.getStatus() != FeeWaiverStatus.PENDING) {
            throw new IllegalStateException("Fee waiver request is not in PENDING state");
        }

        request.setStatus(FeeWaiverStatus.APPROVED);
        request.setCheckerUserId(checkerUserId);
        request.setResolvedAt(Instant.now());
        waiverRepository.save(request);

        // Compensating ledger refund to customer account
        Account account = request.getAccount();
        account.setLedgerBalance(account.getLedgerBalance() + request.getWaivedAmount());
        accountRepository.save(account);

        String feeGl = request.getFeeSchedule().getFeeGlIncomeAccount();
        String customerGl = account.getProduct() != null ? account.getProduct().getGlControlAccountNumber() : "201001";

        String batchRef = "WAIVER-REFUND-" + request.getId() + "-"
                + UUID.randomUUID().toString().substring(0, 8);
        List<PostingEngineService.LegInstruction> legs = List.of(
                new PostingEngineService.LegInstruction(
                        null, feeGl, DebitCredit.DEBIT, request.getWaivedAmount(), "Compensating fee waiver refund"),
                new PostingEngineService.LegInstruction(
                        account.getId(),
                        customerGl,
                        DebitCredit.CREDIT,
                        request.getWaivedAmount(),
                        "Fee waiver refund credit"));

        postingEngineService.postJournal(new PostingEngineService.PostJournalCommand(
                batchRef,
                "FEE_WAIVER",
                businessDate,
                businessDate,
                TransactionCode.REVERSAL,
                "Approved fee waiver refund for " + account.getAccountNumber(),
                "CHECKER-" + checkerUserId,
                legs));

        return request;
    }

    @Transactional
    public FeeWaiverRequest rejectWaiverRequest(Long requestId, Long checkerUserId, String reason) {
        FeeWaiverRequest request = waiverRepository
                .findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("FeeWaiverRequest", requestId));

        if (request.getMakerUserId().equals(checkerUserId)) {
            throw new MakerCannotBeCheckerException(checkerUserId, requestId);
        }

        if (request.getStatus() != FeeWaiverStatus.PENDING) {
            throw new IllegalStateException("Fee waiver request is not in PENDING state");
        }

        request.setStatus(FeeWaiverStatus.REJECTED);
        request.setCheckerUserId(checkerUserId);
        request.setResolvedAt(Instant.now());
        return waiverRepository.save(request);
    }
}
