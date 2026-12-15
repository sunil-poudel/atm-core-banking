-- V3__customer_cif_and_kyc.sql
CREATE TABLE customer (
    id BIGSERIAL PRIMARY KEY,
    cif_number VARCHAR(32) NOT NULL UNIQUE,
    customer_type VARCHAR(16) NOT NULL, -- INDIVIDUAL, JOINT, BUSINESS
    first_name VARCHAR(64),
    middle_name VARCHAR(64),
    last_name VARCHAR(64),
    business_legal_name VARCHAR(255),
    date_of_birth_or_inc DATE NOT NULL,
    tax_identifier VARCHAR(255) NOT NULL, -- Encrypted at application layer
    national_id_number VARCHAR(255) NOT NULL, -- Encrypted at application layer
    email VARCHAR(128) NOT NULL,
    phone_number VARCHAR(32) NOT NULL,
    address_line1 VARCHAR(255) NOT NULL,
    address_line2 VARCHAR(255),
    city VARCHAR(64) NOT NULL,
    postal_code VARCHAR(16) NOT NULL,
    country_code VARCHAR(3) NOT NULL DEFAULT 'USA',
    kyc_status VARCHAR(32) NOT NULL DEFAULT 'PENDING', -- PENDING, VERIFIED, REJECTED, EXPIRED
    risk_rating VARCHAR(16) NOT NULL DEFAULT 'LOW', -- LOW, MEDIUM, HIGH, PEP
    home_branch_id BIGINT NOT NULL REFERENCES branch(id),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE kyc_document (
    id BIGSERIAL PRIMARY KEY,
    customer_id BIGINT NOT NULL REFERENCES customer(id) ON DELETE CASCADE,
    document_type VARCHAR(32) NOT NULL, -- PASSPORT, NATIONAL_ID, DRIVERS_LICENSE, UTILITY_BILL, TAX_CERTIFICATE
    document_reference_number VARCHAR(128) NOT NULL,
    document_file_path VARCHAR(255) NOT NULL,
    verification_status VARCHAR(32) NOT NULL DEFAULT 'PENDING', -- PENDING, VERIFIED, REJECTED
    verified_by_user_id BIGINT REFERENCES staff_user(id),
    verified_at TIMESTAMPTZ,
    expires_at DATE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE customer_relationship (
    id BIGSERIAL PRIMARY KEY,
    customer_id BIGINT NOT NULL REFERENCES customer(id) ON DELETE CASCADE,
    related_cif_id BIGINT REFERENCES customer(id),
    relationship_type VARCHAR(32) NOT NULL, -- SIGNATORY, NOMINEE, GUARDIAN, BENEFICIAL_OWNER
    full_name VARCHAR(128) NOT NULL,
    identity_document_ref VARCHAR(128),
    allocation_percentage NUMERIC(5,2), -- For nominees: 100.00%
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE blacklist (
    id BIGSERIAL PRIMARY KEY,
    entity_name VARCHAR(255) NOT NULL,
    identity_number VARCHAR(128),
    reason VARCHAR(255) NOT NULL,
    source VARCHAR(64) NOT NULL DEFAULT 'INTERNAL', -- INTERNAL, OFAC, UN, LAW_ENFORCEMENT
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_customer_cif ON customer(cif_number);
CREATE INDEX idx_customer_kyc ON customer(kyc_status);
CREATE INDEX idx_customer_tax ON customer(tax_identifier);
CREATE INDEX idx_blacklist_name ON blacklist(entity_name);
