package com.atm.cbs.product.repository;

import com.atm.cbs.product.domain.Product;
import com.atm.cbs.product.domain.ProductType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
    Optional<Product> findByProductCode(String productCode);

    List<Product> findByProductType(ProductType productType);

    List<Product> findByIsActiveTrue();
}
