# ATM-Core-Banking: Domain Model & Database Specification
## Entity-Relationship Model, Normative Flyway SQL Migrations (V1-V17), Chart of Accounts, and Domain State Machines

**Document Identifier**: `DOC-03-DOMAIN-AND-DATABASE`  
**Classification**: Normative Database & Domain Specification  
**Status**: APPROVED  

---

### 1. Domain Entity-Relationship Overview

The core banking domain centers on the immutable relationship between legal customers, branch organizations, deposit accounts, and the double-entry general ledger. Below is the high-level entity relationship structure:

```mermaid
erDiagram
    BRANCH ||--o{ STAFF_USER : employs
    BRANCH ||--o{ VAULT : houses
    VAULT ||--o{ TILL : supplies
    BRANCH ||--o{ ACCOUNT : holds
    
    CUSTOMER ||--o{ KYC_DOCUMENT : provides
    CUSTOMER ||--o{ CUSTOMER_RELATIONSHIP : relates
    CUSTOMER ||--o{ ACCOUNT : owns
    
    PRODUCT ||--o{ INTEREST_SLAB : defines
    PRODUCT ||--o{ ACCOUNT : instantiates
    
    ACCOUNT ||--o{ AMOUNT_HOLD : encumbers
    ACCOUNT ||--o{ LIEN : pledges
    ACCOUNT ||--o{ CHEQUE_BOOK : issues
    ACCOUNT ||--o{ STANDING_INSTRUCTION : authorizes
    ACCOUNT ||--o{ FIXED_DEPOSIT : deposits
    ACCOUNT ||--o{ RECURRING_DEPOSIT : schedules
    
    ACCOUNT ||--o{ POSTING_LEG : records
    JOURNAL_ENTRY ||--|{ POSTING_LEG : contains
    GL_ACCOUNT ||--o{ POSTING_LEG : classifies
    
    EOD_BATCH_RUN ||--|{ EOD_STEP_EXECUTION : executes
    CLEARING_BATCH ||--o{ INTERBANK_TRANSFER : settles
    AML_ALERT ||--o{ AML_CASE : investigates
```

---

### 2. Standardized Chart of Accounts (COA)

The General Ledger operates on a standardized 6-digit numbering scheme categorized into five fundamental financial classes. All control accounts and operational clearing accounts are predefined:

| Account Number | Account Name | Category | Normal Balance | Description |
|---|---|---|---|---|
| **100000 - 199999** | **ASSET ACCOUNTS** | Asset | Debit | Resources owned by or owed to the bank |
| `101001` | Central Vault Cash | Asset | Debit | Physical currency held in branch main vaults |
| `101002` | Teller Till Cash | Asset | Debit | Physical currency held in active teller cash drawers |
| `102001` | Central Bank Settlement (Reserve) | Asset | Debit | Operational settlement reserve at simulated Central Bank |
| `102002` | Clearing House Settlement (Nostro) | Asset | Debit | Net settlement receivable from inter-bank clearing |
| `103001` | Cheques in Transit / Clearing Clearing | Asset | Debit | Float account for outward cheques awaiting realization |
| `104001` | Overdraft Loans (Current Accounts) | Asset | Debit | Aggregate debit balance of customer overdraft facilities |
| `105001` | Accrued Interest Receivable (Overdrafts) | Asset | Debit | Interest earned but not yet capitalized on overdrafts |
| **200000 - 299999** | **LIABILITY ACCOUNTS** | Liability | Credit | Obligations owed by the bank to depositors/creditors |
| `201001` | Savings Deposit Control Account | Liability | Credit | Aggregate customer savings deposit subledger control |
| `201002` | Current Deposit Control Account | Liability | Credit | Aggregate customer current deposit subledger control |
| `201003` | Fixed Deposit Control Account | Liability | Credit | Aggregate customer term deposit principal control |
| `201004` | Recurring Deposit Control Account | Liability | Credit | Aggregate customer recurring deposit principal control |
| `202001` | Accrued Interest Payable (Savings) | Liability | Credit | Interest expense accrued daily, awaiting capitalization |
| `202002` | Accrued Interest Payable (Term Deposits) | Liability | Credit | Term deposit interest accrued daily, awaiting maturity |
| `203001` | Statutory Withholding Tax Payable (TDS) | Liability | Credit | Tax deducted from interest, held for government remittance |
| `204001` | Inter-Bank Inward Clearing Suspense | Liability | Credit | Float account for inward clearing funds awaiting posting |
| `204002` | General Operational Suspense Account | Liability | Credit | Temporary parking for unallocated or disputed transactions |
| **300000 - 399999** | **EQUITY ACCOUNTS** | Equity | Credit | Net residual ownership capital and retained earnings |
| `301001` | Share Capital | Equity | Credit | Contributed statutory equity capital of the institution |
| `302001` | Retained Earnings | Equity | Credit | Cumulative undistributed net income from prior years |
| `303001` | Current Year P&L Summary | Equity | Credit | Net income or loss generated during current fiscal period |
| **400000 - 499999** | **REVENUE / INCOME ACCOUNTS** | Revenue | Credit | Operating income earned by the bank |
| `401001` | Overdraft Interest Income | Revenue | Credit | Interest charged to customer overdraft facilities |
| `402001` | Account Maintenance Fee Income | Revenue | Credit | Monthly and periodic ledger maintenance fee charges |
| `402002` | Remittance & Transfer Fee Income | Revenue | Credit | Fees collected on inter-bank transfers and counter drafts |
| `402003` | Cheque Service Charges & Bounce Fees | Revenue | Credit | Fees charged for cheque books and returned cheques |
| `402004` | Premature Deposit Liquidation Penalties | Revenue | Credit | Penalties assessed on early withdrawal of fixed deposits |
| **500000 - 599999** | **EXPENSE ACCOUNTS** | Expense | Debit | Operating costs and expenses incurred by the bank |
| `501001` | Interest Expense - Savings Accounts | Expense | Debit | Daily interest accrued and paid on savings balances |
| `501002` | Interest Expense - Fixed Deposits | Expense | Debit | Daily interest accrued and paid on fixed term deposits |
| `501003` | Interest Expense - Recurring Deposits | Expense | Debit | Daily interest accrued and paid on recurring deposits |
| `502001` | Clearing House Processing Expenses | Expense | Debit | Fees paid to clearing networks for transaction routing |
| `503001` | Cash Transportation & Vault Insurance | Expense | Debit | Operational cash handling and branch insurance costs |

