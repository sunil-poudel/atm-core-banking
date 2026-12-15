package com.atm.cbs.si.service;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.common.exception.ResourceNotFoundException;
import com.atm.cbs.common.exception.SameAccountTransferException;
import com.atm.cbs.si.domain.SiFrequency;
import com.atm.cbs.si.domain.SiStatus;
import com.atm.cbs.si.domain.StandingInstruction;
import com.atm.cbs.si.repository.StandingInstructionRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StandingInstructionService {

    private final StandingInstructionRepository siRepository;
    private final AccountRepository accountRepository;

    public StandingInstructionService(StandingInstructionRepository siRepository, AccountRepository accountRepository) {
        this.siRepository = siRepository;
        this.accountRepository = accountRepository;
    }

    @Transactional
    public StandingInstruction createInstruction(
            Long sourceAccountId,
            Long destinationAccountId,
            Long transferAmount,
            SiFrequency frequency,
            LocalDate startDate,
            LocalDate endDate,
            String narrative,
            String createdBy) {
        if (sourceAccountId.equals(destinationAccountId)) {
            throw new SameAccountTransferException();
        }

        Account source = accountRepository
                .findById(sourceAccountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account", sourceAccountId));
        Account dest = accountRepository
                .findById(destinationAccountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account", destinationAccountId));

        String ref = "SI-" + UUID.randomUUID().toString().substring(0, 16).toUpperCase();
        StandingInstruction si = new StandingInstruction(
                ref, source, dest, transferAmount, frequency, startDate, startDate, endDate, narrative, 3, createdBy);

        return siRepository.save(si);
    }

    @Transactional
    public StandingInstruction cancelInstruction(Long instructionId, String cancelledBy) {
        StandingInstruction si = siRepository
                .findById(instructionId)
                .orElseThrow(() -> new ResourceNotFoundException("StandingInstruction", instructionId));

        si.setStatus(SiStatus.CANCELLED);
        return siRepository.save(si);
    }

    @Transactional
    public StandingInstruction suspendInstruction(Long instructionId) {
        StandingInstruction si = siRepository
                .findById(instructionId)
                .orElseThrow(() -> new ResourceNotFoundException("StandingInstruction", instructionId));

        si.setStatus(SiStatus.SUSPENDED);
        return siRepository.save(si);
    }

    public List<StandingInstruction> getInstructionsForAccount(Long sourceAccountId) {
        return siRepository.findBySourceAccountId(sourceAccountId);
    }
}
