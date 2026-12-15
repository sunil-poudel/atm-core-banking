package com.atm.cbs.clearing.api;

import com.atm.cbs.clearing.domain.ClearingBatch;
import com.atm.cbs.clearing.domain.ClearingCycle;
import com.atm.cbs.clearing.domain.InterbankTransfer;
import com.atm.cbs.clearing.repository.ClearingBatchRepository;
import com.atm.cbs.clearing.repository.InterbankTransferRepository;
import com.atm.cbs.clearing.service.ClearingHouseService;
import com.atm.cbs.clearing.service.SimulatedClearingHouseAdapter;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/clearing")
public class ClearingController {

    private final ClearingHouseService clearingHouseService;
    private final SimulatedClearingHouseAdapter simulatedAdapter;
    private final ClearingBatchRepository batchRepository;
    private final InterbankTransferRepository transferRepository;

    public record OutwardTransferRequest(
            Long sourceAccountId,
            String beneficiaryAccountNumber,
            String beneficiaryName,
            String beneficiaryBankRouting,
            Long amount,
            String currency,
            LocalDate businessDate) {}

    public record CreateBatchRequest(ClearingCycle cycle, LocalDate businessDate) {}

    public record SettleBatchRequest(LocalDate businessDate) {}

    public record ReturnTransferRequest(String reasonCode, LocalDate businessDate) {}

    public ClearingController(
            ClearingHouseService clearingHouseService,
            SimulatedClearingHouseAdapter simulatedAdapter,
            ClearingBatchRepository batchRepository,
            InterbankTransferRepository transferRepository) {
        this.clearingHouseService = clearingHouseService;
        this.simulatedAdapter = simulatedAdapter;
        this.batchRepository = batchRepository;
        this.transferRepository = transferRepository;
    }

    @PostMapping("/transfers/outward")
    public ResponseEntity<InterbankTransfer> initiateOutwardTransfer(@RequestBody OutwardTransferRequest request) {
        LocalDate date = request.businessDate() != null ? request.businessDate() : LocalDate.now();
        InterbankTransfer transfer = clearingHouseService.initiateOutwardTransfer(
                request.sourceAccountId(),
                request.beneficiaryAccountNumber(),
                request.beneficiaryName(),
                request.beneficiaryBankRouting(),
                request.amount(),
                request.currency(),
                date);
        return ResponseEntity.status(HttpStatus.CREATED).body(transfer);
    }

    @PostMapping("/batches/outward")
    public ResponseEntity<ClearingBatch> createOutwardBatch(@RequestBody CreateBatchRequest request) {
        LocalDate date = request.businessDate() != null ? request.businessDate() : LocalDate.now();
        ClearingCycle cycle = request.cycle() != null ? request.cycle() : ClearingCycle.NEFT_HOURLY;
        ClearingBatch batch = clearingHouseService.createOutwardClearingBatch(cycle, date);
        return ResponseEntity.status(HttpStatus.CREATED).body(batch);
    }

    @PostMapping("/batches/{id}/settle")
    public ResponseEntity<ClearingBatch> settleBatch(
            @PathVariable Long id, @RequestBody(required = false) SettleBatchRequest request) {
        LocalDate date = (request != null && request.businessDate() != null) ? request.businessDate() : LocalDate.now();
        ClearingBatch settled = clearingHouseService.settleOutwardBatch(id, date);
        return ResponseEntity.ok(settled);
    }

    @PostMapping("/transfers/{id}/return")
    public ResponseEntity<InterbankTransfer> returnTransfer(
            @PathVariable Long id, @RequestBody ReturnTransferRequest request) {
        LocalDate date = request.businessDate() != null ? request.businessDate() : LocalDate.now();
        InterbankTransfer returned = clearingHouseService.returnOutwardTransfer(id, request.reasonCode(), date);
        return ResponseEntity.ok(returned);
    }

    @GetMapping("/batches/{id}/export")
    public ResponseEntity<SimulatedClearingHouseAdapter.AchFileExport> exportBatch(@PathVariable Long id) {
        return ResponseEntity.ok(simulatedAdapter.exportBatchToAchFormat(id));
    }
}
