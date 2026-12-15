package com.atm.cbs.si.service;

import com.atm.cbs.si.domain.SiExecutionLog;
import com.atm.cbs.si.domain.SiExecutionStatus;
import com.atm.cbs.si.domain.SiStatus;
import com.atm.cbs.si.domain.StandingInstruction;
import com.atm.cbs.si.repository.SiExecutionLogRepository;
import com.atm.cbs.si.repository.StandingInstructionRepository;
import com.atm.cbs.transfer.service.TransferService;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SiExecutionService {

    private final StandingInstructionRepository siRepository;
    private final SiExecutionLogRepository logRepository;
    private final TransferService transferService;

    public SiExecutionService(
            StandingInstructionRepository siRepository,
            SiExecutionLogRepository logRepository,
            TransferService transferService) {
        this.siRepository = siRepository;
        this.logRepository = logRepository;
        this.transferService = transferService;
    }

    @Transactional
    public int executeDueInstructions(LocalDate businessDate) {
        List<StandingInstruction> dueInstructions =
                siRepository.findByNextExecutionDateLessThanEqualAndStatus(businessDate, SiStatus.ACTIVE);

        int count = 0;
        for (StandingInstruction si : dueInstructions) {
            try {
                var result = transferService.internalTransfer(
                        si.getSourceAccount().getId(),
                        si.getDestinationAccount().getId(),
                        si.getTransferAmount(),
                        si.getNarrative(),
                        "SI",
                        "SYSTEM");

                si.setConsecutiveFailures(0);
                LocalDate next = si.getFrequency().nextDate(si.getNextExecutionDate());
                if (si.getEndDate() != null && next.isAfter(si.getEndDate())) {
                    si.setStatus(SiStatus.EXPIRED);
                } else {
                    si.setNextExecutionDate(next);
                }

                logRepository.save(
                        new SiExecutionLog(si, businessDate, SiExecutionStatus.SUCCESS, null, result.transactionId()));
            } catch (Exception e) {
                int failures = si.getConsecutiveFailures() + 1;
                si.setConsecutiveFailures(failures);
                if (failures >= si.getMaxFailureRetries()) {
                    si.setStatus(SiStatus.SUSPENDED);
                }

                logRepository.save(new SiExecutionLog(
                        si, businessDate, SiExecutionStatus.FAILED_INSUFFICIENT_FUNDS, e.getMessage(), null));
            }

            siRepository.save(si);
            count++;
        }

        return count;
    }
}
