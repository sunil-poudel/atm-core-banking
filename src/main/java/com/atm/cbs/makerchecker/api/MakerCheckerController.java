package com.atm.cbs.makerchecker.api;

import com.atm.cbs.common.api.ApiResponse;
import com.atm.cbs.identity.domain.StaffUser;
import com.atm.cbs.identity.repository.StaffUserRepository;
import com.atm.cbs.makerchecker.domain.MakerCheckerRequest;
import com.atm.cbs.makerchecker.service.MakerCheckerService;
import java.security.Principal;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/approvals")
public class MakerCheckerController {

    private final MakerCheckerService makerCheckerService;
    private final StaffUserRepository staffUserRepository;

    public record ResolutionRequest(String comment) {}

    public MakerCheckerController(MakerCheckerService makerCheckerService, StaffUserRepository staffUserRepository) {
        this.makerCheckerService = makerCheckerService;
        this.staffUserRepository = staffUserRepository;
    }

    @GetMapping("/pending")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OFFICER', 'COMPLIANCE')")
    public ResponseEntity<ApiResponse<List<MakerCheckerRequest>>> listPending(
            @RequestParam(name = "branchId", required = false) Long branchId) {
        return ResponseEntity.ok(ApiResponse.of(makerCheckerService.listPendingRequests(branchId)));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OFFICER', 'COMPLIANCE')")
    public ResponseEntity<ApiResponse<MakerCheckerRequest>> approve(
            @PathVariable Long id, @RequestBody(required = false) ResolutionRequest req, Principal principal) {
        StaffUser checker =
                staffUserRepository.findByUsername(principal.getName()).orElseThrow();
        String comment = req != null ? req.comment() : "Approved";
        MakerCheckerRequest approved = makerCheckerService.approveRequest(id, checker, comment);
        return ResponseEntity.ok(ApiResponse.of(approved));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OFFICER', 'COMPLIANCE')")
    public ResponseEntity<ApiResponse<MakerCheckerRequest>> reject(
            @PathVariable Long id, @RequestBody(required = false) ResolutionRequest req, Principal principal) {
        StaffUser checker =
                staffUserRepository.findByUsername(principal.getName()).orElseThrow();
        String comment = req != null ? req.comment() : "Rejected";
        MakerCheckerRequest rejected = makerCheckerService.rejectRequest(id, checker, comment);
        return ResponseEntity.ok(ApiResponse.of(rejected));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyAuthority('ADMIN', 'OFFICER', 'TELLER')")
    public ResponseEntity<ApiResponse<MakerCheckerRequest>> cancel(@PathVariable Long id, Principal principal) {
        StaffUser maker =
                staffUserRepository.findByUsername(principal.getName()).orElseThrow();
        MakerCheckerRequest cancelled = makerCheckerService.cancelRequest(id, maker.getId());
        return ResponseEntity.ok(ApiResponse.of(cancelled));
    }
}
