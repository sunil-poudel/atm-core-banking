package com.atm.cbs.transfer.repository;

import com.atm.cbs.transfer.domain.Lien;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface LienRepository extends JpaRepository<Lien, Long> {
    Optional<Lien> findByLienReference(String lienReference);

    @Query("SELECT l FROM Lien l WHERE l.account.id = :accountId AND l.status = 'ACTIVE'")
    List<Lien> findActiveLiensByAccountId(@Param("accountId") Long accountId);
}
