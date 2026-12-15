package com.atm.cbs.customer.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "customer_relationship")
public class CustomerRelationship {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "related_cif_id")
    private Long relatedCifId;

    @Column(name = "relationship_type", nullable = false, length = 32)
    private String relationshipType; // SIGNATORY, NOMINEE, GUARDIAN, BENEFICIAL_OWNER

    @Column(name = "full_name", nullable = false, length = 128)
    private String fullName;

    @Column(name = "identity_document_ref", length = 128)
    private String identityDocumentRef;

    @Column(name = "allocation_percentage", precision = 5, scale = 2)
    private BigDecimal allocationPercentage;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public CustomerRelationship() {}

    public Long getId() {
        return id;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public Long getRelatedCifId() {
        return relatedCifId;
    }

    public String getRelationshipType() {
        return relationshipType;
    }

    public String getFullName() {
        return fullName;
    }

    public String getIdentityDocumentRef() {
        return identityDocumentRef;
    }

    public BigDecimal getAllocationPercentage() {
        return allocationPercentage;
    }

    public boolean isActive() {
        return active;
    }
}
