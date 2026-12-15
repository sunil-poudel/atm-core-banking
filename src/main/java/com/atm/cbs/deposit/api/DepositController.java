package com.atm.cbs.deposit.api;

import com.atm.cbs.common.api.ApiResponse;
import com.atm.cbs.deposit.domain.FixedDeposit;
import com.atm.cbs.deposit.domain.MaturityInstruction;
import com.atm.cbs.deposit.domain.RecurringDeposit;
import com.atm.cbs.deposit.service.FixedDepositService;
import com.atm.cbs.deposit.service.RecurringDepositService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/deposits")
public class DepositController {

    private final FixedDepositService fdService;
    private final RecurringDepositService rdService;

    public record BookFdRequest(
            @NotNull Long fdAccountId,
            @NotNull Long fundingAccountId,
            @NotNull @Positive Long principalAmount,
            @Positive int tenureMonths,
            int tenureDays,
            @NotNull BigDecimal annualInterestRate,
            MaturityInstruction maturityInstruction,
            Long payoutAccountId,
            LocalDate bookingDate) {}

    public record LiquidateFdRequest(String reason, LocalDate liquidationDate) {}

    public record BookRdRequest(
            @NotNull Long rdAccountId,
            @NotNull Long fundingAccountId,
            @NotNull @Positive Long monthlyInstalmentAmount,
            @Positive int tenureMonths,
            @NotNull BigDecimal annualInterestRate,
            int instalmentDayOfMonth,
            LocalDate bookingDate) {}

    public DepositController(FixedDepositService fdService, RecurringDepositService rdService) {
        this.fdService = fdService;
        this.rdService = rdService;
    }

    @PostMapping("/fixed")
    @PreAuthorize("hasAnyAuthority('OFFICER', 'ADMIN', 'TELLER')")
    public ResponseEntity<ApiResponse<FixedDeposit>> bookFixedDeposit(@Valid @RequestBody BookFdRequest req) {
        LocalDate date = req.bookingDate() != null ? req.bookingDate() : LocalDate.now();
        FixedDeposit fd = fdService.bookFixedDeposit(
                req.fdAccountId(),
                req.fundingAccountId(),
                req.principalAmount(),
                req.tenureMonths(),
                req.tenureDays(),
                req.annualInterestRate(),
                req.maturityInstruction(),
                req.payoutAccountId(),
                date);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.of(fd));
    }

    @PostMapping("/fixed/{id}/liquidate")
    @PreAuthorize("hasAnyAuthority('OFFICER', 'ADMIN')")
    public ResponseEntity<ApiResponse<FixedDeposit>> liquidateFixedDeposit(
            @PathVariable Long id, @RequestBody(required = false) LiquidateFdRequest req) {
        LocalDate date = (req != null && req.liquidationDate() != null) ? req.liquidationDate() : LocalDate.now();
        String reason = (req != null && req.reason() != null) ? req.reason() : "Customer requested liquidation";
        FixedDeposit liquidated = fdService.liquidatePremature(id, date, reason);
        return ResponseEntity.ok(ApiResponse.of(liquidated));
    }

    @PostMapping("/recurring")
    @PreAuthorize("hasAnyAuthority('OFFICER', 'ADMIN', 'TELLER')")
    public ResponseEntity<ApiResponse<RecurringDeposit>> bookRecurringDeposit(@Valid @RequestBody BookRdRequest req) {
        LocalDate date = req.bookingDate() != null ? req.bookingDate() : LocalDate.now();
        RecurringDeposit rd = rdService.bookRecurringDeposit(
                req.rdAccountId(),
                req.fundingAccountId(),
                req.monthlyInstalmentAmount(),
                req.tenureMonths(),
                req.annualInterestRate(),
                req.instalmentDayOfMonth() > 0 ? req.instalmentDayOfMonth() : 1,
                date);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.of(rd));
    }

    @PostMapping("/recurring/{id}/instalments/{num}/pay")
    @PreAuthorize("hasAnyAuthority('OFFICER', 'ADMIN', 'TELLER')")
    public ResponseEntity<ApiResponse<String>> payInstalment(
            @PathVariable Long id,
            @PathVariable int num,
            @RequestParam(name = "paidDate", required = false) LocalDate paidDate) {
        LocalDate date = paidDate != null ? paidDate : LocalDate.now();
        rdService.payInstalment(id, num, date);
        return ResponseEntity.ok(ApiResponse.of("Instalment paid successfully"));
    }
}