---

### 3. Normative Flyway SQL Migrations (V1 - V17)

All database tables are authored as strict PostgreSQL 17 DDL migrations. Primary keys use `BIGSERIAL` or `VARCHAR`, monetary amounts are strictly `BIGINT` minor units, timestamps are `TIMESTAMPTZ` (UTC), and integrity constraints are explicitly declared.

#### V1: Organization, Branches, Tills, Vaults, and System Business Date
```sql
-- V1__organization_and_business_date.sql
CREATE TABLE system_business_date (
    id BIGSERIAL PRIMARY KEY,
    current_business_date DATE NOT NULL,
    system_status VARCHAR(32) NOT NULL DEFAULT 'OPEN', -- OPEN, EOD_PROCESSING, CLOSED
    previous_business_date DATE,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(64) NOT NULL DEFAULT 'SYSTEM'
);

INSERT INTO system_business_date (current_business_date, system_status, previous_business_date)
VALUES ('2026-10-24', 'OPEN', '2026-10-23');

CREATE TABLE branch (
    id BIGSERIAL PRIMARY KEY,
    branch_code VARCHAR(16) NOT NULL UNIQUE,
    branch_name VARCHAR(128) NOT NULL,
    address_line1 VARCHAR(255) NOT NULL,
    address_line2 VARCHAR(255),
    city VARCHAR(64) NOT NULL,
    postal_code VARCHAR(16) NOT NULL,
    country_code VARCHAR(3) NOT NULL DEFAULT 'USA',
    phone_number VARCHAR(32) NOT NULL,
    email VARCHAR(128) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE vault (
    id BIGSERIAL PRIMARY KEY,
    branch_id BIGINT NOT NULL REFERENCES branch(id),
    vault_name VARCHAR(64) NOT NULL,
    gl_account_number VARCHAR(16) NOT NULL, -- 101001
    current_balance BIGINT NOT NULL DEFAULT 0, -- Minor units
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE till (
    id BIGSERIAL PRIMARY KEY,
    branch_id BIGINT NOT NULL REFERENCES branch(id),
    till_code VARCHAR(32) NOT NULL UNIQUE,
    gl_account_number VARCHAR(16) NOT NULL, -- 101002
    current_balance BIGINT NOT NULL DEFAULT 0, -- Minor units
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    assigned_user_id BIGINT, -- Bound during shift
    is_open BOOLEAN NOT NULL DEFAULT FALSE,
    opened_at TIMESTAMPTZ,
    closed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE holiday_calendar (
    id BIGSERIAL PRIMARY KEY,
    holiday_date DATE NOT NULL UNIQUE,
    holiday_name VARCHAR(128) NOT NULL,
    is_annual_recurring BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_till_branch ON till(branch_id);
CREATE INDEX idx_holiday_date ON holiday_calendar(holiday_date);
```

