-- V5__product_factory.sql
CREATE TABLE product (
    id BIGSERIAL PRIMARY KEY,
    product_code VARCHAR(16) NOT NULL UNIQUE,
    product_name VARCHAR(128) NOT NULL,
    product_type VARCHAR(32) NOT NULL, -- SAVINGS, CURRENT, FIXED_DEPOSIT, RECURRING_DEPOSIT
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    gl_control_account_number VARCHAR(16) NOT NULL REFERENCES gl_account(gl_code),
    interest_expense_gl_number VARCHAR(16) REFERENCES gl_account(gl_code),
    interest_payable_gl_number VARCHAR(16) REFERENCES gl_account(gl_code),
    day_count_convention VARCHAR(16) NOT NULL DEFAULT 'ACTUAL_365', -- ACTUAL_365, ACTUAL_360, THIRTY_360
    compounding_frequency VARCHAR(16) NOT NULL DEFAULT 'MONTHLY', -- DAILY, MONTHLY, QUARTERLY, MATURITY
    minimum_balance BIGINT NOT NULL DEFAULT 0, -- Minor units
    dormancy_days INT NOT NULL DEFAULT 730, -- 2 years
    is_overdraft_allowed BOOLEAN NOT NULL DEFAULT FALSE,
    max_overdraft_limit BIGINT NOT NULL DEFAULT 0,
    tds_rate_percentage NUMERIC(5,2) NOT NULL DEFAULT 10.00,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE rate_version (
    id BIGSERIAL PRIMARY KEY,
    product_id BIGINT NOT NULL REFERENCES product(id) ON DELETE CASCADE,
    version_number INT NOT NULL,
    effective_from DATE NOT NULL,
    effective_to DATE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (product_id, version_number)
);

CREATE TABLE interest_slab (
    id BIGSERIAL PRIMARY KEY,
    rate_version_id BIGINT NOT NULL REFERENCES rate_version(id) ON DELETE CASCADE,
    tier_number INT NOT NULL,
    from_balance BIGINT NOT NULL, -- Minor units
    to_balance BIGINT, -- NULL indicates infinity
    annual_rate_percentage NUMERIC(7,4) NOT NULL, -- e.g. 3.5000%
    is_progressive BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE INDEX idx_rate_version_product ON rate_version(product_id, effective_from);
CREATE INDEX idx_interest_slab_version ON interest_slab(rate_version_id);
