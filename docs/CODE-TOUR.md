# ATM Core Banking System: Architecture & Code Tour

Welcome to the **ATM Core Banking System (CBS)** codebase. This document is a comprehensive technical guide designed for software engineers, systems architects, and auditors who want to understand the structure, architectural invariants, and domain implementations of this production-grade core banking platform.

---

## 1. High-Level Architecture Overview

ATM Core Banking is implemented as a **Modular Monolith** engineered with Java 21, Spring Boot 4.1.2, PostgreSQL 17, and Angular 22. It adheres strictly to Domain-Driven Design (DDD), Clean Architecture, and uncompromising financial accounting invariants.

```
+---------------------------------------------------------------------------------------+
|                                    CHANNELS & UI                                      |
|  +--------------------+  +--------------------+  +------------------+  +-----------+  |
|  | Branch/Teller App  |  | Ops / Admin App    |  | Internet Banking |  | ISO 8583  |  |
|  | (Angular 22 Desk)  |  | (EOD / GL Reports) |  | (Customer Portal)|  | Channel   |  |
|  +---------+----------+  +---------+----------+  +--------+---------+  +-----+-----+  |
+------------|-----------------------|----------------------|------------------|--------+
             |                       |                      |                  |
             v                       v                      v                  v
+---------------------------------------------------------------------------------------+
|                                 REST & SECURITY GATEWAY                               |
|  JWT Bearer + TOTP 2FA | Idempotency Interceptor | Role-Based Access Control (RBAC)   |
+--------------------------------------------+------------------------------------------+
                                             |
                                             v
+---------------------------------------------------------------------------------------+
|                                   BOUNDED CONTEXTS                                    |
|                                                                                       |
|  +------------------+     +------------------+     +-------------------------------+  |
|  |   party (CIF)    |     |  account / card  |     |   deposit (Term / Recurring)  |  |
|  | Individual & Org |     | CASA & Overdraft |     | Accrual, TDS, Compounding     |  |
|  +--------+---------+     +--------+---------+     +---------------+---------------+  |
|           |                        |                               |                  |
|           +-------------------+    |    +--------------------------+                  |
|                               |    |    |                                             |
|                               v    v    v                                             |
|  +---------------------------------------------------------------------------------+  |
|  |                       POSTING ENGINE & GENERAL LEDGER                           |  |
|  |  Double-Entry Append-Only | Sigma(Debit) == Sigma(Credit) | Subledger Reconciled |  |
|  +---------------------------------------------------------------------------------+  |
|           ^                        ^                               ^                  |
|           |                        |                               |                  |
|  +--------+---------+     +--------+---------+     +---------------+---------------+  |
|  | batch (EOD / BOD)|     |  clearing house  |     |   compliance & AML            |  |
|  | 12-Step Pipeline |     | Settlement, ACH  |     | Sanctions & CTR Monitoring    |  |
|  +------------------+     +------------------+     +-------------------------------+  |
+--------------------------------------------+------------------------------------------+
                                             |
                                             v
+---------------------------------------------------------------------------------------+
|                                PERSISTENCE & AUDIT                                    |
|  PostgreSQL 17 | Flyway pure SQL (V1-V17) | Pessimistic Row Locking | Outbox Pattern |
+---------------------------------------------------------------------------------------+
```

---

## 2. Directory Layout & Monorepo Structure

```
atm-core-banking/
|-- docker/                             # Production container definitions
|   |-- backend/Dockerfile              # Multi-stage JDK 21 build & distroless runtime
|   |-- frontend/Dockerfile             # Multi-stage Angular 22 SSR/Nginx Alpine build
|   |-- frontend/nginx.conf             # Nginx reverse proxy & SPA fallback routing
|   `-- prometheus/prometheus.yml       # Prometheus metrics scraping configuration
|-- docker-compose.yml                  # Full stack: Postgres 17, Backend, Frontend, Prometheus
|-- docs/                               # 13 architectural specifications & living docs
|   |-- 00-INDEX.md to 12-LEARNING-GUIDE.md
|   |-- CODE-TOUR.md                    # This architecture deep dive
|   |-- INTERVIEW-QA.md                 # 30+ Core banking technical interview questions
|   `-- FINAL_REPORT.md                 # Traceability matrix, test evidence & audit log
|-- frontend/                           # Angular 22 Single-Page Application
|   |-- src/app/
|   |   |-- branch/                     # Teller: Till desk, cash desk, customer 360, approvals
|   |   |-- admin/                      # Ops: EOD monitor, GL explorer, financial reports, AML
|   |   |-- customer/                   # Portal: Accounts dashboard, transfers, term deposits
|   |   |-- shared/                     # Design tokens, pipes (minor currency, Luhn), services
|   |   `-- app.config.ts               # Standalone config with HttpClient & Routing
|   |-- e2e/                            # Playwright end-to-end integration tests
|   `-- playwright.config.ts            # E2E test harness
|-- scripts/                            # Operational & DevOps scripts
|   |-- verify-all.sh                   # 5-stage exit gate verification runner
|   |-- seed-data.sh                    # Automated realistic branch and customer seeding
|   `-- db-backup.sh                    # Point-in-time PostgreSQL snapshot script
|-- src/
|   |-- main/
|   |   |-- java/com/atm/cbs/
|   |   |   |-- account/                # CASA accounts, limits, holds, liens, statements
|   |   |   |-- batch/                  # 12-step EOD/BOD batch pipeline and orchestrator
|   |   |   |-- channel/                # Channel security, ISO 8583 simulation, ATM switch
|   |   |   |-- clearing/               # Clearing house adapter, interbank settlement
|   |   |   |-- common/                 # Base entities, money types, exceptions, JacksonConfig
|   |   |   |-- compliance/             # AML screening, OFAC/PEP sanction checks, CTR reports
|   |   |   |-- deposit/                # Term deposits, recurring deposits, maturity calculators
|   |   |   |-- identity/               # Security, JWT, TOTP 2FA, RBAC, maker-checker
|   |   |   |-- party/                  # Customer Information File (CIF), KYC status
|   |   |   |-- posting/                # Double-entry posting engine, general ledger, journals
|   |   |   |-- product/                # Deposit products, interest slabs, fee structures
|   |   |   `-- standingorder/          # Standing instructions and automated execution
|   |   `-- resources/
|   |       |-- db/migration/           # V1 to V17 Flyway pure SQL migrations
|   |       `-- application.yml         # Spring Boot production configuration
|   `-- test/                           # Unit, slice, concurrency stress, and ArchUnit tests
|-- pom.xml                             # Maven parent configuration (Spotless, JaCoCo, Surefire)
`-- PROGRESS.md                         # Milestone tracking and execution evidence
```

