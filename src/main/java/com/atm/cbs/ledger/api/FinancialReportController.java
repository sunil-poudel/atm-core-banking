package com.atm.cbs.ledger.api;

import com.atm.cbs.common.api.ApiResponse;
import com.atm.cbs.ledger.service.FinancialReportService;
import com.atm.cbs.reconciliation.domain.FinancialReports.*;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/gl/reports")
public class FinancialReportController {

    private final FinancialReportService reportService;

    public FinancialReportController(FinancialReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/trial-balance")
    @PreAuthorize("hasAnyRole('FINANCE', 'AUDITOR', 'ADMIN', 'OPERATIONS')")
    public ResponseEntity<ApiResponse<TrialBalanceReport>> getTrialBalance(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asOfDate) {
        LocalDate date = asOfDate != null ? asOfDate : LocalDate.now();
        TrialBalanceReport report = reportService.generateTrialBalance(date);
        return ResponseEntity.ok(ApiResponse.of(report));
    }

    @GetMapping("/balance-sheet")
    @PreAuthorize("hasAnyRole('FINANCE', 'AUDITOR', 'ADMIN', 'OPERATIONS')")
    public ResponseEntity<ApiResponse<BalanceSheetReport>> getBalanceSheet(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate asOfDate) {
        LocalDate date = asOfDate != null ? asOfDate : LocalDate.now();
        BalanceSheetReport report = reportService.generateBalanceSheet(date);
        return ResponseEntity.ok(ApiResponse.of(report));
    }

    @GetMapping("/profit-and-loss")
    @PreAuthorize("hasAnyRole('FINANCE', 'AUDITOR', 'ADMIN', 'OPERATIONS')")
    public ResponseEntity<ApiResponse<ProfitAndLossReport>> getProfitAndLoss(
            @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                    LocalDate from,
            @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        LocalDate fromDate = from != null ? from : LocalDate.now().withDayOfMonth(1);
        LocalDate toDate = to != null ? to : LocalDate.now();
        ProfitAndLossReport report = reportService.generateProfitAndLoss(fromDate, toDate);
        return ResponseEntity.ok(ApiResponse.of(report));
    }
}
