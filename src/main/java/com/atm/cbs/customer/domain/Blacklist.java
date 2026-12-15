package com.atm.cbs.customer.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "blacklist")
public class Blacklist {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "entity_name", nullable = false)
    private String entityName;

    @Column(name = "identity_number")
    private String identityNumber;

    @Column(name = "reason", nullable = false)
    private String reason;

    @Column(name = "source", nullable = false, length = 64)
    private String source = "INTERNAL";

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Blacklist() {}

    public Blacklist(String entityName, String reason) {
        this.entityName = entityName;
        this.reason = reason;
    }

    public Long getId() {
        return id;
    }

    public String getEntityName() {
        return entityName;
    }

    public String getIdentityNumber() {
        return identityNumber;
    }

    public String getReason() {
        return reason;
    }

    public String getSource() {
        return source;
    }

    public boolean isActive() {
        return active;
    }
}
