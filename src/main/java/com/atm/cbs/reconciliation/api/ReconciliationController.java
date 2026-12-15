package com.atm.cbs.reconciliation.api;

import com.atm.cbs.common.api.ApiResponse;
import com.atm.cbs.reconciliation.domain.ReconDiscrepancy;
import com.atm.cbs.reconciliation.domain.ReconType;
import com.atm.cbs.reconciliation.domain.ReconciliationRun;
import com.atm.cbs.reconciliation.service.ReconciliationService;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/reconciliation")
public class ReconciliationController {

    private final ReconciliationService reconciliationService;

    public ReconciliationController(ReconciliationService reconciliationService) {
        this.reconciliationService = reconciliationService;
    }

    public record TriggerReconRequest(
            ReconType reconType, @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate businessDate) {}

    public record ResolveDiscrepancyRequest(String notes) {}

    @PostMapping("/trigger")
    @PreAuthorize("hasAnyRole('FINANCE', 'AUDITOR', 'ADMIN', 'OPERATIONS')")
    public ResponseEntity<ApiResponse<ReconciliationRun>> triggerReconciliation(
            @RequestBody(required = false) TriggerReconRequest request) {
        ReconType type =
                (request != null && request.reconType() != null) ? request.reconType() : ReconType.SUBLEDGER_TO_GL;
        LocalDate date = (request != null && request.businessDate() != null) ? request.businessDate() : LocalDate.now();

        ReconciliationRun run = (type == ReconType.CASH_TILL_TO_GL)
                ? reconciliationService.reconcileCashTillToGl(date)
                : reconciliationService.reconcileSubledgerToGl(date);

        return ResponseEntity.ok(ApiResponse.of(run));
    }

    @GetMapping("/runs")
    @PreAuthorize("hasAnyRole('FINANCE', 'AUDITOR', 'ADMIN', 'OPERATIONS')")
    public ResponseEntity<ApiResponse<List<ReconciliationRun>>> getRuns(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate businessDate,
            @RequestParam(required = false) ReconType reconType) {
        List<ReconciliationRun> runs = reconciliationService.getRuns(businessDate, reconType);
        return ResponseEntity.ok(ApiResponse.of(runs));
    }

    @GetMapping("/runs/{runId}/discrepancies")
    @PreAuthorize("hasAnyRole('FINANCE', 'AUDITOR', 'ADMIN', 'OPERATIONS')")
    public ResponseEntity<ApiResponse<List<ReconDiscrepancy>>> getDiscrepanciesForRun(@PathVariable Long runId) {
        List<ReconDiscrepancy> discrepancies = reconciliationService.getDiscrepanciesForRun(runId);
        return ResponseEntity.ok(ApiResponse.of(discrepancies));
    }

    @GetMapping("/discrepancies/unresolved")
    @PreAuthorize("hasAnyRole('FINANCE', 'AUDITOR', 'ADMIN', 'OPERATIONS')")
    public ResponseEntity<ApiResponse<List<ReconDiscrepancy>>> getUnresolvedDiscrepancies() {
        List<ReconDiscrepancy> discrepancies = reconciliationService.getUnresolvedDiscrepancies();
        return ResponseEntity.ok(ApiResponse.of(discrepancies));
    }

    @PostMapping("/discrepancies/{discrepancyId}/resolve")
    @PreAuthorize("hasAnyRole('FINANCE', 'ADMIN')")
    public ResponseEntity<ApiResponse<ReconDiscrepancy>> resolveDiscrepancy(
            @PathVariable Long discrepancyId, @RequestBody(required = false) ResolveDiscrepancyRequest request) {
        String notes = (request != null) ? request.notes() : "Resolved by user";
        ReconDiscrepancy resolved = reconciliationService.resolveDiscrepancy(discrepancyId, notes);
        return ResponseEntity.ok(ApiResponse.of(resolved));
    }
}