#### V2: Identity, RBAC, 2FA, Refresh Tokens, and Audit Logging
```sql
-- V2__identity_and_audit.sql
CREATE TABLE role (
    id BIGSERIAL PRIMARY KEY,
    role_name VARCHAR(64) NOT NULL UNIQUE,
    description VARCHAR(255) NOT NULL,
    is_system_role BOOLEAN NOT NULL DEFAULT TRUE
);

INSERT INTO role (role_name, description) VALUES
('ROLE_TELLER', 'Teller cashier performing cash, cheque, and till operations'),
('ROLE_CUSTOMER_SERVICE', 'Customer service representative managing CIF and account opening maker'),
('ROLE_BRANCH_MANAGER', 'Branch manager checker, authorizer, and branch day operator'),
('ROLE_OPERATIONS', 'Back-office operations officer managing EOD, clearing, and scheduler'),
('ROLE_FINANCE', 'Finance officer managing GL, chart of accounts, and financial statements'),
('ROLE_COMPLIANCE_OFFICER', 'Compliance officer managing AML, CTRs, PEP/sanctions, and cases'),
('ROLE_AUDITOR', 'Read-only internal auditor across all transactions and logs'),
('ROLE_ADMIN', 'System administrator managing users, branches, and system parameters'),
('ROLE_CUSTOMER', 'External retail and corporate internet banking customer');

CREATE TABLE staff_user (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(64) NOT NULL UNIQUE,
    email VARCHAR(128) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    first_name VARCHAR(64) NOT NULL,
    last_name VARCHAR(64) NOT NULL,
    branch_id BIGINT NOT NULL REFERENCES branch(id),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    is_locked BOOLEAN NOT NULL DEFAULT FALSE,
    failed_login_attempts INT NOT NULL DEFAULT 0,
    totp_secret VARCHAR(128),
    totp_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    last_login_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE staff_user_role (
    user_id BIGINT NOT NULL REFERENCES staff_user(id) ON DELETE CASCADE,
    role_id BIGINT NOT NULL REFERENCES role(id) ON DELETE CASCADE,
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE refresh_token (
    id BIGSERIAL PRIMARY KEY,
    token_hash VARCHAR(128) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL REFERENCES staff_user(id) ON DELETE CASCADE,
    family_id VARCHAR(64) NOT NULL,
    is_revoked BOOLEAN NOT NULL DEFAULT FALSE,
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE audit_log (
    id BIGSERIAL PRIMARY KEY,
    event_timestamp TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    user_id BIGINT,
    username VARCHAR(64) NOT NULL,
    role_name VARCHAR(64) NOT NULL,
    branch_code VARCHAR(16),
    ip_address VARCHAR(45) NOT NULL,
    user_agent VARCHAR(255),
    action VARCHAR(64) NOT NULL,
    entity_type VARCHAR(64) NOT NULL,
    entity_id VARCHAR(64),
    old_state JSONB,
    new_state JSONB,
    status VARCHAR(16) NOT NULL DEFAULT 'SUCCESS'
);

CREATE INDEX idx_staff_user_branch ON staff_user(branch_id);
CREATE INDEX idx_refresh_token_family ON refresh_token(family_id);
CREATE INDEX idx_audit_log_timestamp ON audit_log(event_timestamp);
CREATE INDEX idx_audit_log_entity ON audit_log(entity_type, entity_id);
```

