package com.atm.cbs.product.api;

import com.atm.cbs.common.api.ApiResponse;
import com.atm.cbs.product.domain.CompoundingFrequency;
import com.atm.cbs.product.domain.DayCountConvention;
import com.atm.cbs.product.domain.Product;
import com.atm.cbs.product.domain.ProductType;
import com.atm.cbs.product.domain.RateVersion;
import com.atm.cbs.product.service.ProductFactoryService;
import com.atm.cbs.product.service.RateVersioningService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final ProductFactoryService productFactoryService;
    private final RateVersioningService rateVersioningService;

    public record CreateProductRequest(
            @NotBlank String productCode,
            @NotBlank String productName,
            @NotNull ProductType productType,
            String currency,
            @NotBlank String glControlAccountNumber,
            String interestExpenseGlNumber,
            String interestPayableGlNumber,
            DayCountConvention dayCountConvention,
            CompoundingFrequency compoundingFrequency,
            Long minimumBalance,
            Integer dormancyDays,
            Boolean isOverdraftAllowed,
            Long maxOverdraftLimit,
            BigDecimal tdsRatePercentage) {}

    public record AddRateVersionRequest(
            @NotNull LocalDate effectiveFrom, @NotNull List<RateVersioningService.SlabInput> slabs) {}

    public ProductController(ProductFactoryService productFactoryService, RateVersioningService rateVersioningService) {
        this.productFactoryService = productFactoryService;
        this.rateVersioningService = rateVersioningService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Product>>> listProducts() {
        return ResponseEntity.ok(ApiResponse.of(productFactoryService.getAllActiveProducts()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Product>> getProduct(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.of(productFactoryService.getProduct(id)));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<ApiResponse<Product>> createProduct(@Valid @RequestBody CreateProductRequest req) {
        Product created = productFactoryService.createProduct(
                req.productCode(),
                req.productName(),
                req.productType(),
                req.currency() != null ? req.currency() : "USD",
                req.glControlAccountNumber(),
                req.interestExpenseGlNumber(),
                req.interestPayableGlNumber(),
                req.dayCountConvention() != null ? req.dayCountConvention() : DayCountConvention.ACTUAL_365,
                req.compoundingFrequency() != null ? req.compoundingFrequency() : CompoundingFrequency.MONTHLY,
                req.minimumBalance() != null ? req.minimumBalance() : 0L,
                req.dormancyDays() != null ? req.dormancyDays() : 730,
                req.isOverdraftAllowed() != null ? req.isOverdraftAllowed() : false,
                req.maxOverdraftLimit() != null ? req.maxOverdraftLimit() : 0L,
                req.tdsRatePercentage() != null ? req.tdsRatePercentage() : new BigDecimal("10.00"));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.of(created));
    }

    @PostMapping("/{id}/rates")
    @PreAuthorize("hasAuthority('ADMIN')")
    public ResponseEntity<ApiResponse<RateVersion>> addRateVersion(
            @PathVariable Long id, @Valid @RequestBody AddRateVersionRequest req) {
        RateVersion version = rateVersioningService.addRateVersion(id, req.effectiveFrom(), req.slabs());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.of(version));
    }
}
