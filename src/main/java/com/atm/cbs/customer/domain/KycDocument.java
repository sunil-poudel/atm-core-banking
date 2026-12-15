package com.atm.cbs.customer.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "kyc_document")
public class KycDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "document_type", nullable = false, length = 32)
    private String documentType; // PASSPORT, NATIONAL_ID, DRIVERS_LICENSE, UTILITY_BILL, TAX_CERTIFICATE

    @Column(name = "document_reference_number", nullable = false, length = 128)
    private String documentReferenceNumber;

    @Column(name = "document_file_path", nullable = false)
    private String documentFilePath;

    @Column(name = "verification_status", nullable = false, length = 32)
    private String verificationStatus = "PENDING"; // PENDING, VERIFIED, REJECTED

    @Column(name = "verified_by_user_id")
    private Long verifiedByUserId;

    @Column(name = "verified_at")
    private Instant verifiedAt;

    @Column(name = "expires_at")
    private LocalDate expiresAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public KycDocument() {}

    public KycDocument(Long customerId, String documentType, String documentReferenceNumber, String documentFilePath) {
        this.customerId = customerId;
        this.documentType = documentType;
        this.documentReferenceNumber = documentReferenceNumber;
        this.documentFilePath = documentFilePath;
    }

    public Long getId() {
        return id;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public String getDocumentType() {
        return documentType;
    }

    public String getDocumentReferenceNumber() {
        return documentReferenceNumber;
    }

    public String getDocumentFilePath() {
        return documentFilePath;
    }

    public String getVerificationStatus() {
        return verificationStatus;
    }

    public Long getVerifiedByUserId() {
        return verifiedByUserId;
    }

    public Instant getVerifiedAt() {
        return verifiedAt;
    }

    public LocalDate getExpiresAt() {
        return expiresAt;
    }

    public void verify(Long userId) {
        this.verificationStatus = "VERIFIED";
        this.verifiedByUserId = userId;
        this.verifiedAt = Instant.now();
    }

    public void reject(Long userId) {
        this.verificationStatus = "REJECTED";
        this.verifiedByUserId = userId;
        this.verifiedAt = Instant.now();
    }
}
