-- V2__identity_and_audit.sql
CREATE TABLE role (
    id BIGSERIAL PRIMARY KEY,
    role_name VARCHAR(64) NOT NULL UNIQUE,
    description VARCHAR(255) NOT NULL,
    is_system_role BOOLEAN NOT NULL DEFAULT TRUE
);

INSERT INTO role (role_name, description) VALUES
('ROLE_TELLER', 'Teller cashier performing cash, cheque, and till operations'),
('ROLE_CUSTOMER_SERVICE', 'Customer service representative managing CIF and account opening maker'),
('ROLE_BRANCH_MANAGER', 'Branch manager checker, authorizer, and branch day operator'),
('ROLE_OPERATIONS', 'Back-office operations officer managing EOD, clearing, and scheduler'),
('ROLE_FINANCE', 'Finance officer managing GL, chart of accounts, and financial statements'),
('ROLE_COMPLIANCE_OFFICER', 'Compliance officer managing AML, CTRs, PEP/sanctions, and cases'),
('ROLE_AUDITOR', 'Read-only internal auditor across all transactions and logs'),
('ROLE_ADMIN', 'System administrator managing users, branches, and system parameters'),
('ROLE_CUSTOMER', 'External retail and corporate internet banking customer');

CREATE TABLE staff_user (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(64) NOT NULL UNIQUE,
    email VARCHAR(128) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    first_name VARCHAR(64) NOT NULL,
    last_name VARCHAR(64) NOT NULL,
    branch_id BIGINT NOT NULL REFERENCES branch(id),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    is_locked BOOLEAN NOT NULL DEFAULT FALSE,
    failed_login_attempts INT NOT NULL DEFAULT 0,
    totp_secret VARCHAR(128),
    totp_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    last_login_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE staff_user_role (
    user_id BIGINT NOT NULL REFERENCES staff_user(id) ON DELETE CASCADE,
    role_id BIGINT NOT NULL REFERENCES role(id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE refresh_token (
    id BIGSERIAL PRIMARY KEY,
    token_hash VARCHAR(128) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL REFERENCES staff_user(id) ON DELETE CASCADE,
    family_id VARCHAR(64) NOT NULL,
    is_revoked BOOLEAN NOT NULL DEFAULT FALSE,
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE audit_log (
    id BIGSERIAL PRIMARY KEY,
    event_timestamp TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    user_id BIGINT,
    username VARCHAR(64) NOT NULL,
    role_name VARCHAR(64) NOT NULL,
    branch_code VARCHAR(16),
    ip_address VARCHAR(45) NOT NULL,
    user_agent VARCHAR(255),
    action VARCHAR(64) NOT NULL,
    entity_type VARCHAR(64) NOT NULL,
    entity_id VARCHAR(64),
    old_state JSONB,
    new_state JSONB,
    status VARCHAR(16) NOT NULL DEFAULT 'SUCCESS'
);

CREATE INDEX idx_staff_user_branch ON staff_user(branch_id);
CREATE INDEX idx_refresh_token_family ON refresh_token(family_id);
CREATE INDEX idx_audit_log_timestamp ON audit_log(event_timestamp);
CREATE INDEX idx_audit_log_entity ON audit_log(entity_type, entity_id);
