package com.atm.cbs.cheque.api;

import com.atm.cbs.cheque.domain.ChequeBook;
import com.atm.cbs.cheque.domain.ChequeLeaf;
import com.atm.cbs.cheque.service.ChequeClearingService;
import com.atm.cbs.cheque.service.ChequeIssueService;
import com.atm.cbs.cheque.service.ChequeStopService;
import com.atm.cbs.common.api.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.security.Principal;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/cheques")
public class ChequeController {

    private final ChequeIssueService issueService;
    private final ChequeStopService stopService;
    private final ChequeClearingService clearingService;

    public record IssueBookRequest(@NotNull Long accountId, @Positive int leafCount, LocalDate issuedDate) {}

    public record StopChequeRequest(@NotNull Long accountId, @NotNull Long leafNumber, @NotBlank String reason) {}

    public record ClearChequeRequest(
            @NotNull Long accountId,
            @NotNull Long leafNumber,
            @NotNull @Positive Long amount,
            LocalDate clearingDate) {}

    public ChequeController(
            ChequeIssueService issueService, ChequeStopService stopService, ChequeClearingService clearingService) {
        this.issueService = issueService;
        this.stopService = stopService;
        this.clearingService = clearingService;
    }

    @PostMapping("/books")
    @PreAuthorize("hasAnyAuthority('OFFICER', 'ADMIN', 'TELLER')")
    public ResponseEntity<ApiResponse<ChequeBook>> issueBook(@Valid @RequestBody IssueBookRequest req) {
        LocalDate date = req.issuedDate() != null ? req.issuedDate() : LocalDate.now();
        ChequeBook book = issueService.issueChequeBook(req.accountId(), req.leafCount(), date);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.of(book));
    }

    @PostMapping("/stop")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<ChequeLeaf>> stopCheque(
            @Valid @RequestBody StopChequeRequest req, Principal principal) {
        ChequeLeaf stopped =
                stopService.stopCheque(req.accountId(), req.leafNumber(), req.reason(), principal.getName());
        return ResponseEntity.ok(ApiResponse.of(stopped));
    }

    @PostMapping("/clear")
    @PreAuthorize("hasAnyAuthority('OFFICER', 'ADMIN')")
    public ResponseEntity<ApiResponse<ChequeClearingService.ChequeClearingResult>> clearCheque(
            @Valid @RequestBody ClearChequeRequest req) {
        LocalDate date = req.clearingDate() != null ? req.clearingDate() : LocalDate.now();
        var result = clearingService.clearInwardCheque(req.accountId(), req.leafNumber(), req.amount(), date);
        return ResponseEntity.ok(ApiResponse.of(result));
    }
}
