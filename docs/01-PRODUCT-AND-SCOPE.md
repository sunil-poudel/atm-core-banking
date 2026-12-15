# ATM-Core-Banking: Product Definition & Scope Specification
## Vision, Personas, Customer Journeys, MoSCoW Scope, NFRs, and Definition of Done

**Document Identifier**: `DOC-01-PRODUCT-AND-SCOPE`  
**Classification**: Normative Product Specification  
**Status**: APPROVED  

---

### 1. Vision and Product Mission

The modern financial sector demands core banking platforms that guarantee absolute mathematical accuracy, continuous auditability, low operational latency, and resilient concurrency controls without the sprawling complexity and licensing overhead of legacy mainframe systems. 

**ATM-Core-Banking** is an autonomous, production-grade Core Banking System (CBS) engineered for community banks, credit unions, and microfinance institutions. It delivers an end-to-end financial operations engine encompassing:
1. **Centralized Customer Information Files (CIF)** with multi-tier KYC workflows and document lifecycle management.
2. **Flexible Deposit Product Factory** supporting Savings, Current Accounts with managed overdrafts, Fixed Deposits (cumulative and periodic payout), and Recurring Deposits with tiered interest slabs.
3. **Double-Entry General Ledger (GL)** operating under strict immutable append-only constraints, balanced journals, and subledger-to-GL automated reconciliation.
4. **Deterministic Transaction Processing Engine** enforcing pessimistic concurrency control, idempotency key guarantees, value-dating vs posting-dating, and multi-channel limits.
5. **Maker-Checker Dual Control Framework** ensuring segregation of duties across all high-risk administrative, configuration, and monetary workflows.
6. **Business-Date Aware End-of-Day (EOD) Pipeline** offering restartable, idempotent steps for daily balance accrual, capitalization, tax withholding, and day roll.
7. **Compliance & Financial Crime Suite** incorporating statutory Currency Transaction Reporting (CTR), structuring pattern detection, and PEP/sanctions screening.
8. **Multi-Experience Portals** delivering dedicated, accessible, and responsive Angular user experiences for Branch Tellers, Operations Staff, and Internet Banking Customers.

---

### 2. Stakeholder Personas and User Archetypes

```mermaid
mindmap
  root((ATM-Core-Banking<br/>Personas))
    Branch Staff
      Teller Priya
      CSR Carlos
      Branch Manager Marcus
    Back-Office Staff
      Operations Officer Elena
      Finance Officer David
      Compliance Officer Sarah
      System Admin Alex
      Internal Auditor Rachel
    Customers & Channels
      Retail Customer Anita
      Corporate Signatory Vikram
      External Switch Gateway
```

#### 2.1 Branch Operations Personas

##### Persona 1: Priya Sharma – Branch Teller / Cashier
- **Role Code**: `ROLE_TELLER`
- **Location**: Downtown Metro Branch (`BR001`)
- **Objectives**: Rapid, error-free counter transactions; instant till balance verification; seamless cash deposit and withdrawal processing; customer signature verification.
- **Pain Points**: Reconciling till discrepancies at end-of-day; slow system response times causing customer queues; accidental balance overdraws.
- **Key Workflows**:
  - Open Till at start of shift with cash verification from branch vault.
  - Cash deposit to savings/current accounts with physical currency denomination tracking.
  - Cash withdrawal with automated available balance checking and daily counter limit verification.
  - Inward cheque deposit with physical leaf scanning and voucher generation.
  - Close Till at end of shift with automated variance calculation against till ledger.

##### Persona 2: Carlos Mendez – Customer Service Representative (CSR)
- **Role Code**: `ROLE_CUSTOMER_SERVICE`
- **Location**: Downtown Metro Branch (`BR001`)
- **Objectives**: Onboard new retail and SME customers smoothly; collect and verify KYC documentation; initiate deposit account opening workflows; issue debit mandates and cheque books.
- **Pain Points**: Re-entering customer data; dealing with rejected KYC documents; tracking pending approvals across managers.
- **Key Workflows**:
  - CIF creation for individuals, joint holders, and business entities.
  - KYC document capture, identity number recording, and verification status submission.
  - Account opening initiation (Maker) for savings, current, and term deposit products.
  - Beneficiary setup and standing instruction registration.
  - Maintenance requests (address update, phone change, mandate revision).

