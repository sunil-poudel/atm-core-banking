-- V9__cheque_management.sql
CREATE TABLE cheque_book (
    id BIGSERIAL PRIMARY KEY,
    account_id BIGINT NOT NULL REFERENCES account(id),
    book_number VARCHAR(32) NOT NULL UNIQUE,
    start_leaf_number BIGINT NOT NULL,
    end_leaf_number BIGINT NOT NULL,
    leaf_count INT NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE', -- ACTIVE, EXHAUSTED, CANCELLED
    issued_date DATE NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE cheque_leaf (
    id BIGSERIAL PRIMARY KEY,
    cheque_book_id BIGINT NOT NULL REFERENCES cheque_book(id),
    account_id BIGINT NOT NULL REFERENCES account(id),
    leaf_number BIGINT NOT NULL,
    cheque_status VARCHAR(32) NOT NULL DEFAULT 'UNUSED', -- UNUSED, PRESENTED, CLEARED, STOPPED, BOUNCED
    amount BIGINT,
    presentment_date DATE,
    clearing_date DATE,
    stop_reason VARCHAR(255),
    stopped_at TIMESTAMPTZ,
    stopped_by VARCHAR(64),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (account_id, leaf_number)
);

CREATE INDEX idx_cheque_leaf_lookup ON cheque_leaf(account_id, leaf_number);
