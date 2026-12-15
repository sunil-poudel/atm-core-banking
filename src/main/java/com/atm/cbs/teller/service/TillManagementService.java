package com.atm.cbs.teller.service;

import com.atm.cbs.common.exception.ResourceNotFoundException;
import com.atm.cbs.organization.domain.Till;
import com.atm.cbs.organization.domain.Vault;
import com.atm.cbs.organization.repository.TillRepository;
import com.atm.cbs.organization.repository.VaultRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TillManagementService {

    private final TillRepository tillRepository;
    private final VaultRepository vaultRepository;

    public TillManagementService(TillRepository tillRepository, VaultRepository vaultRepository) {
        this.tillRepository = tillRepository;
        this.vaultRepository = vaultRepository;
    }

    @Transactional
    public Till openTill(Long tillId, Long userId, long startingBalance) {
        Till till = tillRepository.findById(tillId).orElseThrow(() -> new ResourceNotFoundException("Till", tillId));
        till.openTill(userId, startingBalance);
        return tillRepository.save(till);
    }

    @Transactional
    public Till closeTill(Long tillId) {
        Till till = tillRepository.findById(tillId).orElseThrow(() -> new ResourceNotFoundException("Till", tillId));
        till.closeTill();
        return tillRepository.save(till);
    }

    @Transactional
    public void transferVaultToTill(Long vaultId, Long tillId, long amount) {
        Vault vault =
                vaultRepository.findById(vaultId).orElseThrow(() -> new ResourceNotFoundException("Vault", vaultId));
        Till till = tillRepository.findById(tillId).orElseThrow(() -> new ResourceNotFoundException("Till", tillId));

        if (vault.getCurrentBalance() < amount) {
            throw new IllegalStateException(
                    "Insufficient cash in vault: requested " + amount + ", available " + vault.getCurrentBalance());
        }

        vault.debit(amount);
        till.credit(amount);

        vaultRepository.save(vault);
        tillRepository.save(till);
    }

    @Transactional
    public void transferTillToVault(Long tillId, Long vaultId, long amount) {
        Till till = tillRepository.findById(tillId).orElseThrow(() -> new ResourceNotFoundException("Till", tillId));
        Vault vault =
                vaultRepository.findById(vaultId).orElseThrow(() -> new ResourceNotFoundException("Vault", vaultId));

        till.debit(amount);
        vault.credit(amount);

        tillRepository.save(till);
        vaultRepository.save(vault);
    }
}
