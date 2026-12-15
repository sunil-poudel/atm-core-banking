package com.atm.cbs.cheque.repository;

import com.atm.cbs.cheque.domain.ChequeLeaf;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ChequeLeafRepository extends JpaRepository<ChequeLeaf, Long> {
    Optional<ChequeLeaf> findByAccountIdAndLeafNumber(Long accountId, Long leafNumber);

    List<ChequeLeaf> findByChequeBookId(Long chequeBookId);

    @Query("SELECT MAX(l.leafNumber) FROM ChequeLeaf l WHERE l.account.id = :accountId")
    Optional<Long> findMaxLeafNumberByAccountId(@Param("accountId") Long accountId);
}
