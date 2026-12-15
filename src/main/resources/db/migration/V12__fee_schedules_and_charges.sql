-- V12__fee_schedules_and_charges.sql
CREATE TABLE fee_schedule (
    id BIGSERIAL PRIMARY KEY,
    fee_code VARCHAR(32) NOT NULL UNIQUE,
    fee_name VARCHAR(128) NOT NULL,
    fee_type VARCHAR(32) NOT NULL, -- ACCOUNT_MAINTENANCE, CHEQUE_ISSUE, BELOW_MIN_BALANCE, WIRE_TRANSFER
    product_id BIGINT REFERENCES product(id),
    fee_gl_income_account VARCHAR(16) NOT NULL REFERENCES gl_account(gl_code),
    charge_amount BIGINT NOT NULL, -- Flat minor units
    frequency VARCHAR(16) NOT NULL DEFAULT 'ONE_TIME', -- ONE_TIME, MONTHLY, ANNUAL
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE fee_waiver_request (
    id BIGSERIAL PRIMARY KEY,
    fee_schedule_id BIGINT NOT NULL REFERENCES fee_schedule(id),
    account_id BIGINT NOT NULL REFERENCES account(id),
    waived_amount BIGINT NOT NULL,
    reason VARCHAR(255) NOT NULL,
    maker_user_id BIGINT NOT NULL REFERENCES staff_user(id),
    checker_user_id BIGINT REFERENCES staff_user(id),
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING', -- PENDING, APPROVED, REJECTED
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at TIMESTAMPTZ
);
