package com.atm.cbs.batch.api;

import com.atm.cbs.batch.domain.EodBatchRun;
import com.atm.cbs.batch.domain.EodStepExecution;
import com.atm.cbs.batch.repository.EodBatchRunRepository;
import com.atm.cbs.batch.repository.EodStepExecutionRepository;
import com.atm.cbs.batch.service.EodOrchestratorService;
import com.atm.cbs.common.exception.ResourceNotFoundException;
import com.atm.cbs.common.time.BusinessDateProvider;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/batch/eod")
public class EodMonitorController {

    private final EodOrchestratorService orchestratorService;
    private final EodBatchRunRepository batchRunRepository;
    private final EodStepExecutionRepository stepExecutionRepository;
    private final BusinessDateProvider businessDateProvider;

    public record StartEodRequest(LocalDate businessDate, String triggeredBy) {}

    public record BatchRunStatusResponse(EodBatchRun batchRun, List<EodStepExecution> steps) {}

    public EodMonitorController(
            EodOrchestratorService orchestratorService,
            EodBatchRunRepository batchRunRepository,
            EodStepExecutionRepository stepExecutionRepository,
            BusinessDateProvider businessDateProvider) {
        this.orchestratorService = orchestratorService;
        this.batchRunRepository = batchRunRepository;
        this.stepExecutionRepository = stepExecutionRepository;
        this.businessDateProvider = businessDateProvider;
    }

    @PostMapping("/start")
    public ResponseEntity<BatchRunStatusResponse> startEod(@RequestBody(required = false) StartEodRequest request) {
        LocalDate date = (request != null && request.businessDate() != null)
                ? request.businessDate()
                : businessDateProvider.getBusinessDate();
        String triggeredBy = (request != null && request.triggeredBy() != null) ? request.triggeredBy() : "OPERATOR";

        EodBatchRun run = orchestratorService.startOrResumeBatchRun(date, triggeredBy);
        List<EodStepExecution> steps = stepExecutionRepository.findByBatchRunIdOrderByStepSequenceAsc(run.getId());
        return ResponseEntity.ok(new BatchRunStatusResponse(run, steps));
    }

    @GetMapping("/runs/{id}")
    public ResponseEntity<BatchRunStatusResponse> getRunStatus(@PathVariable Long id) {
        EodBatchRun run =
                batchRunRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("EodBatchRun", id));
        List<EodStepExecution> steps = stepExecutionRepository.findByBatchRunIdOrderByStepSequenceAsc(id);
        return ResponseEntity.ok(new BatchRunStatusResponse(run, steps));
    }

    @PostMapping("/runs/{id}/resume")
    public ResponseEntity<BatchRunStatusResponse> resumeRun(@PathVariable Long id) {
        EodBatchRun run =
                batchRunRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("EodBatchRun", id));
        EodBatchRun updatedRun = orchestratorService.startOrResumeBatchRun(run.getBusinessDate(), run.getTriggeredBy());
        List<EodStepExecution> steps =
                stepExecutionRepository.findByBatchRunIdOrderByStepSequenceAsc(updatedRun.getId());
        return ResponseEntity.ok(new BatchRunStatusResponse(updatedRun, steps));
    }
}
