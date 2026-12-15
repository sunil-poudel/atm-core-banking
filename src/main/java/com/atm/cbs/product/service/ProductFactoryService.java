package com.atm.cbs.product.service;

import com.atm.cbs.common.exception.DuplicateResourceException;
import com.atm.cbs.common.exception.ResourceNotFoundException;
import com.atm.cbs.product.domain.CompoundingFrequency;
import com.atm.cbs.product.domain.DayCountConvention;
import com.atm.cbs.product.domain.Product;
import com.atm.cbs.product.domain.ProductType;
import com.atm.cbs.product.repository.ProductRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductFactoryService {

    private final ProductRepository productRepository;

    public ProductFactoryService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional
    public Product createProduct(
            String productCode,
            String productName,
            ProductType productType,
            String currency,
            String glControlAccountNumber,
            String interestExpenseGlNumber,
            String interestPayableGlNumber,
            DayCountConvention dayCountConvention,
            CompoundingFrequency compoundingFrequency,
            Long minimumBalance,
            int dormancyDays,
            boolean isOverdraftAllowed,
            Long maxOverdraftLimit,
            BigDecimal tdsRatePercentage) {
        if (productRepository.findByProductCode(productCode).isPresent()) {
            throw new DuplicateResourceException("Product", "productCode", productCode);
        }

        Product product = new Product(
                productCode,
                productName,
                productType,
                currency,
                glControlAccountNumber,
                interestExpenseGlNumber,
                interestPayableGlNumber,
                dayCountConvention,
                compoundingFrequency,
                minimumBalance,
                dormancyDays,
                isOverdraftAllowed,
                maxOverdraftLimit,
                tdsRatePercentage);

        return productRepository.save(product);
    }

    public Product getProduct(Long id) {
        return productRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Product", id));
    }

    public Product getProductByCode(String productCode) {
        return productRepository
                .findByProductCode(productCode)
                .orElseThrow(() -> new ResourceNotFoundException("Product", productCode));
    }

    public List<Product> getAllActiveProducts() {
        return productRepository.findByIsActiveTrue();
    }
}
