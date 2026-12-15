package com.atm.cbs.compliance.api;

import com.atm.cbs.compliance.domain.AlertStatus;
import com.atm.cbs.compliance.domain.AmlAlert;
import com.atm.cbs.compliance.domain.AmlCase;
import com.atm.cbs.compliance.domain.CaseStatus;
import com.atm.cbs.compliance.domain.CtrRecord;
import com.atm.cbs.compliance.repository.AmlAlertRepository;
import com.atm.cbs.compliance.repository.AmlCaseRepository;
import com.atm.cbs.compliance.repository.CtrRecordRepository;
import com.atm.cbs.compliance.service.SanctionsScreeningService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/compliance")
public class AmlComplianceController {

    private final SanctionsScreeningService sanctionsScreeningService;
    private final AmlAlertRepository alertRepository;
    private final AmlCaseRepository caseRepository;
    private final CtrRecordRepository ctrRecordRepository;

    public record ScreenNameRequest(String name) {}

    public AmlComplianceController(
            SanctionsScreeningService sanctionsScreeningService,
            AmlAlertRepository alertRepository,
            AmlCaseRepository caseRepository,
            CtrRecordRepository ctrRecordRepository) {
        this.sanctionsScreeningService = sanctionsScreeningService;
        this.alertRepository = alertRepository;
        this.caseRepository = caseRepository;
        this.ctrRecordRepository = ctrRecordRepository;
    }

    @PostMapping("/screen")
    public ResponseEntity<SanctionsScreeningService.ScreeningResult> screenName(
            @RequestBody ScreenNameRequest request) {
        return ResponseEntity.ok(sanctionsScreeningService.screenCustomer(request.name()));
    }

    @GetMapping("/alerts")
    public ResponseEntity<List<AmlAlert>> listAlerts(@RequestParam(required = false) AlertStatus status) {
        if (status != null) {
            return ResponseEntity.ok(alertRepository.findByStatus(status));
        }
        return ResponseEntity.ok(alertRepository.findAll());
    }

    @GetMapping("/cases")
    public ResponseEntity<List<AmlCase>> listCases(@RequestParam(required = false) CaseStatus status) {
        if (status != null) {
            return ResponseEntity.ok(caseRepository.findByStatus(status));
        }
        return ResponseEntity.ok(caseRepository.findAll());
    }

    @GetMapping("/ctrs")
    public ResponseEntity<List<CtrRecord>> listCtrRecords() {
        return ResponseEntity.ok(ctrRecordRepository.findAll());
    }
}
