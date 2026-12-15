package com.atm.cbs.charges.api;

import com.atm.cbs.charges.domain.FeeSchedule;
import com.atm.cbs.charges.domain.FeeWaiverRequest;
import com.atm.cbs.charges.repository.FeeScheduleRepository;
import com.atm.cbs.charges.service.FeeWaiverService;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/charges")
public class FeeController {

    private final FeeScheduleRepository feeScheduleRepository;
    private final FeeWaiverService feeWaiverService;

    public record SubmitWaiverRequest(
            Long feeScheduleId, Long accountId, Long waivedAmount, String reason, Long makerUserId) {}

    public record ApproveWaiverRequest(Long checkerUserId, LocalDate businessDate) {}

    public record RejectWaiverRequest(Long checkerUserId, String reason) {}

    public FeeController(FeeScheduleRepository feeScheduleRepository, FeeWaiverService feeWaiverService) {
        this.feeScheduleRepository = feeScheduleRepository;
        this.feeWaiverService = feeWaiverService;
    }

    @GetMapping("/schedules")
    public ResponseEntity<List<FeeSchedule>> listFeeSchedules() {
        return ResponseEntity.ok(feeScheduleRepository.findAll());
    }

    @PostMapping("/waivers")
    public ResponseEntity<FeeWaiverRequest> submitWaiver(@RequestBody SubmitWaiverRequest request) {
        FeeWaiverRequest created = feeWaiverService.submitWaiverRequest(
                request.feeScheduleId(),
                request.accountId(),
                request.waivedAmount(),
                request.reason(),
                request.makerUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/waivers/{id}/approve")
    public ResponseEntity<FeeWaiverRequest> approveWaiver(
            @PathVariable Long id, @RequestBody ApproveWaiverRequest request) {
        LocalDate date = request.businessDate() != null ? request.businessDate() : LocalDate.now();
        FeeWaiverRequest approved = feeWaiverService.approveWaiverRequest(id, request.checkerUserId(), date);
        return ResponseEntity.ok(approved);
    }

    @PostMapping("/waivers/{id}/reject")
    public ResponseEntity<FeeWaiverRequest> rejectWaiver(
            @PathVariable Long id, @RequestBody RejectWaiverRequest request) {
        FeeWaiverRequest rejected = feeWaiverService.rejectWaiverRequest(id, request.checkerUserId(), request.reason());
        return ResponseEntity.ok(rejected);
    }
}
