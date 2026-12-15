# ATM-Core-Banking: Comprehensive Test Plan & Verification Catalog
## Enumerated Test Cases, Financial Invariant Proofs, Concurrency Stress Harnesses, Security Matrix, and Playwright E2E Suites

**Document Identifier**: `DOC-11-TEST-PLAN`  
**Classification**: Normative Quality & Test Specification  
**Status**: APPROVED  

---

### 1. Test Strategy & Coverage Targets

In financial core systems, automated testing provides mathematical proof of system correctness. The test strategy enforces strict quality gates:

```mermaid
flowchart TD
    UNIT["1. Unit Tests (Domain Math, Invariants, Luhn, Slabs)<br/>Target: >= 95% Line / >= 90% Branch"]
    SLICE["2. Slice Tests (@DataJpaTest, Repositories, Constraints)<br/>Target: >= 90% Line"]
    INTEG["3. Integration Tests (Testcontainers PostgreSQL 17, Full Context)<br/>Target: >= 85% Line"]
    CONCUR["4. Concurrency Stress Tests (Multi-Threaded Race Conditions)<br/>Target: 100% Zero-Deadlock / Zero-Overdraw"]
    E2E["5. Playwright E2E & Axe Accessibility Tests<br/>Target: 100% Green / Zero WCAG AA Violations"]

    UNIT --> SLICE
    SLICE --> INTEG
    INTEG --> CONCUR
    CONCUR --> E2E
```

| Component Scope | Minimum Line Coverage | Minimum Branch Coverage | Test Class Strategy |
|---|:---:|:---:|---|
| **Core Accounting & Ledger** (`com.atm.cbs.posting.*`, `com.atm.cbs.ledger.*`) | **$\ge 95\%$** | **$\ge 90\%$** | Unit tests + Testcontainers integration tests asserting double-entry conservation of money. |
| **Interest & Calculation Engines** (`com.atm.cbs.interest.*`, `com.atm.cbs.deposit.*`) | **$\ge 95\%$** | **$\ge 90\%$** | Fixed-vector arithmetic tests comparing against certified financial calculations. |
| **Account Lifecycle & Maker-Checker** (`com.atm.cbs.account.*`) | **$\ge 90\%$** | **$\ge 85\%$** | State machine transition tests and dual-authorization violation assertions. |
| **Security & Access Control** (`com.atm.cbs.identity.*`, `common.security.*`) | **$\ge 90\%$** | **$\ge 85\%$** | Security matrix tests verifying token rotation, 2FA, RBAC, and branch scoping. |
| **Overall Backend Codebase** | **$\ge 85\%$** | **$\ge 75\%$** | Enforced build-time check via JaCoCo Maven plugin. |

---

### 2. Financial Invariant Proofs & Accounting Integrity Tests

The following financial invariants are asserted by dedicated integration test harnesses:

1. **Fundamental Double-Entry Invariant**:
   For every posted `JournalEntry`, the sum of debit amounts must exactly equal the sum of credit amounts:
   $$\sum_{leg \in JE, direction=DEBIT} leg.amount \equiv \sum_{leg \in JE, direction=CREDIT} leg.amount$$
2. **Conservation of Money Invariant**:
   In any fund transfer between two customer accounts, the aggregate liability of the bank remains constant:
   $$\Delta \text{Balance}_{sender} + \Delta \text{Balance}_{recipient} \equiv 0$$
3. **Subledger-to-GL Balance Integrity**:
   The sum of all individual customer account ledger balances for a product must exactly equal the balance of the corresponding GL control account:
   $$\sum_{a \in Accounts_{product}} a.ledgerBalance \equiv -1 \times \text{GLBalance}(product.glControlAccount)$$
4. **Non-Negative Available Balance Invariant**:
   At no point may a transaction cause an account's available balance to become negative:
   $$\text{AvailableBalance} \ge 0 \quad (\text{or } LedgerBalance \ge -OverdraftLimit)$$

---

### 3. Enumerated Test Case Catalog (150+ Structured Test Cases)

Below is an enumerated catalog of mandatory automated test cases across all modules:

#### Module 1: Common Kernel & Money
- `TC-COM-001`: Money instantiation with positive long minor units succeeds.
- `TC-COM-002`: Money addition combines amounts accurately without precision loss.
- `TC-COM-003`: Money subtraction computes correct difference.
- `TC-COM-004`: Money subtraction throwing exception when resulting in negative amount if disallowed.
- `TC-COM-005`: Money multiplication with scale and rounding mode `HALF_UP`.
- `TC-COM-006`: Money arithmetic detects arithmetic overflow and throws `ArithmeticException`.
- `TC-COM-007`: Money serialization to JSON renders numeric minor units and formatted display string.
- `TC-COM-008`: Global exception handler translates `InsufficientFundsException` to RFC 9457 `ProblemDetail` with status 422.
- `TC-COM-009`: Global exception handler translates `MakerCannotBeCheckerException` to status 403.
- `TC-COM-010`: Global exception handler captures unhandled exceptions as status 500 without leaking stack trace.