---

## 3. The Non-Negotiable Core Banking Invariants

### 3.1 Money Representation: Strictly Immutable `long` Minor Units
In `com.atm.cbs`, monetary values are never stored or manipulated as floating point numbers (`float`, `double`).
- **Minor Units**: Amounts are represented in the smallest denomination of the currency (e.g., $100.00 is represented as `10000L` cents).
- **Zero Rounding Drift**: Addition and subtraction on minor units are strictly integer operations, eliminating floating-point errors.
- **Formulas & Rates**: `BigDecimal` is permitted exclusively within complex interest slab calculations (`DailyBalanceInterestEngine`, `TdsCalculator`), with explicit scale (6 decimals) and rounding mode (`RoundingMode.HALF_UP`). The result is converted immediately back to `long` minor units before entering the ledger.

### 3.2 Double-Entry Append-Only General Ledger
The accounting engine guarantees the fundamental accounting identity:
$$\sum \text{Debits} \equiv \sum \text{Credits}$$
- **Posting Engine Sole Authority**: Only `PostingEngineService.postJournal()` can create ledger journals.
- **Append-Only & Immutable**: The tables `gl_journal_entries` and `gl_posting_legs` have no UPDATE or DELETE triggers or methods. Reversals create an explicit offsetting `REVERSAL` journal referencing the original `parent_journal_id`.
- **Subledger Consistency**: Customer account balances (`account.ledger_balance`) must exactly equal the corresponding Chart of Accounts control ledger (e.g., `201001 - Demand Deposits`).

### 3.3 Concurrency Control & Deadlock-Free Transfers
When transferring funds between Account A and Account B:
1. Every mutating financial endpoint requires an `Idempotency-Key` header.
2. The database acquires pessimistic row locks using `SELECT ... FOR UPDATE`.
3. To mathematically prevent dining-philosophers deadlock conditions, accounts are **always locked in deterministic ascending primary key order**:
   ```java
   UUID firstId = id1.compareTo(id2) < 0 ? id1 : id2;
   UUID secondId = id1.compareTo(id2) < 0 ? id2 : id1;
   Account first = accountRepository.findWithLockById(firstId).orElseThrow(...);
   Account second = accountRepository.findWithLockById(secondId).orElseThrow(...);
   ```
4. This ensures that two concurrent transfers between the same two accounts in opposing directions never enter a circular lock-wait. Proven in `HighContentionBalanceStressTest`.

### 3.4 Maker-Checker Segregation of Duties
Sensitive state-changing operations require dual control:
- High-risk operations (account opening, overdraft adjustments, fee waivers, freezes) produce an `AuthorizationRequest` in `PENDING` status.
- A user cannot approve their own action:
  $$\text{Maker} \ne \text{Checker}$$
- Attempting to approve one's own request throws `MakerCheckerSelfApprovalException` and is blocked at the domain service layer.

### 3.5 Decoupled Business Date & Clock
Core banking processing does not rely on the local operating system wall-clock:
- The system time is abstracted via `BusinessDateProvider`.
- All financial transactions, value dates, interest accruals, and ledger journals record the current **active business date**.
- During End-of-Day (EOD) processing, `DayRollService` advances the business date to the next valid banking calendar day.

---

## 4. Deep Dive: Core Modules & Key Classes

