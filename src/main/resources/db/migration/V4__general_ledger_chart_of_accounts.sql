-- V4__general_ledger_chart_of_accounts.sql
CREATE TABLE gl_account (
    id BIGSERIAL PRIMARY KEY,
    gl_code VARCHAR(16) NOT NULL UNIQUE,
    account_name VARCHAR(128) NOT NULL,
    category VARCHAR(16) NOT NULL, -- ASSET, LIABILITY, EQUITY, REVENUE, EXPENSE
    normal_balance VARCHAR(8) NOT NULL, -- DEBIT, CREDIT
    parent_gl_code VARCHAR(16) REFERENCES gl_account(gl_code),
    is_control_account BOOLEAN NOT NULL DEFAULT FALSE,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Standardized Chart of Accounts Seed Data
INSERT INTO gl_account (gl_code, account_name, category, normal_balance, parent_gl_code, is_control_account) VALUES
('100000', 'Total Assets', 'ASSET', 'DEBIT', NULL, FALSE),
('101000', 'Cash and Cash Equivalents', 'ASSET', 'DEBIT', '100000', FALSE),
('101001', 'Central Vault Cash', 'ASSET', 'DEBIT', '101000', TRUE),
('101002', 'Teller Till Cash', 'ASSET', 'DEBIT', '101000', TRUE),
('102000', 'Inter-Bank and Settlement Assets', 'ASSET', 'DEBIT', '100000', FALSE),
('102001', 'Central Bank Settlement Reserve', 'ASSET', 'DEBIT', '102000', FALSE),
('102002', 'Clearing House Settlement Nostro', 'ASSET', 'DEBIT', '102000', FALSE),
('103001', 'Cheques in Transit Float', 'ASSET', 'DEBIT', '100000', FALSE),
('104001', 'Customer Overdraft Facilities', 'ASSET', 'DEBIT', '100000', TRUE),
('105001', 'Accrued Interest Receivable Overdrafts', 'ASSET', 'DEBIT', '100000', FALSE),

('200000', 'Total Liabilities', 'LIABILITY', 'CREDIT', NULL, FALSE),
('201000', 'Customer Deposits Subledger Control', 'LIABILITY', 'CREDIT', '200000', FALSE),
('201001', 'Savings Deposit Control Account', 'LIABILITY', 'CREDIT', '201000', TRUE),
('201002', 'Current Deposit Control Account', 'LIABILITY', 'CREDIT', '201000', TRUE),
('201003', 'Fixed Deposit Control Account', 'LIABILITY', 'CREDIT', '201000', TRUE),
('201004', 'Recurring Deposit Control Account', 'LIABILITY', 'CREDIT', '201000', TRUE),
('202001', 'Accrued Interest Payable Savings', 'LIABILITY', 'CREDIT', '200000', FALSE),
('202002', 'Accrued Interest Payable Term Deposits', 'LIABILITY', 'CREDIT', '200000', FALSE),
('203001', 'Statutory Withholding Tax Payable TDS', 'LIABILITY', 'CREDIT', '200000', FALSE),
('204001', 'Inter-Bank Inward Clearing Suspense', 'LIABILITY', 'CREDIT', '200000', FALSE),
('204002', 'General Operational Suspense Account', 'LIABILITY', 'CREDIT', '200000', FALSE),

('300000', 'Total Equity', 'EQUITY', 'CREDIT', NULL, FALSE),
('301001', 'Share Capital', 'EQUITY', 'CREDIT', '300000', FALSE),
('302001', 'Retained Earnings', 'EQUITY', 'CREDIT', '300000', FALSE),
('303001', 'Current Year P&L Summary', 'EQUITY', 'CREDIT', '300000', FALSE),

('400000', 'Total Revenue', 'REVENUE', 'CREDIT', NULL, FALSE),
('401001', 'Overdraft Interest Income', 'REVENUE', 'CREDIT', '400000', FALSE),
('402001', 'Account Maintenance Fee Income', 'REVENUE', 'CREDIT', '400000', FALSE),
('402002', 'Remittance & Transfer Fee Income', 'REVENUE', 'CREDIT', '400000', FALSE),
('402003', 'Cheque Service Charges & Bounce Fees', 'REVENUE', 'CREDIT', '400000', FALSE),
('402004', 'Premature Deposit Liquidation Penalties', 'REVENUE', 'CREDIT', '400000', FALSE),

('500000', 'Total Expenses', 'EXPENSE', 'DEBIT', NULL, FALSE),
('501001', 'Interest Expense Savings Accounts', 'EXPENSE', 'DEBIT', '500000', FALSE),
('501002', 'Interest Expense Fixed Deposits', 'EXPENSE', 'DEBIT', '500000', FALSE),
('501003', 'Interest Expense Recurring Deposits', 'EXPENSE', 'DEBIT', '500000', FALSE),
('502001', 'Clearing House Processing Expenses', 'EXPENSE', 'DEBIT', '500000', FALSE),
('503001', 'Cash Transportation & Vault Insurance', 'EXPENSE', 'DEBIT', '500000', FALSE);
