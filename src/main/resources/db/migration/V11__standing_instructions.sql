-- V11__standing_instructions.sql
CREATE TABLE standing_instruction (
    id BIGSERIAL PRIMARY KEY,
    instruction_reference VARCHAR(64) NOT NULL UNIQUE,
    source_account_id BIGINT NOT NULL REFERENCES account(id),
    destination_account_id BIGINT NOT NULL REFERENCES account(id),
    transfer_amount BIGINT NOT NULL,
    frequency VARCHAR(16) NOT NULL, -- DAILY, WEEKLY, MONTHLY, QUARTERLY
    next_execution_date DATE NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE,
    narrative VARCHAR(128) NOT NULL,
    max_failure_retries INT NOT NULL DEFAULT 3,
    consecutive_failures INT NOT NULL DEFAULT 0,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE', -- ACTIVE, SUSPENDED, EXPIRED, CANCELLED
    created_by VARCHAR(64) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE si_execution_log (
    id BIGSERIAL PRIMARY KEY,
    instruction_id BIGINT NOT NULL REFERENCES standing_instruction(id) ON DELETE CASCADE,
    business_date DATE NOT NULL,
    execution_status VARCHAR(32) NOT NULL, -- SUCCESS, FAILED_INSUFFICIENT_FUNDS, FAILED_LIMIT, RETRIED
    failure_reason VARCHAR(255),
    journal_entry_id BIGINT REFERENCES journal_entry(id),
    executed_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_si_next_date ON standing_instruction(next_execution_date, status);