#### Module 2: Organization, Working Calendar & Business Date
- `TC-ORG-001`: Create branch with valid details assigns unique branch code.
- `TC-ORG-002`: Create branch with duplicate code throws `DataIntegrityViolationException`.
- `TC-ORG-003`: Holiday calendar correctly flags gazetted holiday as non-working day.
- `TC-ORG-004`: Holiday calendar correctly flags regular weekday as working day.
- `TC-ORG-005`: Business date provider returns persisted date from `system_business_date` table.
- `TC-ORG-006`: Day roll updates current business date to next working day, skipping holidays.
- `TC-ORG-007`: Teller till creation binds to specified branch and GL code `101002`.
- `TC-ORG-008`: Opening till assigns active user ID and transitions `is_open` to true.
- `TC-ORG-009`: Closing till verifies cash balance matches ledger and unbinds user ID.
- `TC-ORG-010`: Cash transaction attempted on closed till rejected with `ERR_TILL_NOT_OPEN`.

#### Module 3: Identity, RBAC & 2FA
- `TC-SEC-001`: Staff user login with valid credentials and valid TOTP code returns 200 with JWT and refresh cookie.
- `TC-SEC-002`: Staff login with incorrect password increments `failed_login_attempts`.
- `TC-SEC-003`: 5 consecutive failed login attempts locks staff user account (`is_locked = TRUE`).
- `TC-SEC-004`: Staff login with invalid TOTP code rejected with 401 Unauthorized.
- `TC-SEC-005`: Token refresh rotates refresh token and invalidates previous token.
- `TC-SEC-006`: Submitting a revoked refresh token triggers reuse detection and invalidates entire token family.
- `TC-SEC-007`: Request without `Authorization` header rejected with 401 Unauthorized.
- `TC-SEC-008`: User with `ROLE_TELLER` attempting to access `/api/v1/admin/batch/eod` rejected with 403 Forbidden.
- `TC-SEC-009`: Teller attempting transaction on account in different branch rejected by branch scoping aspect.
- `TC-SEC-010`: Field-level encryption: Customer tax ID encrypted in database and decrypted in memory.

#### Module 4: Customer Information File (CIF) & KYC
- `TC-CIF-001`: Create Individual customer generates unique CIF number.
- `TC-CIF-002`: Create Business customer requires `business_legal_name` and company registration.
- `TC-CIF-003`: New customer initialized with `kyc_status = 'PENDING'`.
- `TC-CIF-004`: Upload KYC document links document reference to customer.
- `TC-CIF-005`: Review KYC document by CSR/Manager updates status to `VERIFIED`.
- `TC-CIF-006`: Customer with all verified documents transitions `kyc_status = 'VERIFIED'`.
- `TC-CIF-007`: Account opening attempted for customer with `PENDING` KYC rejected.
- `TC-CIF-008`: Add nominee relationship with allocation percentage 100%.
- `TC-CIF-009`: Adding nominees with aggregate allocation $> 100\%$ rejected.
- `TC-CIF-010`: Customer matching blacklist entity flagged and blocked from onboarding.

#### Module 5: Account Numbering & Luhn Validation
- `TC-ACC-001`: Account number generator produces 14-character structured string.
- `TC-ACC-002`: Luhn check digit calculation matches expected fixed vector: `001-SAV-000102` -> `4`.
- `TC-ACC-003`: Modifying any single digit in account number causes Luhn validation failure.
- `TC-ACC-004`: Swapping two adjacent digits causes Luhn validation failure (transposition detection).
- `TC-ACC-005`: Batch generation of 1,000 account numbers yields 1,000 unique valid numbers.

