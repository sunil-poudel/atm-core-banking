package com.atm.cbs.clearing.service;

import com.atm.cbs.clearing.domain.ClearingBatch;
import com.atm.cbs.clearing.domain.InterbankTransfer;
import com.atm.cbs.clearing.repository.ClearingBatchRepository;
import com.atm.cbs.clearing.repository.InterbankTransferRepository;
import com.atm.cbs.common.exception.ResourceNotFoundException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SimulatedClearingHouseAdapter {

    public record AchFileExport(
            String batchNumber,
            String cycle,
            LocalDate businessDate,
            int totalRecords,
            long totalAmountMinorUnits,
            List<AchRecord> records) {}

    public record AchRecord(
            String transferReference,
            String senderAccountNumber,
            String beneficiaryAccountNumber,
            String beneficiaryName,
            String routingNumber,
            long amountMinorUnits) {}

    public record InwardTransferSimulationItem(
            String transferReference,
            String destinationAccountNumber,
            String beneficiaryName,
            String sendingBankRouting,
            long amountMinorUnits,
            String currency) {}

    private final ClearingHouseService clearingHouseService;
    private final ClearingBatchRepository batchRepository;
    private final InterbankTransferRepository transferRepository;

    public SimulatedClearingHouseAdapter(
            ClearingHouseService clearingHouseService,
            ClearingBatchRepository batchRepository,
            InterbankTransferRepository transferRepository) {
        this.clearingHouseService = clearingHouseService;
        this.batchRepository = batchRepository;
        this.transferRepository = transferRepository;
    }

    @Transactional(readOnly = true)
    public AchFileExport exportBatchToAchFormat(Long batchId) {
        ClearingBatch batch = batchRepository
                .findById(batchId)
                .orElseThrow(() -> new ResourceNotFoundException("ClearingBatch", batchId));

        List<InterbankTransfer> transfers = transferRepository.findByClearingBatchId(batchId);
        List<AchRecord> records = new ArrayList<>();

        for (InterbankTransfer t : transfers) {
            String senderAcc =
                    t.getSourceAccount() != null ? t.getSourceAccount().getAccountNumber() : "UNKNOWN";
            records.add(new AchRecord(
                    t.getTransferReference(),
                    senderAcc,
                    t.getBeneficiaryAccountNumber(),
                    t.getBeneficiaryName(),
                    t.getBeneficiaryBankRouting(),
                    t.getAmount()));
        }

        return new AchFileExport(
                batch.getBatchNumber(),
                batch.getClearingCycle().name(),
                batch.getBusinessDate(),
                batch.getTotalCount(),
                batch.getTotalAmount(),
                records);
    }

    @Transactional
    public List<InterbankTransfer> simulateInwardBatchArrival(
            List<InwardTransferSimulationItem> items, LocalDate businessDate) {
        List<InterbankTransfer> results = new ArrayList<>();
        for (InwardTransferSimulationItem item : items) {
            InterbankTransfer transfer = clearingHouseService.processInwardTransfer(
                    item.transferReference(),
                    item.destinationAccountNumber(),
                    item.beneficiaryName(),
                    item.sendingBankRouting(),
                    item.amountMinorUnits(),
                    item.currency(),
                    businessDate);
            results.add(transfer);
        }
        return results;
    }

    @Transactional
    public ClearingBatch simulateSettlementConfirmation(Long batchId, LocalDate businessDate) {
        return clearingHouseService.settleOutwardBatch(batchId, businessDate);
    }

    @Transactional
    public InterbankTransfer simulateReturnRejection(Long transferId, String reasonCode, LocalDate businessDate) {
        return clearingHouseService.returnOutwardTransfer(transferId, reasonCode, businessDate);
    }
}
