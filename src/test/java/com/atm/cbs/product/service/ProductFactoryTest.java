package com.atm.cbs.product.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.atm.cbs.common.exception.BankingException;
import com.atm.cbs.product.domain.*;
import com.atm.cbs.product.repository.ProductRepository;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProductFactoryTest {

    @Mock
    private ProductRepository productRepository;

    private ProductFactoryService productFactoryService;

    @BeforeEach
    void setUp() {
        productFactoryService = new ProductFactoryService(productRepository);
    }

    @Test
    @DisplayName("Should create product successfully with valid configuration")
    void testCreateProduct() {
        when(productRepository.findByProductCode("SB-GEN-01")).thenReturn(Optional.empty());
        when(productRepository.save(any(Product.class))).thenAnswer(i -> {
            Product p = i.getArgument(0);
            p.setId(1L);
            return p;
        });

        Product created = productFactoryService.createProduct(
                "SB-GEN-01",
                "Standard Savings Account",
                ProductType.SAVINGS,
                "USD",
                "201001",
                "501001",
                "203001",
                DayCountConvention.ACTUAL_365,
                CompoundingFrequency.MONTHLY,
                10000L, // $100.00 min balance
                730,
                false,
                0L,
                new BigDecimal("10.00"));

        assertThat(created).isNotNull();
        assertThat(created.getId()).isEqualTo(1L);
        assertThat(created.getProductCode()).isEqualTo("SB-GEN-01");
        assertThat(created.getProductType()).isEqualTo(ProductType.SAVINGS);
        assertThat(created.isActive()).isTrue();
        verify(productRepository).save(any(Product.class));
    }

    @Test
    @DisplayName("Should reject product with duplicate code")
    void testDuplicateProductCode() {
        Product existing = new Product();
        existing.setProductCode("SB-GEN-01");
        when(productRepository.findByProductCode("SB-GEN-01")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> productFactoryService.createProduct(
                        "SB-GEN-01",
                        "Standard Savings Account",
                        ProductType.SAVINGS,
                        "USD",
                        "201001",
                        "501001",
                        "203001",
                        DayCountConvention.ACTUAL_365,
                        CompoundingFrequency.MONTHLY,
                        10000L,
                        730,
                        false,
                        0L,
                        new BigDecimal("10.00")))
                .isInstanceOf(BankingException.class)
                .hasMessageContaining("already exists");

        verify(productRepository, never()).save(any(Product.class));
    }
}
