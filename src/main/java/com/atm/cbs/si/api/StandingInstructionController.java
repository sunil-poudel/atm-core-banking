package com.atm.cbs.si.api;

import com.atm.cbs.common.api.ApiResponse;
import com.atm.cbs.si.domain.SiFrequency;
import com.atm.cbs.si.domain.StandingInstruction;
import com.atm.cbs.si.service.StandingInstructionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/standing-instructions")
public class StandingInstructionController {

    private final StandingInstructionService siService;

    public record CreateSiRequest(
            @NotNull Long sourceAccountId,
            @NotNull Long destinationAccountId,
            @NotNull @Positive Long transferAmount,
            @NotNull SiFrequency frequency,
            @NotNull LocalDate startDate,
            LocalDate endDate,
            @NotBlank String narrative) {}

    public StandingInstructionController(StandingInstructionService siService) {
        this.siService = siService;
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<StandingInstruction>> createInstruction(
            @Valid @RequestBody CreateSiRequest req, Principal principal) {
        StandingInstruction si = siService.createInstruction(
                req.sourceAccountId(),
                req.destinationAccountId(),
                req.transferAmount(),
                req.frequency(),
                req.startDate(),
                req.endDate(),
                req.narrative(),
                principal.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.of(si));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<StandingInstruction>> cancelInstruction(
            @PathVariable Long id, Principal principal) {
        StandingInstruction si = siService.cancelInstruction(id, principal.getName());
        return ResponseEntity.ok(ApiResponse.of(si));
    }

    @GetMapping("/accounts/{accountId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<List<StandingInstruction>>> getByAccount(@PathVariable Long accountId) {
        return ResponseEntity.ok(ApiResponse.of(siService.getInstructionsForAccount(accountId)));
    }
}
