package com.atm.cbs.makerchecker.domain;

import com.atm.cbs.identity.domain.StaffUser;
import com.atm.cbs.organization.domain.Branch;
import jakarta.persistence.*;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "maker_checker_request")
public class MakerCheckerRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "request_type", nullable = false, length = 64)
    private RequestType requestType;

    @Column(name = "entity_type", nullable = false, length = 64)
    private String entityType;

    @Column(name = "entity_id", nullable = false, length = 64)
    private String entityId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload", nullable = false, columnDefinition = "jsonb")
    private String payload;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "maker_user_id", nullable = false)
    private StaffUser makerUser;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "checker_user_id")
    private StaffUser checkerUser;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private ApprovalStatus status = ApprovalStatus.PENDING;

    @Column(name = "maker_comment", length = 255)
    private String makerComment;

    @Column(name = "checker_comment", length = 255)
    private String checkerComment;

    @Column(name = "requested_at", nullable = false, updatable = false)
    private Instant requestedAt = Instant.now();

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    public MakerCheckerRequest() {}

    public MakerCheckerRequest(
            RequestType requestType,
            String entityType,
            String entityId,
            String payload,
            StaffUser makerUser,
            Branch branch,
            String makerComment) {
        this.requestType = requestType;
        this.entityType = entityType;
        this.entityId = entityId;
        this.payload = payload;
        this.makerUser = makerUser;
        this.branch = branch;
        this.makerComment = makerComment;
        this.status = ApprovalStatus.PENDING;
        this.requestedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public RequestType getRequestType() {
        return requestType;
    }

    public void setRequestType(RequestType requestType) {
        this.requestType = requestType;
    }

    public String getEntityType() {
        return entityType;
    }

    public void setEntityType(String entityType) {
        this.entityType = entityType;
    }

    public String getEntityId() {
        return entityId;
    }

    public void setEntityId(String entityId) {
        this.entityId = entityId;
    }

    public String getPayload() {
        return payload;
    }

    public void setPayload(String payload) {
        this.payload = payload;
    }

    public StaffUser getMakerUser() {
        return makerUser;
    }

    public void setMakerUser(StaffUser makerUser) {
        this.makerUser = makerUser;
    }

    public StaffUser getCheckerUser() {
        return checkerUser;
    }

    public void setCheckerUser(StaffUser checkerUser) {
        this.checkerUser = checkerUser;
    }

    public Branch getBranch() {
        return branch;
    }

    public void setBranch(Branch branch) {
        this.branch = branch;
    }

    public ApprovalStatus getStatus() {
        return status;
    }

    public void setStatus(ApprovalStatus status) {
        this.status = status;
    }

    public String getMakerComment() {
        return makerComment;
    }

    public void setMakerComment(String makerComment) {
        this.makerComment = makerComment;
    }

    public String getCheckerComment() {
        return checkerComment;
    }

    public void setCheckerComment(String checkerComment) {
        this.checkerComment = checkerComment;
    }

    public Instant getRequestedAt() {
        return requestedAt;
    }

    public void setRequestedAt(Instant requestedAt) {
        this.requestedAt = requestedAt;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public void setResolvedAt(Instant resolvedAt) {
        this.resolvedAt = resolvedAt;
    }
}
