-- V10__term_deposits.sql
CREATE TABLE fixed_deposit (
    id BIGSERIAL PRIMARY KEY,
    account_id BIGINT NOT NULL UNIQUE REFERENCES account(id),
    principal_amount BIGINT NOT NULL,
    tenure_months INT NOT NULL,
    tenure_days INT NOT NULL DEFAULT 0,
    annual_interest_rate NUMERIC(7,4) NOT NULL,
    booking_date DATE NOT NULL,
    maturity_date DATE NOT NULL,
    maturity_instruction VARCHAR(32) NOT NULL DEFAULT 'RENEW_PRINCIPAL_AND_INTEREST', -- RENEW_PRINCIPAL_AND_INTEREST, RENEW_PRINCIPAL_PAY_INTEREST, PAYOUT_ALL
    maturity_payout_account_id BIGINT REFERENCES account(id),
    accrued_interest_cumulative BIGINT NOT NULL DEFAULT 0,
    expected_maturity_amount BIGINT NOT NULL,
    premature_penalty_rate_percentage NUMERIC(5,2) NOT NULL DEFAULT 1.00,
    deposit_status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE', -- ACTIVE, MATURED, LIQUIDATED_PREMATURE, RENEWED
    closed_date DATE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE recurring_deposit (
    id BIGSERIAL PRIMARY KEY,
    account_id BIGINT NOT NULL UNIQUE REFERENCES account(id),
    monthly_instalment_amount BIGINT NOT NULL,
    tenure_months INT NOT NULL,
    annual_interest_rate NUMERIC(7,4) NOT NULL,
    instalment_day_of_month INT NOT NULL DEFAULT 1,
    booking_date DATE NOT NULL,
    maturity_date DATE NOT NULL,
    funding_account_id BIGINT NOT NULL REFERENCES account(id),
    accrued_interest_cumulative BIGINT NOT NULL DEFAULT 0,
    expected_maturity_amount BIGINT NOT NULL,
    total_instalments_paid INT NOT NULL DEFAULT 0,
    missed_instalments_count INT NOT NULL DEFAULT 0,
    missed_instalment_penalty_fee BIGINT NOT NULL DEFAULT 500, -- $5.00
    deposit_status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE', -- ACTIVE, MATURED, LIQUIDATED_PREMATURE
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE rd_instalment_schedule (
    id BIGSERIAL PRIMARY KEY,
    recurring_deposit_id BIGINT NOT NULL REFERENCES recurring_deposit(id) ON DELETE CASCADE,
    instalment_number INT NOT NULL,
    due_date DATE NOT NULL,
    amount_due BIGINT NOT NULL,
    amount_paid BIGINT NOT NULL DEFAULT 0,
    paid_date DATE,
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING', -- PENDING, PAID, OVERDUE, WAIVED
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_rd_instalment_due ON rd_instalment_schedule(due_date, status);