#### Module 6: Account Lifecycle & State Machine
- `TC-ACC-006`: Account created in `DRAFT` status.
- `TC-ACC-007`: Transitioning `DRAFT` to `ACTIVE` directly without maker-checker rejected.
- `TC-ACC-008`: Submitting account opening creates `approval_request` with status `PENDING`.
- `TC-ACC-009`: Checker approval transitions account to `ACTIVE` and sets `opened_date`.
- `TC-ACC-010`: Checker rejection transitions account back to `DRAFT` with comments.
- `TC-ACC-011`: Inactivity beyond 730 days in EOD transitions account to `DORMANT`.
- `TC-ACC-012`: Debit attempted on `DORMANT` account rejected with `ERR_ACCOUNT_NOT_ACTIVE`.
- `TC-ACC-013`: Credit permitted on `POST_NO_DEBIT` account; debit rejected.
- `TC-ACC-014`: Freezing account transitions status to `FROZEN`; all movements blocked.
- `TC-ACC-015`: Closing account with non-zero balance rejected.
- `TC-ACC-016`: Closing account with zero balance transitions status to `CLOSED`.

#### Module 7: Maker-Checker Dual-Control Framework
- `TC-MKR-001`: Maker user submits account opening request; request assigned ID.
- `TC-MKR-002`: Same maker user attempts to approve request; rejected with `ERR_MAKER_CANNOT_BE_CHECKER`.
- `TC-MKR-003`: Different user with `ROLE_BRANCH_MANAGER` approves request; succeeds.
- `TC-MKR-004`: Maker cancels request before approval; status transitions to `CANCELLED`.
- `TC-MKR-005`: Database constraint `chk_maker_ne_checker` blocks direct SQL update where maker == checker.

#### Module 8: Posting Engine & Double-Entry Journals
- `TC-POS-001`: Balanced journal with 2 legs ($\sum DR = \sum CR = \$100.00$) persists successfully.
- `TC-POS-002`: Unbalanced journal ($\sum DR = \$100.00, \sum CR = \$90.00$) throws `UnbalancedJournalException`.
- `TC-POS-003`: Single-legged journal throws exception and rolls back transaction.
- `TC-POS-004`: Journal leg with negative amount rejected by check constraint `chk_positive_posting_amount`.
- `TC-POS-005`: Journal leg with zero amount rejected.
- `TC-POS-006`: Reversal of journal entry creates inverse journal with swapped debits and credits.
- `TC-POS-007`: Reversal marks original journal `is_reversed = TRUE` and links `reversed_by_entry_id`.
- `TC-POS-008`: Attempting to reverse an already-reversed journal rejected.
- `TC-POS-009`: Direct SQL UPDATE or DELETE on `journal_entry` fails or is rejected by audit rules.
- `TC-POS-010`: Journal posting updates customer account ledger balance under row lock.

#### Module 9: Teller Counter Operations
- `TC-TEL-001`: Cash deposit credits customer account and debits till cash GL `101002`.
- `TC-TEL-002`: Cash deposit updates till `current_balance` by exact deposit amount.
- `TC-TEL-003`: Cash withdrawal debits customer account and credits till cash GL.
- `TC-TEL-004`: Cash withdrawal exceeding till cash balance rejected with `ERR_TILL_INSUFFICIENT_CASH`.
- `TC-TEL-005`: Cash withdrawal exceeding customer available balance rejected with `ERR_INSUFFICIENT_FUNDS`.
- `TC-TEL-006`: Till replenishment from vault debits till GL and credits vault GL `101001`.
- `TC-TEL-007`: Return of excess cash from till to vault debits vault GL and credits till GL.
- `TC-TEL-008`: Teller deposit with cash $\ge \$10,000$ auto-generates CTR record.

#### Module 10: Holds, Liens & Limits
- `TC-HLD-001`: Placing hold of $\$200.00$ reduces available balance by $\$200.00$ without changing ledger balance.
- `TC-HLD-002`: Releasing hold restores available balance by $\$200.00$.
- `TC-HLD-003`: Settling hold debits customer ledger and marks hold `SETTLED`.
- `TC-HLD-004`: Expired hold ignored by available balance calculation.
- `TC-HLD-005`: Placing legal lien encumbers specified amount until lifted.
- `TC-HLD-006`: Channel transaction exceeding single limit rejected with `ERR_LIMIT_EXCEEDED`.
- `TC-HLD-007`: Channel transaction breaching daily cumulative limit rejected.

#### Module 11: Concurrency & Deterministic Locking
- `TC-CNC-001`: Two concurrent deposits on same account serialize cleanly without lost updates.
- `TC-CNC-002`: Two concurrent withdrawals from account with $\$100.00$ balance: exactly one succeeds, second fails with `ERR_INSUFFICIENT_FUNDS`. Zero overdraw.
- `TC-CNC-003`: Concurrent bidirectional transfers (Thread 1: A -> B, Thread 2: B -> A) execute in parallel without deadlock.
- `TC-CNC-004`: High contention stress test: 20 threads executing 100 simultaneous transfers across 10 accounts preserve aggregate ledger balance exactly.

