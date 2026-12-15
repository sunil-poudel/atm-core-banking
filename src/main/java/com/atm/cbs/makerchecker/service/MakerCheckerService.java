package com.atm.cbs.makerchecker.service;

import com.atm.cbs.common.exception.MakerCannotBeCheckerException;
import com.atm.cbs.common.exception.ResourceNotFoundException;
import com.atm.cbs.identity.domain.StaffUser;
import com.atm.cbs.makerchecker.domain.ApprovalStatus;
import com.atm.cbs.makerchecker.domain.MakerCheckerRequest;
import com.atm.cbs.makerchecker.domain.RequestType;
import com.atm.cbs.makerchecker.repository.MakerCheckerRequestRepository;
import com.atm.cbs.organization.domain.Branch;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MakerCheckerService {

    private final MakerCheckerRequestRepository requestRepository;

    public MakerCheckerService(MakerCheckerRequestRepository requestRepository) {
        this.requestRepository = requestRepository;
    }

    @Transactional
    public MakerCheckerRequest createRequest(
            RequestType requestType,
            String entityType,
            String entityId,
            String payload,
            StaffUser makerUser,
            Branch branch,
            String makerComment) {
        MakerCheckerRequest request =
                new MakerCheckerRequest(requestType, entityType, entityId, payload, makerUser, branch, makerComment);
        return requestRepository.save(request);
    }

    @Transactional
    public MakerCheckerRequest approveRequest(Long requestId, StaffUser checkerUser, String checkerComment) {
        MakerCheckerRequest request = getRequest(requestId);

        if (request.getMakerUser().getId().equals(checkerUser.getId())) {
            throw new MakerCannotBeCheckerException(checkerUser.getId(), requestId);
        }

        request.setCheckerUser(checkerUser);
        request.setCheckerComment(checkerComment);
        request.setStatus(ApprovalStatus.APPROVED);
        request.setResolvedAt(Instant.now());
        return requestRepository.save(request);
    }

    @Transactional
    public MakerCheckerRequest rejectRequest(Long requestId, StaffUser checkerUser, String checkerComment) {
        MakerCheckerRequest request = getRequest(requestId);

        request.setCheckerUser(checkerUser);
        request.setCheckerComment(checkerComment);
        request.setStatus(ApprovalStatus.REJECTED);
        request.setResolvedAt(Instant.now());
        return requestRepository.save(request);
    }

    @Transactional
    public MakerCheckerRequest cancelRequest(Long requestId, Long makerUserId) {
        MakerCheckerRequest request = getRequest(requestId);
        request.setStatus(ApprovalStatus.CANCELLED);
        request.setResolvedAt(Instant.now());
        return requestRepository.save(request);
    }

    public List<MakerCheckerRequest> listPendingRequests(Long branchId) {
        if (branchId != null) {
            return requestRepository.findByBranchIdAndStatus(branchId, ApprovalStatus.PENDING);
        }
        return requestRepository.findByStatus(ApprovalStatus.PENDING);
    }

    public MakerCheckerRequest getRequest(Long id) {
        return requestRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("MakerCheckerRequest", id));
    }
}
