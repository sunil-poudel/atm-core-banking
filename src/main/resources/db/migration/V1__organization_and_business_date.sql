-- V1__organization_and_business_date.sql
CREATE TABLE system_business_date (
    id BIGSERIAL PRIMARY KEY,
    current_business_date DATE NOT NULL,
    system_status VARCHAR(32) NOT NULL DEFAULT 'OPEN', -- OPEN, EOD_PROCESSING, CLOSED
    previous_business_date DATE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64) NOT NULL DEFAULT 'SYSTEM'
);

INSERT INTO system_business_date (current_business_date, system_status, previous_business_date)
VALUES ('2026-10-24', 'OPEN', '2026-10-23');

CREATE TABLE branch (
    id BIGSERIAL PRIMARY KEY,
    branch_code VARCHAR(16) NOT NULL UNIQUE,
    branch_name VARCHAR(128) NOT NULL,
    address_line1 VARCHAR(255) NOT NULL,
    address_line2 VARCHAR(255),
    city VARCHAR(64) NOT NULL,
    postal_code VARCHAR(16) NOT NULL,
    country_code VARCHAR(3) NOT NULL DEFAULT 'USA',
    phone_number VARCHAR(32) NOT NULL,
    email VARCHAR(128) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE vault (
    id BIGSERIAL PRIMARY KEY,
    branch_id BIGINT NOT NULL REFERENCES branch(id),
    vault_name VARCHAR(64) NOT NULL,
    gl_account_number VARCHAR(16) NOT NULL, -- 101001
    current_balance BIGINT NOT NULL DEFAULT 0, -- Minor units
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE till (
    id BIGSERIAL PRIMARY KEY,
    branch_id BIGINT NOT NULL REFERENCES branch(id),
    till_code VARCHAR(32) NOT NULL UNIQUE,
    gl_account_number VARCHAR(16) NOT NULL, -- 101002
    current_balance BIGINT NOT NULL DEFAULT 0, -- Minor units
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    assigned_user_id BIGINT, -- Bound during shift
    is_open BOOLEAN NOT NULL DEFAULT FALSE,
    opened_at TIMESTAMPTZ,
    closed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE holiday_calendar (
    id BIGSERIAL PRIMARY KEY,
    holiday_date DATE NOT NULL UNIQUE,
    holiday_name VARCHAR(128) NOT NULL,
    is_annual_recurring BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_till_branch ON till(branch_id);
CREATE INDEX idx_holiday_date ON holiday_calendar(holiday_date);