### 4.1 Posting Engine (`com.atm.cbs.posting`)
- **`PostingEngineService`**: Validates that all legs sum to zero ($\sum \text{Debit} - \sum \text{Credit} = 0$), creates the journal header and posting legs, and updates GL balances atomically within a single transaction.
- **`GlAccount`**: Represents nodes in the Chart of Accounts hierarchy (Assets `1xxxxx`, Liabilities `2xxxxx`, Equity `3xxxxx`, Revenue `4xxxxx`, Expenses `5xxxxx`).
- **`TransactionCode`**: Standard transaction codes (`DEP_CASH`, `WDL_CASH`, `TRF_INTRA`, `INT_CR`, `CHG_MNTH`).

### 4.2 Account Lifecycle & Calculation (`com.atm.cbs.account`, `com.atm.cbs.deposit`)
- **`Account`**: Represents Demand Deposits (Savings, Checking). Maintains `ledgerBalance`, `availableBalance`, `holds`, and `liens`.
- **`TermDepositService`**: Manages fixed and recurring deposit contracts, monthly compounding, premature liquidation penalties, and maturity payouts.
- **`DailyBalanceInterestEngine`**: Implements daily balance interest calculation based on annualized tier slabs:
  $$\text{Daily Interest} = \frac{\text{Closing Balance} \times \text{Tier Rate}}{365}$$

### 4.3 End-of-Day (EOD) Batch Pipeline (`com.atm.cbs.batch`)
The `EodOrchestratorService` executes the 12-step sequential pipeline:
1. **VALIDATE_TILLS**: Ensures all teller desks and cash boxes are balanced and closed.
2. **FREEZE_POSTING**: Prevents incoming non-batch transactions.
3. **POST_ACCRUALS**: Accrues daily interest on all eligible CASA and Term Deposit accounts.
4. **EXECUTE_STANDING_INSTRUCTIONS**: Processes recurring transfers and loan installments.
5. **PROCESS_CHARGES**: Assesses monthly maintenance and service fees.
6. **MATURE_DEPOSITS**: Executes automatic payouts or renewals on maturing term contracts.
7. **APPLY_TAX_WITHHOLDING**: Computes TDS withholding tax on accrued interest.
8. **CLEAR_OUTBOX**: Flushes pending transactional outbox events to clearing networks.
9. **GENERATE_STATEMENTS**: Produces daily balance snapshots for all active accounts.
10. **RECONCILE_SUBLEDGERS**: Validates that $\sum \text{Customer Balances} \equiv \text{GL Control Account}$.
11. **ROLL_BUSINESS_DATE**: Increments active business date to the next valid calendar date.
12. **UNFREEZE_POSTING**: Reopens system for channel transactions.

All batch steps are idempotent and resume cleanly from the failed step upon restart without double-posting.

### 4.4 Transactional Outbox Pattern (`com.atm.cbs.compliance`, `com.atm.cbs.clearing`)
Mutations requiring external notifications or asynchronous event streaming write an `OutboxEvent` record to PostgreSQL within the primary database transaction. The background worker `OutboxPublisherService` polls for pending events, transmits them to simulated message queues, and marks them `PUBLISHED`, ensuring guaranteed at-least-once delivery with zero two-phase commit overhead.

---

## 5. Frontend Architecture & Design System

The frontend is an Angular 22 standalone application structured into three distinct operator portals:
- **Branch / Teller (`/teller`)**: Shift till balance management, cash deposits/withdrawals with denomination breakdowns, real-time Luhn 10 check digit verification, customer 360 overview, and Maker-Checker approval queue.
- **Operations & Administration (`/admin`)**: Interactive 12-stage EOD batch pipeline monitor with single-click manual run/retry, Chart of Accounts tree explorer, balanced Trial Balance, Balance Sheet, and P&L financial statements, and AML case triage.
- **Customer Internet Banking (`/portal`)**: Customer dashboard with multi-account balances, scheduled transfers with Step-Up OTP challenge dialogs, Term Deposit compounding calculator, and standing instruction management.

### Design Tokens & Accessibility
All user interfaces adhere strictly to WCAG AA color contrast guidelines:
- Light & Dark mode support via CSS custom properties (`--color-background`, `--color-surface`, `--color-primary`, `--color-text`).
- Tokens defined in `src/styles.scss` and reactively bound to `ThemeService`.
- Reusable UI primitives: `StatusBadgeComponent`, `SkeletonLoaderComponent`, `ErrorBannerComponent`, `CurrencyMinorPipe`, and `LuhnPipe`.

---

## 6. How Verification & Quality Gates Work

The entire application is verified by the automated single-command runner:
```bash
./scripts/verify-all.sh
```
This script executes 5 sequential quality gates:
1. **Spotless Format Verification**: Enforces Google Java code formatting across all backend classes.
2. **Backend ArchUnit & Domain Tests**: Runs comprehensive slice tests, calculations, and `HighContentionBalanceStressTest` against PostgreSQL 17 Testcontainers.
3. **Frontend Lint & Unit Tests**: Runs ESLint and 27 Vitest unit tests verifying state transitions, reactive signals, and pipes.
4. **Production Build**: Compiles optimized Angular 22 distribution bundles.
5. **Playwright E2E Verification**: Executes 8 full-browser integration tests across Chrome/Chromium 3 consecutive times with zero flakes.