##### Persona 3: Marcus Vance – Branch Manager
- **Role Code**: `ROLE_BRANCH_MANAGER`
- **Location**: Downtown Metro Branch (`BR001`)
- **Objectives**: Ensure compliance with branch operating limits; authorize high-value cash transactions and maker requests; oversee branch day-open and day-close.
- **Pain Points**: Managing authorization bottlenecks during peak hours; ensuring no dual-control violations occur; managing vault liquidity.
- **Key Workflows**:
  - Maker-Checker Approval Inbox: Reviewing and approving/rejecting account opening, limit overrides, and fee waivers submitted by CSRs and Tellers.
  - Vault-to-Till and Till-to-Vault cash transfer authorizations.
  - Branch Day-Open (confirming overnight batch cleared) and Branch Day-Close (confirming all tills balanced and closed).
  - High-value counter transaction supervisor overrides.

---

#### 2.2 Back-Office and Compliance Personas

##### Persona 4: Elena Rostova – Operations & Clearing Officer
- **Role Code**: `ROLE_OPERATIONS`
- **Location**: Central Operations Center (`HQ001`)
- **Objectives**: Timely execution and monitoring of End-of-Day (EOD) batch cycles; smooth processing of inward/outward inter-bank clearing cycles; handling exceptions in standing instructions.
- **Pain Points**: Batch job failures blocking day roll; missing clearing settlement deadlines; manual file reconciliation.
- **Key Workflows**:
  - Monitoring the 12-stage EOD batch pipeline and investigating step execution failures.
  - Triggering restartable EOD step retries following data correction.
  - Generating and transmitting outward clearing settlement batches (NEFT/RTGS format).
  - Importing and processing inward clearing settlement and return files.
  - Resolving failed standing instruction transfers.

##### Persona 5: David Chen – Finance & Accounting Officer
- **Role Code**: `ROLE_FINANCE`
- **Location**: Central Finance Division (`HQ001`)
- **Objectives**: Accurate financial reporting; maintaining an immaculate General Ledger chart of accounts; ensuring subledger-to-GL zero-variance control; statutory tax deduction management.
- **Pain Points**: Unbalanced journal entries; manual suspense account reconciliation; complex interest accrual verification.
- **Key Workflows**:
  - Maintaining General Ledger hierarchy and account configurations.
  - Daily inspection of Trial Balance, Balance Sheet, and Profit & Loss reports.
  - Reviewing automated Subledger-to-GL Reconciliation reports and investigating suspense account balances.
  - Auditing Tax Deducted at Source (TDS) withholdings and scheduling statutory remittances.

##### Persona 6: Sarah Jenkins – Compliance & AML Officer
- **Role Code**: `ROLE_COMPLIANCE_OFFICER`
- **Location**: Risk & Compliance Division (`HQ001`)
- **Objectives**: Preventing illicit financial flows; identifying structuring activities; maintaining sanctions and PEP screening lists; investigating suspicious transaction reports.
- **Pain Points**: High false-positive rates; fragmented customer transaction histories; meeting strict regulatory reporting deadlines.
- **Key Workflows**:
  - Reviewing automated Currency Transaction Reports (CTR) for transactions exceeding threshold limits.
  - Investigating algorithmic structuring alerts (smurfing patterns across multiple transactions).
  - Adjudicating PEP and sanctions screening matches during customer onboarding.
  - Managing the AML Case Management lifecycle (Escalate, Request Information, File SAR, Dismiss).

##### Persona 7: Alex Mercer – System Administrator
- **Role Code**: `ROLE_ADMIN`
- **Location**: Technology & Infrastructure Operations (`HQ001`)
- **Objectives**: System reliability, staff user lifecycle management, role-permission provisioning, branch master data configuration, holiday calendar maintenance.
- **Pain Points**: Accidental privilege escalation; downtime during maintenance; tracking unauthorized user modifications.
- **Key Workflows**:
  - Provisioning staff credentials, assigning RBAC roles, and configuring multi-factor authentication (TOTP).
  - Managing branch metadata and working holiday calendars.
  - Configuring core product parameters (base fees, interest tiers).
  - Monitoring system metrics, database connection pools, and Actuator health probes.

##### Persona 8: Rachel Adams – Internal Auditor
- **Role Code**: `ROLE_AUDITOR`
- **Location**: Internal Audit Division (`HQ001`)
- **Objectives**: Independent verification of financial controls, security policies, and regulatory compliance.
- **Key Workflows**:
  - Complete read-only inspection of immutable audit logs, journal entries, and account statements.
  - Verifying segregation of duties across Maker-Checker histories.
  - Validating that no journal entry has ever been deleted or modified in place.

