package com.atm.cbs.transfer.api;

import com.atm.cbs.common.api.ApiResponse;
import com.atm.cbs.transfer.service.TransferService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.security.Principal;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/transfers")
public class TransferController {

    private final TransferService transferService;

    public record InternalTransferRequest(
            @NotNull Long sourceAccountId,
            @NotNull Long destinationAccountId,
            @NotNull @Positive Long amount,
            String narrative,
            String channel) {}

    public TransferController(TransferService transferService) {
        this.transferService = transferService;
    }

    @PostMapping("/internal")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<TransferService.TransferResult>> internalTransfer(
            @Valid @RequestBody InternalTransferRequest req, Principal principal) {
        String channel = (req.channel() != null) ? req.channel() : "INTERNET_BANKING";
        var res = transferService.internalTransfer(
                req.sourceAccountId(),
                req.destinationAccountId(),
                req.amount(),
                req.narrative(),
                channel,
                principal.getName());
        return ResponseEntity.ok(ApiResponse.of(res));
    }
}
