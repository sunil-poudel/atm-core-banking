package com.atm.cbs.ledger.service;

import com.atm.cbs.common.exception.ResourceNotFoundException;
import com.atm.cbs.ledger.domain.GlAccount;
import com.atm.cbs.ledger.domain.GlCategory;
import com.atm.cbs.ledger.repository.GlAccountRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChartOfAccountsService {

    private final GlAccountRepository glAccountRepository;

    public ChartOfAccountsService(GlAccountRepository glAccountRepository) {
        this.glAccountRepository = glAccountRepository;
    }

    public GlAccount getAccountByGlCode(String glCode) {
        return glAccountRepository
                .findByGlCode(glCode)
                .orElseThrow(() -> new ResourceNotFoundException("GL Account", glCode));
    }

    public List<GlAccount> getAllAccounts() {
        return glAccountRepository.findAll();
    }

    public List<GlAccount> getAccountsByCategory(GlCategory category) {
        return glAccountRepository.findByCategory(category);
    }

    public List<GlAccount> getControlAccounts() {
        return glAccountRepository.findByControlAccountTrue();
    }

    @Transactional
    public GlAccount createAccount(GlAccount glAccount) {
        return glAccountRepository.save(glAccount);
    }
}
