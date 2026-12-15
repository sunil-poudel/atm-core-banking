-- V8__holds_liens_and_limits.sql
CREATE TABLE amount_hold (
    id BIGSERIAL PRIMARY KEY,
    hold_reference VARCHAR(64) NOT NULL UNIQUE,
    account_id BIGINT NOT NULL REFERENCES account(id),
    hold_amount BIGINT NOT NULL,
    reason VARCHAR(255) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE', -- ACTIVE, RELEASED, EXPIRED, SETTLED
    expires_at TIMESTAMPTZ,
    created_by VARCHAR(64) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    released_at TIMESTAMPTZ,
    CONSTRAINT chk_positive_hold CHECK (hold_amount > 0)
);

CREATE TABLE lien (
    id BIGSERIAL PRIMARY KEY,
    lien_reference VARCHAR(64) NOT NULL UNIQUE,
    account_id BIGINT NOT NULL REFERENCES account(id),
    lien_amount BIGINT NOT NULL,
    beneficiary_name VARCHAR(128) NOT NULL,
    legal_order_number VARCHAR(128),
    reason VARCHAR(255) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE', -- ACTIVE, LIFTED
    created_by VARCHAR(64) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    lifted_at TIMESTAMPTZ,
    CONSTRAINT chk_positive_lien CHECK (lien_amount > 0)
);

CREATE TABLE channel_limit (
    id BIGSERIAL PRIMARY KEY,
    product_id BIGINT NOT NULL REFERENCES product(id),
    channel VARCHAR(32) NOT NULL, -- TELLER, INTERNET_BANKING, ATM, POS
    max_single_transaction_amount BIGINT NOT NULL,
    daily_cumulative_limit BIGINT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_amount_hold_account ON amount_hold(account_id, status);
CREATE INDEX idx_lien_account ON lien(account_id, status);
