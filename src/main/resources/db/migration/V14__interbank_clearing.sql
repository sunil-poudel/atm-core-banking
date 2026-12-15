-- V14__interbank_clearing.sql
CREATE TABLE clearing_batch (
    id BIGSERIAL PRIMARY KEY,
    batch_number VARCHAR(64) NOT NULL UNIQUE,
    clearing_cycle VARCHAR(32) NOT NULL, -- NEFT_HOURLY, RTGS_CONTINUOUS
    clearing_direction VARCHAR(16) NOT NULL, -- OUTWARD, INWARD
    business_date DATE NOT NULL,
    total_count INT NOT NULL DEFAULT 0,
    total_amount BIGINT NOT NULL DEFAULT 0,
    status VARCHAR(32) NOT NULL DEFAULT 'OPEN', -- OPEN, TRANSMITTED, SETTLED, REJECTED
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    settled_at TIMESTAMPTZ
);

CREATE TABLE interbank_transfer (
    id BIGSERIAL PRIMARY KEY,
    transfer_reference VARCHAR(64) NOT NULL UNIQUE,
    clearing_batch_id BIGINT REFERENCES clearing_batch(id),
    source_account_id BIGINT REFERENCES account(id),
    beneficiary_account_number VARCHAR(64) NOT NULL,
    beneficiary_name VARCHAR(128) NOT NULL,
    beneficiary_bank_routing VARCHAR(32) NOT NULL,
    amount BIGINT NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    direction VARCHAR(16) NOT NULL, -- OUTWARD, INWARD
    status VARCHAR(32) NOT NULL DEFAULT 'INITIATED', -- INITIATED, PENDING_CLEARING, SETTLED, RETURNED, REJECTED
    return_reason_code VARCHAR(32),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_interbank_status ON interbank_transfer(status);