#### V3: Customer Information File (CIF), KYC, Signatories, and Blacklists
```sql
-- V3__customer_cif_and_kyc.sql
CREATE TABLE customer (
    id BIGSERIAL PRIMARY KEY,
    cif_number VARCHAR(32) NOT NULL UNIQUE,
    customer_type VARCHAR(16) NOT NULL, -- INDIVIDUAL, JOINT, BUSINESS
    first_name VARCHAR(64),
    middle_name VARCHAR(64),
    last_name VARCHAR(64),
    business_legal_name VARCHAR(255),
    date_of_birth_or_inc DATE NOT NULL,
    tax_identifier VARCHAR(64) NOT NULL, -- Encrypted at application layer
    national_id_number VARCHAR(64) NOT NULL, -- Encrypted at application layer
    email VARCHAR(128) NOT NULL,
    phone_number VARCHAR(32) NOT NULL,
    address_line1 VARCHAR(255) NOT NULL,
    address_line2 VARCHAR(255),
    city VARCHAR(64) NOT NULL,
    postal_code VARCHAR(16) NOT NULL,
    country_code VARCHAR(3) NOT NULL DEFAULT 'USA',
    kyc_status VARCHAR(32) NOT NULL DEFAULT 'PENDING', -- PENDING, VERIFIED, REJECTED, EXPIRED
    risk_rating VARCHAR(16) NOT NULL DEFAULT 'LOW', -- LOW, MEDIUM, HIGH, PEP
    home_branch_id BIGINT NOT NULL REFERENCES branch(id),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE kyc_document (
    id BIGSERIAL PRIMARY KEY,
    customer_id BIGINT NOT NULL REFERENCES customer(id) ON DELETE CASCADE,
    document_type VARCHAR(32) NOT NULL, -- PASSPORT, NATIONAL_ID, DRIVERS_LICENSE, UTILITY_BILL, TAX_CERTIFICATE
    document_reference_number VARCHAR(128) NOT NULL,
    document_file_path VARCHAR(255) NOT NULL,
    verification_status VARCHAR(32) NOT NULL DEFAULT 'PENDING', -- PENDING, VERIFIED, REJECTED
    verified_by_user_id BIGINT REFERENCES staff_user(id),
    verified_at TIMESTAMPTZ,
    expires_at DATE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE customer_relationship (
    id BIGSERIAL PRIMARY KEY,
    customer_id BIGINT NOT NULL REFERENCES customer(id) ON DELETE CASCADE,
    related_cif_id BIGINT REFERENCES customer(id),
    relationship_type VARCHAR(32) NOT NULL, -- SIGNATORY, NOMINEE, GUARDIAN, BENEFICIAL_OWNER
    full_name VARCHAR(128) NOT NULL,
    identity_document_ref VARCHAR(128),
    allocation_percentage NUMERIC(5,2), -- For nominees: 100.00%
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE blacklist (
    id BIGSERIAL PRIMARY KEY,
    entity_name VARCHAR(255) NOT NULL,
    identity_number VARCHAR(128),
    reason VARCHAR(255) NOT NULL,
    source VARCHAR(64) NOT NULL DEFAULT 'INTERNAL', -- INTERNAL, OFAC, UN, LAW_ENFORCEMENT
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_customer_cif ON customer(cif_number);
CREATE INDEX idx_customer_kyc ON customer(kyc_status);
CREATE INDEX idx_customer_tax ON customer(tax_identifier);
CREATE INDEX idx_blacklist_name ON blacklist(entity_name);
```

#### V4: General Ledger Chart of Accounts
```sql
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

-- Seed standardized chart of accounts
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
```

#### V5: Product Factory and Interest Slabs
```sql
-- V5__product_factory.sql
CREATE TABLE product (
    id BIGSERIAL PRIMARY KEY,
    product_code VARCHAR(16) NOT NULL UNIQUE,
    product_name VARCHAR(128) NOT NULL,
    product_type VARCHAR(32) NOT NULL, -- SAVINGS, CURRENT, FIXED_DEPOSIT, RECURRING_DEPOSIT
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    gl_control_account_number VARCHAR(16) NOT NULL REFERENCES gl_account(gl_code),
    interest_expense_gl_number VARCHAR(16) REFERENCES gl_account(gl_code),
    interest_payable_gl_number VARCHAR(16) REFERENCES gl_account(gl_code),
    day_count_convention VARCHAR(16) NOT NULL DEFAULT 'ACTUAL_365', -- ACTUAL_365, ACTUAL_360, THIRTY_360
    compounding_frequency VARCHAR(16) NOT NULL DEFAULT 'MONTHLY', -- DAILY, MONTHLY, QUARTERLY, MATURITY
    minimum_balance BIGINT NOT NULL DEFAULT 0, -- Minor units
    dormancy_days INT NOT NULL DEFAULT 730, -- 2 years
    is_overdraft_allowed BOOLEAN NOT NULL DEFAULT FALSE,
    max_overdraft_limit BIGINT NOT NULL DEFAULT 0,
    tds_rate_percentage NUMERIC(5,2) NOT NULL DEFAULT 10.00,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE rate_version (
    id BIGSERIAL PRIMARY KEY,
    product_id BIGINT NOT NULL REFERENCES product(id) ON DELETE CASCADE,
    version_number INT NOT NULL,
    effective_from DATE NOT NULL,
    effective_to DATE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (product_id, version_number)
);

CREATE TABLE interest_slab (
    id BIGSERIAL PRIMARY KEY,
    rate_version_id BIGINT NOT NULL REFERENCES rate_version(id) ON DELETE CASCADE,
    tier_number INT NOT NULL,
    from_balance BIGINT NOT NULL, -- Minor units
    to_balance BIGINT, -- NULL indicates infinity
    annual_rate_percentage NUMERIC(7,4) NOT NULL, -- e.g. 3.5000%
    is_progressive BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE INDEX idx_rate_version_product ON rate_version(product_id, effective_from);
CREATE INDEX idx_interest_slab_version ON interest_slab(rate_version_id);
```

