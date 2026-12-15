package com.atm.cbs.ledger.repository;

import com.atm.cbs.ledger.domain.GlAccount;
import com.atm.cbs.ledger.domain.GlCategory;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface GlAccountRepository extends JpaRepository<GlAccount, Long> {

    Optional<GlAccount> findByGlCode(String glCode);

    List<GlAccount> findByCategory(GlCategory category);

    List<GlAccount> findByControlAccountTrue();

    List<GlAccount> findByParentGlCode(String parentGlCode);
}
