package com.atm.cbs.account.repository;

import com.atm.cbs.account.domain.Account;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface AccountRepository extends JpaRepository<Account, Long> {

    Optional<Account> findByAccountNumber(String accountNumber);

    List<Account> findByCustomerId(Long customerId);

    List<Account> findByBranchId(Long branchId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Account a WHERE a.id = :id")
    Optional<Account> findWithLockById(@Param("id") Long id);

    @Query(value = "SELECT COALESCE(MAX(id), 0) + 100000 FROM account", nativeQuery = true)
    Long getNextAccountNumberSequence();

    @Query("SELECT a FROM Account a WHERE a.product.glControlAccountNumber = :glAccountNumber")
    List<Account> findByProductGlControlAccountNumber(@Param("glAccountNumber") String glAccountNumber);

    @Query(
            "SELECT COALESCE(SUM(a.ledgerBalance), 0) FROM Account a WHERE a.product.glControlAccountNumber = :glAccountNumber")
    Long sumLedgerBalanceByProductGlControlAccountNumber(@Param("glAccountNumber") String glAccountNumber);
}
