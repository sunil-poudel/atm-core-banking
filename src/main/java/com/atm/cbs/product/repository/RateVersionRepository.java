package com.atm.cbs.product.repository;

import com.atm.cbs.product.domain.RateVersion;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface RateVersionRepository extends JpaRepository<RateVersion, Long> {
    List<RateVersion> findByProductIdOrderByVersionNumberDesc(Long productId);

    Optional<RateVersion> findTopByProductIdOrderByVersionNumberDesc(Long productId);

    @Query(
            """
        SELECT rv FROM RateVersion rv
        WHERE rv.product.id = :productId
          AND rv.effectiveFrom <= :asOfDate
          AND (rv.effectiveTo IS NULL OR rv.effectiveTo >= :asOfDate)
        ORDER BY rv.effectiveFrom DESC, rv.versionNumber DESC
        LIMIT 1
    """)
    Optional<RateVersion> findEffectiveRateVersion(
            @Param("productId") Long productId, @Param("asOfDate") LocalDate asOfDate);
}
