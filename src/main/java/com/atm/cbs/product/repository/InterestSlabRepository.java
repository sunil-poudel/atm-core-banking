package com.atm.cbs.product.repository;

import com.atm.cbs.product.domain.InterestSlab;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface InterestSlabRepository extends JpaRepository<InterestSlab, Long> {
    List<InterestSlab> findByRateVersionIdOrderByTierNumberAsc(Long rateVersionId);
}
