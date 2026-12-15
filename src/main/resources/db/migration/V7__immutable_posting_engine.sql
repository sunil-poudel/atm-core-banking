-- V7__immutable_posting_engine.sql
CREATE TABLE journal_batch (
    id BIGSERIAL PRIMARY KEY,
    batch_reference VARCHAR(64) NOT NULL UNIQUE,
    source_channel VARCHAR(32) NOT NULL, -- TELLER, BATCH_EOD, CLEARING, INTERNET_BANKING, CHANNEL_SWITCH
    business_date DATE NOT NULL,
    created_by_user VARCHAR(64) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE journal_entry (
    id BIGSERIAL PRIMARY KEY,
    batch_id BIGINT NOT NULL REFERENCES journal_batch(id),
    entry_reference VARCHAR(64) NOT NULL UNIQUE,
    transaction_code VARCHAR(32) NOT NULL, -- CASH_DEP, CASH_WDL, TRF_INT, TRF_EXT_DR, TRF_EXT_CR, INT_ACCRUAL, INT_CAPITALIZE, FEE_MAINT, TAX_TDS, REVERSAL
    business_date DATE NOT NULL,
    value_date DATE NOT NULL,
    narrative VARCHAR(255) NOT NULL,
    is_reversed BOOLEAN NOT NULL DEFAULT FALSE,
    reversed_by_entry_id BIGINT REFERENCES journal_entry(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE posting_leg (
    id BIGSERIAL PRIMARY KEY,
    journal_entry_id BIGINT NOT NULL REFERENCES journal_entry(id),
    leg_sequence INT NOT NULL,
    account_id BIGINT REFERENCES account(id),
    gl_account_number VARCHAR(16) NOT NULL REFERENCES gl_account(gl_code),
    direction VARCHAR(6) NOT NULL, -- DEBIT, CREDIT
    amount BIGINT NOT NULL, -- Positive minor units
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    narrative VARCHAR(255),
    CONSTRAINT chk_positive_posting_amount CHECK (amount > 0)
);

CREATE TABLE idempotency_record (
    id BIGSERIAL PRIMARY KEY,
    idempotency_key VARCHAR(128) NOT NULL UNIQUE,
    request_hash VARCHAR(64) NOT NULL,
    endpoint VARCHAR(128) NOT NULL,
    response_status INT NOT NULL,
    response_body JSONB NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_journal_entry_business_date ON journal_entry(business_date);
CREATE INDEX idx_posting_leg_account ON posting_leg(account_id);
CREATE INDEX idx_posting_leg_gl ON posting_leg(gl_account_number);
CREATE INDEX idx_idempotency_key ON idempotency_record(idempotency_key);
