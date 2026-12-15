package com.atm.cbs.organization.repository;

import com.atm.cbs.organization.domain.SystemBusinessDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SystemBusinessDateRepository extends JpaRepository<SystemBusinessDate, Long> {

    Optional<SystemBusinessDate> findFirstByOrderByIdAsc();
}
