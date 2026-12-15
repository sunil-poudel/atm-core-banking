package com.atm.cbs.transfer.service;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.repository.AccountRepository;
import com.atm.cbs.common.exception.ResourceNotFoundException;
import com.atm.cbs.transfer.domain.AmountHold;
import com.atm.cbs.transfer.domain.HoldStatus;
import com.atm.cbs.transfer.domain.Lien;
import com.atm.cbs.transfer.domain.LienStatus;
import com.atm.cbs.transfer.repository.AmountHoldRepository;
import com.atm.cbs.transfer.repository.LienRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HoldManagementService {

    private final AmountHoldRepository holdRepository;
    private final LienRepository lienRepository;
    private final AccountRepository accountRepository;

    public HoldManagementService(
            AmountHoldRepository holdRepository, LienRepository lienRepository, AccountRepository accountRepository) {
        this.holdRepository = holdRepository;
        this.lienRepository = lienRepository;
        this.accountRepository = accountRepository;
    }

    @Transactional
    public AmountHold placeHold(Long accountId, Long holdAmount, String reason, Instant expiresAt, String createdBy) {
        Account account = accountRepository
                .findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account", accountId));

        String ref = "HLD-" + UUID.randomUUID().toString().substring(0, 16).toUpperCase();
        AmountHold hold = new AmountHold(ref, account, holdAmount, reason, expiresAt, createdBy);
        return holdRepository.save(hold);
    }

    @Transactional
    public AmountHold releaseHold(Long holdId, String releasedBy) {
        AmountHold hold =
                holdRepository.findById(holdId).orElseThrow(() -> new ResourceNotFoundException("AmountHold", holdId));

        hold.setStatus(HoldStatus.RELEASED);
        hold.setReleasedAt(Instant.now());
        return holdRepository.save(hold);
    }

    public long getActiveHoldsTotal(Long accountId) {
        List<AmountHold> activeHolds = holdRepository.findActiveHoldsByAccountId(accountId);
        return activeHolds.stream().mapToLong(AmountHold::getHoldAmount).sum();
    }

    @Transactional
    public Lien placeLien(
            Long accountId,
            Long lienAmount,
            String beneficiaryName,
            String legalOrderNumber,
            String reason,
            String createdBy) {
        Account account = accountRepository
                .findById(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account", accountId));

        String ref = "LIEN-" + UUID.randomUUID().toString().substring(0, 16).toUpperCase();
        Lien lien = new Lien(ref, account, lienAmount, beneficiaryName, legalOrderNumber, reason, createdBy);
        return lienRepository.save(lien);
    }

    @Transactional
    public Lien liftLien(Long lienId, String liftedBy) {
        Lien lien = lienRepository.findById(lienId).orElseThrow(() -> new ResourceNotFoundException("Lien", lienId));

        lien.setStatus(LienStatus.LIFTED);
        lien.setLiftedAt(Instant.now());
        return lienRepository.save(lien);
    }

    public long getActiveLiensTotal(Long accountId) {
        List<Lien> activeLiens = lienRepository.findActiveLiensByAccountId(accountId);
        return activeLiens.stream().mapToLong(Lien::getLienAmount).sum();
    }
}
