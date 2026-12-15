package com.atm.cbs.clearing.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

import com.atm.cbs.account.domain.Account;
import com.atm.cbs.clearing.domain.*;
import com.atm.cbs.clearing.repository.ClearingBatchRepository;
import com.atm.cbs.clearing.repository.InterbankTransferRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SimulatedClearingHouseAdapterTest {

    @Mock
    private ClearingHouseService clearingHouseService;

    @Mock
    private ClearingBatchRepository batchRepository;

    @Mock
    private InterbankTransferRepository transferRepository;

    @InjectMocks
    private SimulatedClearingHouseAdapter adapter;

    private final LocalDate businessDate = LocalDate.of(2026, 10, 24);

    @Test
    @DisplayName("Export batch converts batch and transfers to ACH format")
    void testExportBatchToAchFormat() {
        ClearingBatch batch =
                new ClearingBatch("ACH-OUT-001", ClearingCycle.NEFT_HOURLY, ClearingDirection.OUTWARD, businessDate);
        batch.setId(10L);
        batch.setTotalCount(1);
        batch.setTotalAmount(50_000L);

        Account source = new Account();
        source.setAccountNumber("001-SAV-123456-7");

        InterbankTransfer transfer = new InterbankTransfer(
                "REF-001",
                source,
                "BEN-999",
                "Beneficiary Name",
                "ROUT-456",
                50_000L,
                "USD",
                ClearingDirection.OUTWARD);

        when(batchRepository.findById(10L)).thenReturn(Optional.of(batch));
        when(transferRepository.findByClearingBatchId(10L)).thenReturn(List.of(transfer));

        SimulatedClearingHouseAdapter.AchFileExport export = adapter.exportBatchToAchFormat(10L);

        assertThat(export.batchNumber()).isEqualTo("ACH-OUT-001");
        assertThat(export.totalRecords()).isEqualTo(1);
        assertThat(export.totalAmountMinorUnits()).isEqualTo(50_000L);
        assertThat(export.records()).hasSize(1);
        assertThat(export.records().getFirst().senderAccountNumber()).isEqualTo("001-SAV-123456-7");
    }

    @Test
    @DisplayName("Simulate inward batch delegates each item to clearingHouseService")
    void testSimulateInwardBatchArrival() {
        SimulatedClearingHouseAdapter.InwardTransferSimulationItem item =
                new SimulatedClearingHouseAdapter.InwardTransferSimulationItem(
                        "IN-1", "001-SAV-99", "Bob", "ROUT-1", 25_000L, "USD");

        InterbankTransfer settled = new InterbankTransfer(
                "IN-1", null, "001-SAV-99", "Bob", "ROUT-1", 25_000L, "USD", ClearingDirection.INWARD);
        settled.setStatus(InterbankTransferStatus.SETTLED);

        when(clearingHouseService.processInwardTransfer(
                        "IN-1", "001-SAV-99", "Bob", "ROUT-1", 25_000L, "USD", businessDate))
                .thenReturn(settled);

        List<InterbankTransfer> results = adapter.simulateInwardBatchArrival(List.of(item), businessDate);

        assertThat(results).hasSize(1);
        assertThat(results.getFirst().getStatus()).isEqualTo(InterbankTransferStatus.SETTLED);
    }
}
