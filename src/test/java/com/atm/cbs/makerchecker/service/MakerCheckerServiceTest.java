package com.atm.cbs.makerchecker.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.atm.cbs.common.exception.MakerCannotBeCheckerException;
import com.atm.cbs.identity.domain.StaffUser;
import com.atm.cbs.makerchecker.domain.ApprovalStatus;
import com.atm.cbs.makerchecker.domain.MakerCheckerRequest;
import com.atm.cbs.makerchecker.domain.RequestType;
import com.atm.cbs.makerchecker.repository.MakerCheckerRequestRepository;
import com.atm.cbs.organization.domain.Branch;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MakerCheckerServiceTest {

    @Mock
    private MakerCheckerRequestRepository requestRepository;

    private MakerCheckerService makerCheckerService;

    @BeforeEach
    void setUp() {
        makerCheckerService = new MakerCheckerService(requestRepository);
    }

    @Test
    @DisplayName("Should create approval request successfully")
    void testCreateRequest() {
        StaffUser maker = new StaffUser();
        maker.setId(10L);

        Branch branch = new Branch();
        branch.setId(101L);

        when(requestRepository.save(any(MakerCheckerRequest.class))).thenAnswer(i -> {
            MakerCheckerRequest r = i.getArgument(0);
            r.setId(1001L);
            return r;
        });

        MakerCheckerRequest created = makerCheckerService.createRequest(
                RequestType.ACCOUNT_OPENING,
                "ACCOUNT",
                "ACC-12345",
                "{\"customerId\": 10, \"accountType\": \"SAVINGS\"}",
                maker,
                branch,
                "Request to open savings account");

        assertThat(created).isNotNull();
        assertThat(created.getId()).isEqualTo(1001L);
        assertThat(created.getStatus()).isEqualTo(ApprovalStatus.PENDING);
        assertThat(created.getMakerUser().getId()).isEqualTo(10L);
        verify(requestRepository).save(any(MakerCheckerRequest.class));
    }

    @Test
    @DisplayName("Should reject approval when maker attempts to act as checker")
    void testMakerCannotBeChecker() {
        StaffUser maker = new StaffUser();
        maker.setId(10L);

        Branch branch = new Branch();
        branch.setId(101L);

        MakerCheckerRequest request = new MakerCheckerRequest(
                RequestType.ACCOUNT_OPENING, "ACCOUNT", "ACC-12345", "{}", maker, branch, "Self-approval attempt");
        request.setId(1001L);

        when(requestRepository.findById(1001L)).thenReturn(Optional.of(request));

        StaffUser sameUserAsChecker = new StaffUser();
        sameUserAsChecker.setId(10L);

        assertThatThrownBy(() -> makerCheckerService.approveRequest(1001L, sameUserAsChecker, "Approve my own request"))
                .isInstanceOf(MakerCannotBeCheckerException.class)
                .hasMessageContaining("User 10 is the maker of request 1001 and cannot approve their own submission");

        verify(requestRepository, never()).save(any(MakerCheckerRequest.class));
    }

    @Test
    @DisplayName("Should successfully approve request when checker is a different user")
    void testApproveByDifferentChecker() {
        StaffUser maker = new StaffUser();
        maker.setId(10L);

        Branch branch = new Branch();
        branch.setId(101L);

        MakerCheckerRequest request = new MakerCheckerRequest(
                RequestType.ACCOUNT_OPENING, "ACCOUNT", "ACC-12345", "{}", maker, branch, "Valid request");
        request.setId(1001L);

        when(requestRepository.findById(1001L)).thenReturn(Optional.of(request));
        when(requestRepository.save(any(MakerCheckerRequest.class))).thenAnswer(i -> i.getArgument(0));

        StaffUser checker = new StaffUser();
        checker.setId(20L);

        MakerCheckerRequest approved = makerCheckerService.approveRequest(1001L, checker, "Verified and approved");

        assertThat(approved.getStatus()).isEqualTo(ApprovalStatus.APPROVED);
        assertThat(approved.getCheckerUser().getId()).isEqualTo(20L);
        assertThat(approved.getCheckerComment()).isEqualTo("Verified and approved");
        assertThat(approved.getResolvedAt()).isNotNull();
    }

    @Test
    @DisplayName("Should successfully reject request with comment")
    void testRejectRequest() {
        StaffUser maker = new StaffUser();
        maker.setId(10L);

        Branch branch = new Branch();
        branch.setId(101L);

        MakerCheckerRequest request = new MakerCheckerRequest(
                RequestType.ACCOUNT_OPENING, "ACCOUNT", "ACC-12345", "{}", maker, branch, "Valid request");
        request.setId(1001L);

        when(requestRepository.findById(1001L)).thenReturn(Optional.of(request));
        when(requestRepository.save(any(MakerCheckerRequest.class))).thenAnswer(i -> i.getArgument(0));

        StaffUser checker = new StaffUser();
        checker.setId(20L);

        MakerCheckerRequest rejected = makerCheckerService.rejectRequest(1001L, checker, "Missing KYC verification");

        assertThat(rejected.getStatus()).isEqualTo(ApprovalStatus.REJECTED);
        assertThat(rejected.getCheckerUser().getId()).isEqualTo(20L);
        assertThat(rejected.getCheckerComment()).isEqualTo("Missing KYC verification");
        assertThat(rejected.getResolvedAt()).isNotNull();
    }
}
