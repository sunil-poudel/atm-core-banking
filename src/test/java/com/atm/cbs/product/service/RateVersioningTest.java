package com.atm.cbs.product.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.atm.cbs.product.domain.*;
import com.atm.cbs.product.repository.InterestSlabRepository;
import com.atm.cbs.product.repository.ProductRepository;
import com.atm.cbs.product.repository.RateVersionRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RateVersioningTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private RateVersionRepository rateVersionRepository;

    @Mock
    private InterestSlabRepository slabRepository;

    private RateVersioningService rateVersioningService;

    @BeforeEach
    void setUp() {
        rateVersioningService = new RateVersioningService(productRepository, rateVersionRepository, slabRepository);
    }

    @Test
    @DisplayName("Should add rate version with progressive slabs")
    void testAddRateVersion() {
        Product product = new Product();
        product.setId(1L);
        product.setProductCode("SB-GEN-01");

        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(rateVersionRepository.findTopByProductIdOrderByVersionNumberDesc(1L))
                .thenReturn(Optional.empty());
        when(rateVersionRepository.save(any(RateVersion.class))).thenAnswer(i -> {
            RateVersion rv = i.getArgument(0);
            rv.setId(10L);
            return rv;
        });

        var slab1 = new RateVersioningService.SlabInput(1, 0L, 10000000L, new BigDecimal("3.5000"), true);
        var slab2 = new RateVersioningService.SlabInput(2, 10000000L, null, new BigDecimal("4.5000"), true);

        RateVersion version = rateVersioningService.addRateVersion(1L, LocalDate.of(2026, 1, 1), List.of(slab1, slab2));

        assertThat(version).isNotNull();
        assertThat(version.getVersionNumber()).isEqualTo(1);
        assertThat(version.getEffectiveFrom()).isEqualTo(LocalDate.of(2026, 1, 1));
        verify(rateVersionRepository).save(any(RateVersion.class));
        verify(slabRepository).saveAll(anyList());
    }

    @Test
    @DisplayName("Should compute progressive interest across slabs correctly")
    void testComputeProgressiveInterest() {
        Product product = new Product();
        product.setId(1L);

        RateVersion rateVersion = new RateVersion(product, 1, LocalDate.of(2026, 1, 1), null);
        rateVersion.setId(10L);

        InterestSlab slab1 = new InterestSlab(rateVersion, 1, 0L, 10000000L, new BigDecimal("3.5000"), true);
        InterestSlab slab2 = new InterestSlab(rateVersion, 2, 10000000L, null, new BigDecimal("4.5000"), true);

        when(rateVersionRepository.findEffectiveRateVersion(1L, LocalDate.of(2026, 6, 1)))
                .thenReturn(Optional.of(rateVersion));
        when(slabRepository.findByRateVersionIdOrderByTierNumberAsc(10L)).thenReturn(List.of(slab1, slab2));

        // Balance = 15,000,000 minor units ($150,000)
        // Tier 1: 10,000,000 * 3.5% = 350,000 annual
        // Tier 2: 5,000,000 * 4.5% = 225,000 annual
        // Total annual interest = 575,000 minor units
        // Daily interest for 1 day (ACTUAL_365) = 575000 / 365 = 1575.34...
        BigDecimal annualInterest =
                rateVersioningService.calculateAnnualInterest(1L, LocalDate.of(2026, 6, 1), 15000000L);

        assertThat(annualInterest).isEqualByComparingTo(new BigDecimal("575000.0000"));
    }
}
