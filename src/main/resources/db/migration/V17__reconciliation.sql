-- V17__reconciliation.sql
CREATE TABLE reconciliation_run (
    id BIGSERIAL PRIMARY KEY,
    run_reference VARCHAR(64) NOT NULL UNIQUE,
    recon_type VARCHAR(32) NOT NULL, -- SUBLEDGER_TO_GL, CASH_TILL_TO_GL, CLEARING_HOUSE
    business_date DATE NOT NULL,
    subledger_total BIGINT NOT NULL,
    gl_balance_total BIGINT NOT NULL,
    discrepancy_amount BIGINT NOT NULL,
    status VARCHAR(16) NOT NULL, -- BALANCED, VARIANCE_DETECTED
    reconciled_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE recon_discrepancy (
    id BIGSERIAL PRIMARY KEY,
    reconciliation_run_id BIGINT NOT NULL REFERENCES reconciliation_run(id) ON DELETE CASCADE,
    account_number VARCHAR(32) NOT NULL,
    gl_code VARCHAR(16) NOT NULL,
    variance_amount BIGINT NOT NULL,
    notes VARCHAR(255),
    resolved BOOLEAN NOT NULL DEFAULT FALSE
);
