package com.atm.cbs.teller.api;

import com.atm.cbs.common.api.ApiResponse;
import com.atm.cbs.identity.domain.StaffUser;
import com.atm.cbs.identity.repository.StaffUserRepository;
import com.atm.cbs.organization.domain.Till;
import com.atm.cbs.teller.service.TellerTransactionService;
import com.atm.cbs.teller.service.TillManagementService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.security.Principal;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/teller")
public class TellerTransactionController {

    private final TellerTransactionService tellerTransactionService;
    private final TillManagementService tillManagementService;
    private final StaffUserRepository staffUserRepository;

    public record CashTransactionRequest(
            @NotNull Long tillId, @NotNull Long accountId, @NotNull @Positive Long amount, String narrative) {}

    public record OpenTillRequest(@NotNull Long startingBalance) {}

    public record VaultTransferRequest(
            @NotNull Long vaultId,
            @NotNull Long tillId,
            @NotNull @Positive Long amount,
            @NotNull String direction // VAULT_TO_TILL, TILL_TO_VAULT
            ) {}

    public TellerTransactionController(
            TellerTransactionService tellerTransactionService,
            TillManagementService tillManagementService,
            StaffUserRepository staffUserRepository) {
        this.tellerTransactionService = tellerTransactionService;
        this.tillManagementService = tillManagementService;
        this.staffUserRepository = staffUserRepository;
    }

    @PostMapping("/deposit")
    @PreAuthorize("hasAnyAuthority('TELLER', 'ADMIN')")
    public ResponseEntity<ApiResponse<TellerTransactionService.TellerTransactionResult>> deposit(
            @Valid @RequestBody CashTransactionRequest req, Principal principal) {
        var res = tellerTransactionService.cashDeposit(
                req.tillId(), req.accountId(), req.amount(), req.narrative(), principal.getName());
        return ResponseEntity.ok(ApiResponse.of(res));
    }

    @PostMapping("/withdraw")
    @PreAuthorize("hasAnyAuthority('TELLER', 'ADMIN')")
    public ResponseEntity<ApiResponse<TellerTransactionService.TellerTransactionResult>> withdraw(
            @Valid @RequestBody CashTransactionRequest req, Principal principal) {
        var res = tellerTransactionService.cashWithdrawal(
                req.tillId(), req.accountId(), req.amount(), req.narrative(), principal.getName());
        return ResponseEntity.ok(ApiResponse.of(res));
    }

    @PostMapping("/tills/{id}/open")
    @PreAuthorize("hasAnyAuthority('TELLER', 'ADMIN')")
    public ResponseEntity<ApiResponse<Till>> openTill(
            @PathVariable Long id, @Valid @RequestBody OpenTillRequest req, Principal principal) {
        StaffUser user = staffUserRepository.findByUsername(principal.getName()).orElseThrow();
        Till opened = tillManagementService.openTill(id, user.getId(), req.startingBalance());
        return ResponseEntity.ok(ApiResponse.of(opened));
    }

    @PostMapping("/tills/{id}/close")
    @PreAuthorize("hasAnyAuthority('TELLER', 'ADMIN')")
    public ResponseEntity<ApiResponse<Till>> closeTill(@PathVariable Long id) {
        Till closed = tillManagementService.closeTill(id);
        return ResponseEntity.ok(ApiResponse.of(closed));
    }

    @PostMapping("/vault/transfer")
    @PreAuthorize("hasAnyAuthority('OFFICER', 'ADMIN')")
    public ResponseEntity<ApiResponse<String>> transferVaultCash(@Valid @RequestBody VaultTransferRequest req) {
        if ("VAULT_TO_TILL".equalsIgnoreCase(req.direction())) {
            tillManagementService.transferVaultToTill(req.vaultId(), req.tillId(), req.amount());
        } else {
            tillManagementService.transferTillToVault(req.tillId(), req.vaultId(), req.amount());
        }
        return ResponseEntity.ok(ApiResponse.of("Cash transfer completed"));
    }
}