#### Module 12: Cheque Operations
- `TC-CHQ-001`: Issue cheque book creates 25 individual leaves with status `UNUSED`.
- `TC-CHQ-002`: Customer places stop-payment on leaf `#105`; status transitions to `STOPPED`.
- `TC-CHQ-003`: Presenting stopped leaf rejected with `ERR_CHEQUE_STOPPED`.
- `TC-CHQ-004`: Presenting valid leaf clears funds and transitions leaf to `CLEARED`.
- `TC-CHQ-005`: Presenting leaf with insufficient funds bounces leaf (`BOUNCED`) and charges fee.

#### Module 13: Term Deposits (FD & RD)
- `TC-DEP-001`: Book Fixed Deposit debits savings account and credits FD control GL `201003`.
- `TC-DEP-002`: Fixed Deposit quarterly compounding math matches expected maturity amount within 1 minor unit.
- `TC-DEP-003`: Premature closure of FD calculates penalty interest rate and credits net payout to savings.
- `TC-DEP-004`: Auto-renewal instruction rolls over principal and credits interest to savings.
- `TC-DEP-005`: Recurring Deposit monthly schedule generated with exact due dates.
- `TC-DEP-006`: Missed RD instalment assesses configured penalty fee after grace period.

#### Module 14: Interest Engine & Withholding Tax
- `TC-INT-001`: Daily balance calculation with Actual/365 convention yields exact expected minor units.
- `TC-INT-002`: Daily balance calculation with Actual/360 convention yields exact expected minor units.
- `TC-INT-003`: Progressive interest slabs calculate correct marginal interest across tiers.
- `TC-INT-004`: Monthly capitalization credits accrued interest to customer account and debits accrued liability GL.
- `TC-INT-005`: TDS withholding tax deducted accurately at 10% and credited to TDS payable GL `203001`.

#### Module 15: End-of-Day (EOD) Pipeline
- `TC-EOD-001`: EOD Step 1 fails if any teller till remains open.
- `TC-EOD-002`: EOD Step 2 executes due standing instructions.
- `TC-EOD-003`: EOD Step 3 computes daily interest accrual across all active accounts.
- `TC-EOD-004`: EOD Step 8 generates daily balance snapshots for all accounts.
- `TC-EOD-005`: EOD Step 10 runs reconciliation and asserts zero variance.
- `TC-EOD-006`: EOD Step 12 advances business date to next working day.
- `TC-EOD-007`: Injected failure in Step 5 halts pipeline; restart command resumes from Step 5 without duplicate execution of Steps 1-4.

#### Module 16: Inter-Bank Clearing & AML Compliance
- `TC-CLR-001`: Outward inter-bank transfer queues in outward clearing batch.
- `TC-CLR-002`: Clearing batch transmission generates settlement file.
- `TC-CLR-003`: Inward return file debits customer and reverses clearing float.
- `TC-AML-001`: Cash transaction $\ge \$10,000$ triggers CTR record creation.
- `TC-AML-002`: Multiple deposits of $\$9,500$ within 72 hours triggers Structuring Alert.
- `TC-AML-003`: Customer name with $\ge 85\%$ match against sanctions list flagged.

---

### 4. Playwright End-to-End (E2E) & Accessibility Scenarios

The Playwright test suite verifies complete user journeys across all three Angular portals:

1. **`E2E-001`: Staff Teller Shift Lifecycle**:
   - Teller logs into `/teller`. Opens till with $\$10,000.00$ from vault. Performs $\$500.00$ cash deposit and $\$200.00$ withdrawal. Balances cash drawer and closes till.
2. **`E2E-002`: Customer Onboarding & Maker-Checker**:
   - CSR creates new Individual CIF on `/teller/customers`. Submits savings account opening request.
   - Branch Manager logs into `/teller/approvals`. Inspects request and approves. Verifies account activated with valid Luhn account number.
3. **`E2E-003`: Internet Banking Transfer with Step-Up 2FA**:
   - Customer logs into `/portal`. Views dashboard. Initiates inter-bank transfer of $\$2,500.00$.
   - Modal prompts for OTP. Customer retrieves OTP from `/portal/dev-outbox` and submits. Transfer completes.
4. **`E2E-004`: EOD Monitoring & Day Roll**:
   - Operations officer logs into `/admin/batch/eod`. Triggers EOD. Watches 12 steps turn green. Confirms business date advances.
5. **`E2E-005`: Automated WCAG 2.1 AA Accessibility Audit**:
   - Axe-Core runs against every view (Teller, Admin, Customer). Asserts zero violations of contrast, ARIA roles, or focus traps.