---

#### 2.3 Customer and Channel Personas

##### Persona 9: Anita Patel – Retail Banking Customer
- **Role Code**: `ROLE_CUSTOMER`
- **Objectives**: Frictionless self-service banking; 24/7 access to account balances and statements; instant internal and inter-bank transfers; digital fixed deposit creation.
- **Key Workflows**:
  - Secure login with password and TOTP 2FA.
  - Real-time balance inquiry and download of PDF/CSV account statements.
  - Initiating fund transfers to saved beneficiaries with OTP step-up authentication.
  - Booking a Fixed Deposit with automated interest slab calculation and maturity selection.
  - Requesting a new cheque book.

##### Persona 10: External Channel Switch / ATM Partner
- **Role Code**: `CHANNEL_PARTNER`
- **Integration**: Machine-to-Machine REST API via HMAC-SHA256 authenticated gateway.
- **Objectives**: Sub-50ms balance inquiries; guaranteed idempotent cash withdrawal debits; real-time reversal processing.

---

### 3. Detailed End-to-End User Journeys

#### Journey 1: Customer Onboarding and Maker-Checker Account Opening
```mermaid
sequenceDiagram
    autonumber
    actor CSR as Carlos (CSR / Maker)
    actor BM as Marcus (Manager / Checker)
    participant API as Staff API Gateway
    participant CIF as Customer Service
    participant ACC as Account Service
    participant DB as PostgreSQL 17

    CSR->>API: POST /api/v1/customers (Individual CIF Data + KYC Docs)
    API->>CIF: Create Customer Record (Status: PENDING_KYC)
    CIF->>DB: INSERT customer, documents
    CSR->>API: POST /api/v1/customers/{id}/kyc/verify (Review Docs)
    API->>CIF: Update Customer Status to ACTIVE
    
    CSR->>API: POST /api/v1/maker-checker/requests (Create SAVINGS Account Opening Request)
    API->>ACC: Create Account in DRAFT, create ApprovalRequest (PENDING)
    ACC->>DB: INSERT account (DRAFT), INSERT maker_checker_request
    
    BM->>API: GET /api/v1/maker-checker/requests?status=PENDING
    API-->>BM: Return pending requests list
    BM->>API: POST /api/v1/maker-checker/requests/{id}/approve
    Note over BM,ACC: Enforce Maker != Checker check
    API->>ACC: Finalize Account Opening
    ACC->>ACC: Generate Account Number (Branch+Product+Seq+Luhn)
    ACC->>DB: UPDATE account SET status = 'ACTIVE', account_number = '...'
    ACC-->>API: 200 OK (Account Activated)
```

#### Journey 2: Teller Counter Cash Deposit & Balanced Journal Posting
```mermaid
sequenceDiagram
    autonumber
    actor Teller as Priya (Teller)
    participant API as Staff API Gateway
    participant POS as Posting Engine
    participant DB as PostgreSQL 17

    Teller->>API: POST /api/v1/teller/transactions/deposit
    Note over Teller,API: Header: Idempotency-Key: uuid-v4<br/>Payload: {accountId, amountMinor: 50000, denominationList}
    API->>POS: Execute Cash Deposit Transaction
    POS->>DB: SELECT account FOR UPDATE (Pessimistic Lock)
    POS->>DB: Verify Account Status == ACTIVE (not Frozen / PND)
    POS->>POS: Construct Balanced Journal Entry
    Note over POS: Leg 1: DR Asset GL 101002 (Till Cash) $500.00<br/>Leg 2: CR Liability GL 201001 (Savings Control) $500.00
    POS->>DB: INSERT journal_entry, INSERT postings (Leg 1, Leg 2)
    POS->>DB: UPDATE account SET ledger_balance = ledger_balance + 50000
    POS->>DB: UPDATE teller_till SET current_balance = current_balance + 50000
    POS->>DB: INSERT outbox_event (TransactionPostedEvent)
    API-->>Teller: 201 Created {transactionReference, newBalance: $5,250.00}
```