#### V6: Account Lifecycle and Maker-Checker Framework
```sql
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
```

#### V7: Immutable Double-Entry Posting Engine
```sql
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
```

#### V8: Holds, Liens, and Limits
```sql
-- V8__holds_liens_and_limits.sql
CREATE TABLE amount_hold (
    id BIGSERIAL PRIMARY KEY,
    hold_reference VARCHAR(64) NOT NULL UNIQUE,
    account_id BIGINT NOT NULL REFERENCES account(id),
    hold_amount BIGINT NOT NULL,
    reason VARCHAR(255) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE', -- ACTIVE, RELEASED, EXPIRED, SETTLED
    expires_at TIMESTAMPTZ,
    created_by VARCHAR(64) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    released_at TIMESTAMPTZ,
    CONSTRAINT chk_positive_hold CHECK (hold_amount > 0)
);

CREATE TABLE lien (
    id BIGSERIAL PRIMARY KEY,
    lien_reference VARCHAR(64) NOT NULL UNIQUE,
    account_id BIGINT NOT NULL REFERENCES account(id),
    lien_amount BIGINT NOT NULL,
    beneficiary_name VARCHAR(128) NOT NULL,
    legal_order_number VARCHAR(128),
    reason VARCHAR(255) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE', -- ACTIVE, LIFTED
    created_by VARCHAR(64) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    lifted_at TIMESTAMPTZ,
    CONSTRAINT chk_positive_lien CHECK (lien_amount > 0)
);

CREATE TABLE channel_limit (
    id BIGSERIAL PRIMARY KEY,
    product_id BIGINT NOT NULL REFERENCES product(id),
    channel VARCHAR(32) NOT NULL, -- TELLER, INTERNET_BANKING, ATM, POS
    max_single_transaction_amount BIGINT NOT NULL,
    daily_cumulative_limit BIGINT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_amount_hold_account ON amount_hold(account_id, status);
CREATE INDEX idx_lien_account ON lien(account_id, status);
```

#### V9: Cheque Management
```sql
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
```

#### V10: Term Deposits (Fixed & Recurring Deposits)
```sql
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
```

#### V11: Standing Instructions
```sql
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
```

#### V12: Fee Schedules and Charges
```sql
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
```

#### V13: End-of-Day (EOD) Batch Pipeline
```sql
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
```

#### V14: Inter-Bank Clearing (NEFT/RTGS Simulation)
```sql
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
```

#### V15: Anti-Money Laundering (AML) and Compliance
```sql
-- V15__aml_and_compliance.sql
CREATE TABLE aml_alert (
    id BIGSERIAL PRIMARY KEY,
    alert_reference VARCHAR(64) NOT NULL UNIQUE,
    customer_id BIGINT NOT NULL REFERENCES customer(id),
    account_id BIGINT REFERENCES account(id),
    alert_type VARCHAR(64) NOT NULL, -- CTR_THRESHOLD, STRUCTURING_PATTERN, VELOCITY_BREACH, SANCTIONS_MATCH
    severity VARCHAR(16) NOT NULL DEFAULT 'MEDIUM', -- LOW, MEDIUM, HIGH, CRITICAL
    trigger_details JSONB NOT NULL,
    business_date DATE NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'OPEN', -- OPEN, UNDER_REVIEW, ESCALATED, CLOSED_FALSE_POSITIVE, SAR_FILED
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE aml_case (
    id BIGSERIAL PRIMARY KEY,
    case_reference VARCHAR(64) NOT NULL UNIQUE,
    aml_alert_id BIGINT NOT NULL REFERENCES aml_alert(id),
    assigned_officer_id BIGINT REFERENCES staff_user(id),
    status VARCHAR(32) NOT NULL DEFAULT 'INVESTIGATING', -- INVESTIGATING, ESCALATED, SAR_FILED, CLOSED_NO_ACTION
    investigation_notes TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    closed_at TIMESTAMPTZ
);

CREATE TABLE ctr_record (
    id BIGSERIAL PRIMARY KEY,
    transaction_reference VARCHAR(64) NOT NULL UNIQUE,
    customer_id BIGINT NOT NULL REFERENCES customer(id),
    cash_amount BIGINT NOT NULL,
    transaction_type VARCHAR(16) NOT NULL, -- DEPOSIT, WITHDRAWAL
    business_date DATE NOT NULL,
    filed_status VARCHAR(32) NOT NULL DEFAULT 'GENERATED', -- GENERATED, FILED, ARCHIVED
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_aml_alert_status ON aml_alert(status);
```

