-- V13__eod_batch_pipeline.sql
CREATE TABLE eod_batch_run (
    id BIGSERIAL PRIMARY KEY,
    batch_run_reference VARCHAR(64) NOT NULL UNIQUE,
    business_date DATE NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'RUNNING', -- RUNNING, COMPLETED, FAILED, HALTED
    started_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMPTZ,
    triggered_by VARCHAR(64) NOT NULL
);

CREATE TABLE eod_step_execution (
    id BIGSERIAL PRIMARY KEY,
    batch_run_id BIGINT NOT NULL REFERENCES eod_batch_run(id) ON DELETE CASCADE,
    step_sequence INT NOT NULL,
    step_name VARCHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING', -- PENDING, RUNNING, COMPLETED, FAILED, SKIPPED
    records_processed INT NOT NULL DEFAULT 0,
    records_failed INT NOT NULL DEFAULT 0,
    error_details TEXT,
    started_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    UNIQUE (batch_run_id, step_sequence)
);

CREATE TABLE account_balance_daily_snapshot (
    id BIGSERIAL PRIMARY KEY,
    business_date DATE NOT NULL,
    account_id BIGINT NOT NULL REFERENCES account(id),
    ledger_balance BIGINT NOT NULL,
    available_balance BIGINT NOT NULL,
    accrued_interest_payable BIGINT NOT NULL,
    accrued_interest_receivable BIGINT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (business_date, account_id)
);

CREATE INDEX idx_snapshot_date ON account_balance_daily_snapshot(business_date);