#### Journey 3: Inter-Bank Outward Transfer with Clearing House Simulation
```mermaid
sequenceDiagram
    autonumber
    actor Cust as Anita (Customer)
    participant Web as Internet Banking
    participant API as Customer API
    participant POS as Posting Engine
    participant CLEAR as Clearing Adapter
    participant CH as Simulated Clearing House

    Cust->>Web: Initiate Transfer ($2,000.00 to External Bank)
    Web->>API: POST /api/v1/customer/transfers/interbank (with Idempotency-Key)
    API->>Web: 403 Forbidden (Step-Up Required: OTP sent to dev outbox)
    Cust->>Web: Enter 6-digit OTP
    Web->>API: POST /api/v1/customer/transfers/interbank (with X-Step-Up-OTP)
    API->>POS: Process Outward Clearing Debit
    Note over POS: Lock Customer Account<br/>Validate Available Balance >= $2,000.00<br/>Post Journal: DR Customer Account / CR Inter-Bank Clearing GL
    POS-->>API: Debit Successful, Transfer Status: PENDING_CLEARING
    
    Note over CLEAR,CH: EOD / Scheduled Clearing Cutoff Window
    CLEAR->>CH: Transmit Outward Settlement File (Batch XML/JSON)
    CH-->>CLEAR: Acknowledge Batch (Status: SETTLED)
    CLEAR->>POS: Post Settlement Journal: DR Inter-Bank Clearing GL / CR Nostro/Settlement Asset GL
    CLEAR->>API: Update Transfer Status to COMPLETED
```

#### Journey 4: End-of-Day (EOD) Processing Pipeline Execution
```mermaid
flowchart TD
    START([EOD Triggered for Business Date T]) --> STEP1[Step 1: Validate No Active Tills or Unsettled Vaults]
    STEP1 --> STEP2[Step 2: Execute Due Standing Instructions]
    STEP2 --> STEP3[Step 3: Calculate Daily Interest Accrual on all Active Accounts]
    STEP3 --> STEP4[Step 4: Post Accrual Journals to Expense GL and Accrued Interest Liability GL]
    STEP4 --> STEP5[Step 5: Process Term Deposit Maturities and Auto-Renewals]
    STEP5 --> STEP6[Step 6: Evaluate Inactivity & Mark Inactive Accounts as DORMANT]
    STEP6 --> STEP7[Step 7: Assess Monthly/Periodic Maintenance Charges & TDS Withholding]
    STEP7 --> STEP8[Step 8: Generate Account Balance Daily Snapshots]
    STEP8 --> STEP9[Step 9: Close General Ledger Books for Date T]
    STEP9 --> STEP10[Step 10: Run Automated Subledger vs GL Reconciliation]
    STEP10 --> STEP11[Step 11: Generate Daily Regulatory and Management Reports]
    STEP11 --> STEP12[Step 12: Day Roll - Advance Business Date to T+1]
    STEP12 --> DONE([EOD Complete - System in BOD for Date T+1])

    STEP3 -. Failure .-> RETRY[Record Failure in EOD Log -> Operator Fix -> Idempotent Resume from Step 3]
    RETRY --> STEP3
```

---

### 4. MoSCoW Scope Definition

To ensure unequivocal clarity, all deliverables are categorized across the MoSCoW framework:

#### 4.1 MUST Have (Normative & Non-Negotiable Core)
- **Customer & Organization**:
  - Full CIF for Individual, Joint, and Corporate entities with KYC document records and verification statuses.
  - Multi-branch structure, physical vault master records, teller till assignments.
  - Working calendar with gazetted holiday definitions and dynamic business-date engine.
  - Multi-factor authentication (TOTP RFC 6238), JWT access tokens, rotating refresh tokens with reuse detection.
  - Multi-level RBAC enforcing complete branch scoping and privilege segregation.
- **Product Factory & Accounts**:
  - Savings, Current (with overdraft limit), Fixed Deposit, Recurring Deposit product templates.
  - Versioned interest rate slabs with effective-dating (`effective_from`, `effective_to`).
  - Account lifecycle state machine (`DRAFT`, `PENDING_APPROVAL`, `ACTIVE`, `DORMANT`, `FROZEN`, `POST_NO_DEBIT`, `CLOSED`).
  - Dual-control Maker-Checker engine for account opening, limit modification, freezing, and product configuration.
  - Check-digit validated account numbering scheme (Branch Code + Product Type + Sequence + Luhn).
