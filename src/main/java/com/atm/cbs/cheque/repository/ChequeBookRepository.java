package com.atm.cbs.cheque.repository;

import com.atm.cbs.cheque.domain.ChequeBook;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ChequeBookRepository extends JpaRepository<ChequeBook, Long> {
    Optional<ChequeBook> findByBookNumber(String bookNumber);

    List<ChequeBook> findByAccountId(Long accountId);
}
