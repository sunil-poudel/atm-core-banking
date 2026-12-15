-- V6__account_and_maker_checker.sql
CREATE TABLE account (
    id BIGSERIAL PRIMARY KEY,
    account_number VARCHAR(32) NOT NULL UNIQUE,
    customer_id BIGINT NOT NULL REFERENCES customer(id),
    product_id BIGINT NOT NULL REFERENCES product(id),
    branch_id BIGINT NOT NULL REFERENCES branch(id),
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    account_status VARCHAR(32) NOT NULL DEFAULT 'DRAFT', -- DRAFT, PENDING_APPROVAL, ACTIVE, DORMANT, FROZEN, POST_NO_DEBIT, CLOSED
    operating_mode VARCHAR(32) NOT NULL DEFAULT 'SINGLE', -- SINGLE, EITHER_OR_SURVIVOR, JOINTLY
    ledger_balance BIGINT NOT NULL DEFAULT 0,
    accrued_interest_receivable BIGINT NOT NULL DEFAULT 0,
    accrued_interest_payable BIGINT NOT NULL DEFAULT 0,
    overdraft_limit BIGINT NOT NULL DEFAULT 0,
    minimum_balance_override BIGINT,
    last_transaction_date DATE,
    dormant_since DATE,
    opened_date DATE,
    closed_date DATE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE maker_checker_request (
    id BIGSERIAL PRIMARY KEY,
    request_type VARCHAR(64) NOT NULL, -- ACCOUNT_OPENING, OVERDRAFT_LIMIT_CHANGE, FREEZE_ACCOUNT, FEE_WAIVER, PRODUCT_CHANGE
    entity_type VARCHAR(64) NOT NULL,
    entity_id VARCHAR(64) NOT NULL,
    payload JSONB NOT NULL,
    maker_user_id BIGINT NOT NULL REFERENCES staff_user(id),
    checker_user_id BIGINT REFERENCES staff_user(id),
    branch_id BIGINT NOT NULL REFERENCES branch(id),
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING', -- PENDING, APPROVED, REJECTED, CANCELLED
    maker_comment VARCHAR(255),
    checker_comment VARCHAR(255),
    requested_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at TIMESTAMPTZ,
    CONSTRAINT chk_maker_ne_checker CHECK (checker_user_id IS NULL OR maker_user_id != checker_user_id)
);

CREATE INDEX idx_account_number ON account(account_number);
CREATE INDEX idx_account_customer ON account(customer_id);
CREATE INDEX idx_account_branch ON account(branch_id);
CREATE INDEX idx_maker_checker_status ON maker_checker_request(status);
