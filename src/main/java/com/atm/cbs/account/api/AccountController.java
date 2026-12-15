package com.atm.cbs.account.api;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.account.domain.OperatingMode;
import com.atm.cbs.account.service.AccountLifecycleService;
import com.atm.cbs.common.api.ApiResponse;
import com.atm.cbs.customer.domain.Customer;
import com.atm.cbs.customer.service.CustomerService;
import com.atm.cbs.organization.domain.Branch;
import com.atm.cbs.organization.service.BranchService;
import com.atm.cbs.product.domain.Product;
import com.atm.cbs.product.service.ProductFactoryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/accounts")
public class AccountController {

    private final AccountLifecycleService accountLifecycleService;
    private final CustomerService customerService;
    private final ProductFactoryService productFactoryService;
    private final BranchService branchService;

    public record OpenAccountRequest(
            @NotNull Long customerId,
            @NotNull Long productId,
            @NotNull Long branchId,
            String currency,
            OperatingMode operatingMode,
            Long minimumBalanceOverride,
            Long overdraftLimit) {}

    public record AccountActionRequest(String reason, LocalDate effectiveDate) {}

    public AccountController(
            AccountLifecycleService accountLifecycleService,
            CustomerService customerService,
            ProductFactoryService productFactoryService,
            BranchService branchService) {
        this.accountLifecycleService = accountLifecycleService;
        this.customerService = customerService;
        this.productFactoryService = productFactoryService;
        this.branchService = branchService;
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OFFICER', 'TELLER')")
    public ResponseEntity<ApiResponse<Account>> openDraftAccount(@Valid @RequestBody OpenAccountRequest req) {
        Customer customer = customerService.getCustomerById(req.customerId());
        Product product = productFactoryService.getProduct(req.productId());
        Branch branch = branchService.getBranchById(req.branchId());

        Account account = accountLifecycleService.openDraftAccount(
                customer,
                product,
                branch,
                req.currency(),
                req.operatingMode(),
                req.minimumBalanceOverride(),
                req.overdraftLimit());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.of(account));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OFFICER', 'TELLER', 'AUDITOR')")
    public ResponseEntity<ApiResponse<Account>> getAccount(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.of(accountLifecycleService.getAccount(id)));
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OFFICER', 'TELLER')")
    public ResponseEntity<ApiResponse<Account>> submitForApproval(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.of(accountLifecycleService.submitForApproval(id)));
    }

    @PostMapping("/{id}/activate")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OFFICER')")
    public ResponseEntity<ApiResponse<Account>> activateAccount(
            @PathVariable Long id, @RequestBody(required = false) AccountActionRequest req) {
        LocalDate date = (req != null && req.effectiveDate() != null) ? req.effectiveDate() : LocalDate.now();
        return ResponseEntity.ok(ApiResponse.of(accountLifecycleService.activateAccount(id, date)));
    }

    @PostMapping("/{id}/freeze")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'COMPLIANCE')")
    public ResponseEntity<ApiResponse<Account>> freezeAccount(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.of(accountLifecycleService.freezeAccount(id)));
    }

    @PostMapping("/{id}/unfreeze")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'COMPLIANCE')")
    public ResponseEntity<ApiResponse<Account>> unfreezeAccount(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.of(accountLifecycleService.unfreezeAccount(id)));
    }

    @PostMapping("/{id}/pnd")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OFFICER', 'COMPLIANCE')")
    public ResponseEntity<ApiResponse<Account>> setPostNoDebit(
            @PathVariable Long id, @RequestParam(name = "enabled", defaultValue = "true") boolean enabled) {
        return ResponseEntity.ok(ApiResponse.of(accountLifecycleService.setPostNoDebit(id, enabled)));
    }

    @PostMapping("/{id}/close")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OFFICER')")
    public ResponseEntity<ApiResponse<Account>> closeAccount(
            @PathVariable Long id, @RequestBody(required = false) AccountActionRequest req) {
        LocalDate date = (req != null && req.effectiveDate() != null) ? req.effectiveDate() : LocalDate.now();
        return ResponseEntity.ok(ApiResponse.of(accountLifecycleService.closeAccount(id, date)));
    }
}
