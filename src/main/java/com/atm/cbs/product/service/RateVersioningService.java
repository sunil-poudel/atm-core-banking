package com.atm.cbs.product.service;

import com.atm.cbs.common.exception.ResourceNotFoundException;
import com.atm.cbs.product.domain.InterestSlab;
import com.atm.cbs.product.domain.Product;
import com.atm.cbs.product.domain.RateVersion;
import com.atm.cbs.product.repository.InterestSlabRepository;
import com.atm.cbs.product.repository.ProductRepository;
import com.atm.cbs.product.repository.RateVersionRepository;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RateVersioningService {

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");
    private static final MathContext MC = new MathContext(16, RoundingMode.HALF_UP);

    private final ProductRepository productRepository;
    private final RateVersionRepository rateVersionRepository;
    private final InterestSlabRepository slabRepository;

    public record SlabInput(
            int tierNumber, Long fromBalance, Long toBalance, BigDecimal annualRatePercentage, boolean isProgressive) {}

    public RateVersioningService(
            ProductRepository productRepository,
            RateVersionRepository rateVersionRepository,
            InterestSlabRepository slabRepository) {
        this.productRepository = productRepository;
        this.rateVersionRepository = rateVersionRepository;
        this.slabRepository = slabRepository;
    }

    @Transactional
    public RateVersion addRateVersion(Long productId, LocalDate effectiveFrom, List<SlabInput> slabs) {
        Product product = productRepository
                .findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product", productId));

        Optional<RateVersion> latestVersionOpt =
                rateVersionRepository.findTopByProductIdOrderByVersionNumberDesc(productId);
        int nextVersion = 1;
        if (latestVersionOpt.isPresent()) {
            RateVersion latest = latestVersionOpt.get();
            nextVersion = latest.getVersionNumber() + 1;
            if (latest.getEffectiveTo() == null && !latest.getEffectiveFrom().isAfter(effectiveFrom)) {
                latest.setEffectiveTo(effectiveFrom.minusDays(1));
                rateVersionRepository.save(latest);
            }
        }

        RateVersion rateVersion = new RateVersion(product, nextVersion, effectiveFrom, null);
        RateVersion savedVersion = rateVersionRepository.save(rateVersion);

        List<InterestSlab> slabsToSave = new ArrayList<>();
        for (SlabInput input : slabs) {
            InterestSlab slab = new InterestSlab(
                    savedVersion,
                    input.tierNumber(),
                    input.fromBalance(),
                    input.toBalance(),
                    input.annualRatePercentage(),
                    input.isProgressive());
            slabsToSave.add(slab);
        }

        slabRepository.saveAll(slabsToSave);
        return savedVersion;
    }

    public BigDecimal calculateAnnualInterest(Long productId, LocalDate asOfDate, long balance) {
        if (balance <= 0) {
            return BigDecimal.ZERO;
        }

        Optional<RateVersion> versionOpt = rateVersionRepository.findEffectiveRateVersion(productId, asOfDate);
        if (versionOpt.isEmpty()) {
            return BigDecimal.ZERO;
        }

        List<InterestSlab> slabs = slabRepository.findByRateVersionIdOrderByTierNumberAsc(
                versionOpt.get().getId());
        if (slabs.isEmpty()) {
            return BigDecimal.ZERO;
        }

        boolean isProgressive = slabs.getFirst().isProgressive();
        BigDecimal totalInterest = BigDecimal.ZERO;

        if (isProgressive) {
            for (InterestSlab slab : slabs) {
                if (balance <= slab.getFromBalance()) {
                    continue;
                }
                long tierCap = slab.getToBalance() != null ? slab.getToBalance() : balance;
                long applicableBalance = Math.min(balance, tierCap) - slab.getFromBalance();
                if (applicableBalance > 0) {
                    BigDecimal tierBalance = BigDecimal.valueOf(applicableBalance);
                    BigDecimal rateFraction =
                            slab.getAnnualRatePercentage().divide(ONE_HUNDRED, 8, RoundingMode.HALF_UP);
                    BigDecimal slabInterest = tierBalance.multiply(rateFraction, MC);
                    totalInterest = totalInterest.add(slabInterest);
                }
            }
        } else {
            for (InterestSlab slab : slabs) {
                boolean meetsMin = balance >= slab.getFromBalance();
                boolean meetsMax = slab.getToBalance() == null || balance < slab.getToBalance();
                if (meetsMin && meetsMax) {
                    BigDecimal totalBal = BigDecimal.valueOf(balance);
                    BigDecimal rateFraction =
                            slab.getAnnualRatePercentage().divide(ONE_HUNDRED, 8, RoundingMode.HALF_UP);
                    return totalBal.multiply(rateFraction, MC).setScale(4, RoundingMode.HALF_UP);
                }
            }
        }

        return totalInterest.setScale(4, RoundingMode.HALF_UP);
    }
}