#### V16: Transactional Outbox and Notifications
```sql
-- V16__transactional_outbox.sql
CREATE TABLE outbox_event (
    id BIGSERIAL PRIMARY KEY,
    event_id VARCHAR(64) NOT NULL UNIQUE,
    aggregate_type VARCHAR(64) NOT NULL,
    aggregate_id VARCHAR(64) NOT NULL,
    event_type VARCHAR(64) NOT NULL,
    payload JSONB NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING', -- PENDING, PUBLISHED, FAILED
    retry_count INT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    published_at TIMESTAMPTZ
);

CREATE TABLE dev_notification (
    id BIGSERIAL PRIMARY KEY,
    recipient VARCHAR(128) NOT NULL,
    channel VARCHAR(16) NOT NULL, -- SMS, EMAIL
    subject VARCHAR(255),
    message_content TEXT NOT NULL,
    sent_status VARCHAR(16) NOT NULL DEFAULT 'SENT',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_outbox_pending ON outbox_event(status, retry_count);
```

#### V17: Reconciliation Engine
```sql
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
```

---

### 4. Domain State Machine Specifications

Every state machine in `atm-core-banking` is strictly deterministic. Transitions are validated within domain entities and reject invalid requests:

#### 4.1 Account Lifecycle State Machine
```mermaid
stateDiagram-v2
    [*] --> DRAFT : Create Request
    DRAFT --> PENDING_APPROVAL : Submit to Maker-Checker
    PENDING_APPROVAL --> ACTIVE : Checker Approves
    PENDING_APPROVAL --> DRAFT : Checker Rejects
    
    ACTIVE --> DORMANT : Inactivity > 730 Days (EOD)
    DORMANT --> ACTIVE : Customer KYC + Counter Verification
    
    ACTIVE --> FROZEN : Court Order / Sanctions Hit
    FROZEN --> ACTIVE : Compliance Release
    
    ACTIVE --> POST_NO_DEBIT : Overdraft Default / Risk Alert
    POST_NO_DEBIT --> ACTIVE : Risk Remediation
    
    ACTIVE --> CLOSED : Balance Zero + Final Settlement
    CLOSED --> [*]
```

#### 4.2 Maker-Checker Approval State Machine
```mermaid
stateDiagram-v2
    [*] --> PENDING : Maker Submits Request
    PENDING --> APPROVED : Checker Authorizes (Maker != Checker)
    PENDING --> REJECTED : Checker Declines with Reason
    PENDING --> CANCELLED : Maker Cancels Request
    APPROVED --> [*]
    REJECTED --> [*]
    CANCELLED --> [*]
```

#### 4.3 Cheque Leaf Lifecycle State Machine
```mermaid
stateDiagram-v2
    [*] --> UNUSED : Cheque Book Issued
    UNUSED --> PRESENTED : Deposited at Teller
    PRESENTED --> CLEARED : Funds Transferred via Posting
    PRESENTED --> BOUNCED : Insufficient Funds / Signature Mismatch
    UNUSED --> STOPPED : Customer Stops Payment Order
    STOPPED --> [*]
    CLEARED --> [*]
    BOUNCED --> [*]
```

#### 4.4 Fixed Deposit Lifecycle State Machine
```mermaid
stateDiagram-v2
    [*] --> ACTIVE : Principal Deposited
    ACTIVE --> MATURED : Maturity Date Reached in EOD
    MATURED --> ACTIVE : Auto-Renew Instruction Executed
    ACTIVE --> LIQUIDATED_PREMATURE : Early Liquidation with Penalty
    MATURED --> CLOSED : Payout to Savings Account
    LIQUIDATED_PREMATURE --> CLOSED : Net Principal + Penalty Interest Paid
    CLOSED --> [*]
```