- **Posting Engine & Ledger Invariants**:
  - Pure double-entry immutable journal posting engine. Every journal balanced ($\sum Debit \equiv \sum Credit$).
  - Separation of Posting Date (accounting/business date) and Value Date (interest effective date).
  - Reversal-only correction mechanism; zero updates or deletions of posted financial journals.
  - Strict available balance calculation incorporating holds, liens, overdraft limits, and minimum balances.
  - Idempotent mutation endpoints via mandatory `Idempotency-Key` tracking and payload hash matching.
  - Concurrency safety under high contention proven via deterministic lock ordering (ordered account ID locking).
- **Batch & Accounting Operations**:
  - 12-stage idempotent, restartable End-of-Day (EOD) processing engine with persistent execution run logs.
  - Daily balance interest accrual calculation using configured day-count conventions (Actual/365, Actual/360, 30/360).
  - Periodic interest capitalization with configurable statutory Tax Deducted at Source (TDS) withholding.
  - Fixed Deposit lifecycle: booking, premature closure with penalty math, maturity auto-renewal.
  - Recurring Deposit lifecycle: monthly instalment tracking, grace periods, penalty deduction.
  - Standing instructions execution engine with business-date awareness.
  - Full General Ledger with hierarchical Chart of Accounts, Trial Balance, Balance Sheet, and Profit & Loss report generation.
  - Automated Subledger-to-GL and Vault-to-Till reconciliation jobs.
- **Compliance & Anti-Money Laundering**:
  - Currency Transaction Report (CTR) generation for cash movements breaching configured thresholds.
  - Algorithmic structuring (smurfing) pattern detection across sliding time windows.
  - PEP and sanctions screening simulator verifying customer names against blocklists.
  - AML Case Management workflow for compliance investigation.
- **User Interfaces**:
  - Polished, responsive Angular 22 standalone applications with Angular Material, light/dark theme, strict TypeScript, and WCAG AA accessibility:
    1. Branch / Teller Application.
    2. Back-Office / Operations & Administration Application.
    3. Customer Internet Banking Application.

#### 4.2 SHOULD Have
- Bulk / batch payroll file upload and processing.
- PDF and CSV generation for customer account statements and balance certificates.
- Cheque book lifecycle: book issue, leaf clearing, stop-payment orders, and bounce handling.
- Step-up OTP simulated challenge for high-value customer internet banking transfers.

#### 4.3 COULD Have
- Physical cash denomination tracking at teller till deposits and withdrawals.
- Multi-currency General Ledger journals with configurable FX exchange rate conversion tables.
- Visual charts and trend analytics on Back-Office dashboards.

#### 4.4 WON'T Have (Out of Scope by Design)
- Integration with live external central bank networks (Fedwire, CHAPS, live SWIFT alliance gateway, live RBI NEFT/RTGS). All external rails are simulated via realistic mock adapters.
- Live card manufacturing and physical card embossing switches (ISO 8583 live telemetry).
- Live third-party SMS or email gateways (all outbound communications route to a localized developer outbox).
- Microservices deployment topology or Kubernetes orchestration (the system is explicitly engineered as a high-performance modular monolith).

---

### 5. Architectural Simplifications vs Tier-1 Mainframe CBS

To deliver maximum enterprise depth without artificial real-world infrastructure baggage, the following conscious design simplifications are adopted:

| Domain Area | Tier-1 Mainframe Implementation (e.g., Temenos T24, Finacle) | ATM-Core-Banking Architectural Design | Justification & Safeguards |
|---|---|---|---|
| **External Payment Rails** | Dedicated leased-line connectivity to ISO 20022 clearing gateways with hardware HSMs. | High-fidelity simulated Clearing House adapter executing over in-memory settlement files with realistic batch cutoffs and returns. | Enables 100% autonomous local execution and complete automated test verification without external network dependencies. |
| **Outbound Messaging** | Real SMPP telco connections and enterprise SMTP relays for SMS/Email OTP delivery. | Transactional Outbox pattern writing notification events to a localized database table and Dev Outbox API. | Guarantees test predictability, prevents external data leakage, and provides complete auditability of all generated messages. |
| **Sanctions Data Feeds** | Nightly delta ingestion of millions of OFAC / UN XML sanctions records. | Localized sanctions screening engine populated with curated fictional high-profile sanctions lists and fuzzy string matching. | Delivers full compliance workflow capabilities (hit adjudication, false positive clearing) with instant sub-millisecond unit testing. |
| **Currency Support** | Real-time multi-currency revaluation with live FX rate streaming tickers. | Base functional currency (e.g., USD/EUR/INR in minor units) with fixed configurable FX exchange rate conversion table for cross-currency transfers. | Preserves absolute ledger consistency while avoiding floating-point precision hazards. |

