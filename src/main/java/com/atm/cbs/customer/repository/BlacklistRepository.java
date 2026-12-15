package com.atm.cbs.customer.repository;

import com.atm.cbs.customer.domain.Blacklist;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface BlacklistRepository extends JpaRepository<Blacklist, Long> {

    @Query("SELECT b FROM Blacklist b WHERE LOWER(b.entityName) = LOWER(:entityName) AND b.active = true")
    Optional<Blacklist> findActiveByEntityName(@Param("entityName") String entityName);
}
