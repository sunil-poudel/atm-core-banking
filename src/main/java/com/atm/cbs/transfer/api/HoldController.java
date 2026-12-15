package com.atm.cbs.transfer.api;

import com.atm.cbs.common.api.ApiResponse;
import com.atm.cbs.transfer.domain.AmountHold;
import com.atm.cbs.transfer.domain.Lien;
import com.atm.cbs.transfer.service.HoldManagementService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.security.Principal;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/holds")
public class HoldController {

    private final HoldManagementService holdManagementService;

    public record PlaceHoldRequest(
            @NotNull Long accountId, @NotNull @Positive Long amount, @NotBlank String reason, Instant expiresAt) {}

    public record PlaceLienRequest(
            @NotNull Long accountId,
            @NotNull @Positive Long amount,
            @NotBlank String beneficiaryName,
            String legalOrderNumber,
            @NotBlank String reason) {}

    public HoldController(HoldManagementService holdManagementService) {
        this.holdManagementService = holdManagementService;
    }

    @PostMapping
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OFFICER')")
    public ResponseEntity<ApiResponse<AmountHold>> placeHold(
            @Valid @RequestBody PlaceHoldRequest req, Principal principal) {
        AmountHold hold = holdManagementService.placeHold(
                req.accountId(), req.amount(), req.reason(), req.expiresAt(), principal.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.of(hold));
    }

    @PostMapping("/{id}/release")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OFFICER')")
    public ResponseEntity<ApiResponse<AmountHold>> releaseHold(@PathVariable Long id, Principal principal) {
        AmountHold hold = holdManagementService.releaseHold(id, principal.getName());
        return ResponseEntity.ok(ApiResponse.of(hold));
    }

    @PostMapping("/liens")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'COMPLIANCE')")
    public ResponseEntity<ApiResponse<Lien>> placeLien(@Valid @RequestBody PlaceLienRequest req, Principal principal) {
        Lien lien = holdManagementService.placeLien(
                req.accountId(),
                req.amount(),
                req.beneficiaryName(),
                req.legalOrderNumber(),
                req.reason(),
                principal.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.of(lien));
    }

    @PostMapping("/liens/{id}/lift")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'COMPLIANCE')")
    public ResponseEntity<ApiResponse<Lien>> liftLien(@PathVariable Long id, Principal principal) {
        Lien lien = holdManagementService.liftLien(id, principal.getName());
        return ResponseEntity.ok(ApiResponse.of(lien));
    }
}