---

### 6. Non-Functional Requirements (NFRs)

#### 6.1 Performance and Latency
- **Counter / Teller Postings**: 95th percentile response latency under 100ms for balance checks, cash deposits, and withdrawals.
- **Inter-Account Transfers**: 99th percentile response latency under 150ms inclusive of pessimistic locks and double-entry ledger writes.
- **Batch EOD Processing**: Able to process 10,000 accounts (accrual, limits, snapshots) in under 30 seconds on standard development hardware.

#### 6.2 Concurrency and Data Invariants
- **Zero Double-Spend**: Two concurrent debit operations targeting the same account must serialize cleanly via database row locking (`SELECT FOR UPDATE`), guaranteeing that available funds are never double-spent.
- **Deadlock Freedom**: All multi-account transactions (e.g., transfers) must acquire locks in strictly sorted account ID order, mathematically precluding circular wait deadlocks.
- **Ledger Invariant**: Total General Ledger Debits must equal Total General Ledger Credits at all times ($\Delta Debit - \Delta Credit \equiv 0$). Any violation immediately throws an unrecoverable transaction rollback.

#### 6.3 Security and Governance
- **Zero Plaintext Credentials**: All passwords hashed using BCrypt (work factor 12); sensitive customer PII (Social Security / National ID numbers) encrypted at rest using AES-GCM-256 with key derivation.
- **Complete Segregation of Duties**: The Maker-Checker framework rejects any attempt by a user to approve their own request with HTTP `403 Forbidden` (`RULE_MAKER_CANNOT_BE_CHECKER`).
- **Audit Completeness**: 100% of mutating financial and administrative operations generate structured, immutable audit log records capturing actor, role, branch, IP, timestamp, old state, and new state.

#### 6.4 Reliability and Recovery
- **Idempotency Guarantee**: Submitting an identical mutation request with the same `Idempotency-Key` header returns the exact cached HTTP response without re-executing balance mutations or ledger postings.
- **EOD Pipeline Restartability**: If an EOD step fails (e.g., transient error), the pipeline can be safely restarted from the failed step without duplicating previously accrued interest or posted charges.

---

### 7. Formal Definition of Done (DoD)

A milestone or feature is considered **DONE** if and only if it satisfies the following verifiable criteria:

1. **Specification Alignment**: The implemented feature completely satisfies the exact schemas, algorithms, and rules defined in `docs/01` through `docs/08`.
2. **Double-Entry Verification**: Every financial movement writes balanced debit and credit entries to the General Ledger. Subledger control balances equal the controlling GL balance.
3. **Automated Test Coverage**:
   - JaCoCo line coverage is $\ge 85\%$ across the backend code base.
   - JaCoCo branch coverage is $\ge 75\%$ overall.
   - Core domain models, ledger posting engines, and interest calculation formulas maintain $\ge 95\%$ line coverage and $\ge 90\%$ branch coverage.
   - No `@Disabled` tests, no skipped assertions, no synthetic sleep delays (`Thread.sleep`).
4. **Concurrency Safety**: High-contention parallel tests (e.g., 20 threads simultaneously depositing and withdrawing from shared accounts) pass consistently with zero overdrafts, zero lost updates, and zero deadlocks.
5. **Architectural Purity**:
   - ArchUnit tests pass with zero rule violations (package boundaries, dependency directions, immutability of value objects).
   - Spotless Java code formatting passes with zero warnings.
   - Maven Enforcer rules pass with zero dependency convergence errors.
6. **Frontend Polish & Quality**:
   - Angular applications compile with strict TypeScript checks (`strict: true`, no `any`).
   - ESLint and Prettier pass with zero lint errors.
   - Loading skeletons, empty states, and RFC 9457 error alerts implemented for every view.
   - WCAG 2.1 AA accessibility compliance validated via automated Playwright + Axe-Core checks.
7. **Production Packaging**:
   - Multi-stage Docker containers build cleanly and execute within `docker-compose.yml`.
   - Actuator health probes (`/actuator/health/readiness`, `/actuator/health/liveness`) report status `UP`.
8. **End-to-End Verification**:
   - `scripts/verify-all.sh` executes to completion and exits with code `0`.
   - Playwright end-to-end integration tests complete three consecutive clean runs without flakiness.
