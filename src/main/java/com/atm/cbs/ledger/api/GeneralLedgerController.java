package com.atm.cbs.ledger.api;

import com.atm.cbs.common.api.ApiResponse;
import com.atm.cbs.ledger.domain.GlAccount;
import com.atm.cbs.ledger.domain.GlCategory;
import com.atm.cbs.ledger.service.ChartOfAccountsService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/gl/accounts")
public class GeneralLedgerController {

    private final ChartOfAccountsService chartOfAccountsService;

    public GeneralLedgerController(ChartOfAccountsService chartOfAccountsService) {
        this.chartOfAccountsService = chartOfAccountsService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('FINANCE', 'AUDITOR', 'ADMIN', 'OPERATIONS')")
    public ResponseEntity<ApiResponse<List<GlAccount>>> getAllAccounts(
            @RequestParam(required = false) GlCategory category) {
        List<GlAccount> accounts = category != null
                ? chartOfAccountsService.getAccountsByCategory(category)
                : chartOfAccountsService.getAllAccounts();
        return ResponseEntity.ok(ApiResponse.of(accounts));
    }

    @GetMapping("/{glCode}")
    @PreAuthorize("hasAnyRole('FINANCE', 'AUDITOR', 'ADMIN', 'OPERATIONS')")
    public ResponseEntity<ApiResponse<GlAccount>> getAccountByCode(@PathVariable String glCode) {
        GlAccount account = chartOfAccountsService.getAccountByGlCode(glCode);
        return ResponseEntity.ok(ApiResponse.of(account));
    }
}
