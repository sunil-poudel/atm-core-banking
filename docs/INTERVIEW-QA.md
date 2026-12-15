# Core Banking Systems: 35+ Technical Interview Questions & Answers

This document serves as an exhaustive interview handbook for software engineers, engineering managers, and technical architects preparing for core banking, financial technology (FinTech), and mission-critical distributed systems roles.

---

## Section 1: Accounting & General Ledger

### Q1: Why must money never be stored or manipulated using floating-point types (`float` or `double`)?
**Answer:**
Floating-point numbers in computer systems are represented according to IEEE 754, which uses a binary fractional representation. Most decimal fractions (such as `0.10` or `$0.01`) cannot be represented exactly in binary floating-point. Over repeated additions, subtractions, and multiplications, rounding errors compound, creating fractional penny discrepancies. In banking, financial balance sheets must balance to the exact minor unit (cent/pence). Therefore, monetary amounts must strictly be represented as immutable integers (`long`) in minor units (e.g., cents, paise). When rates or percentages are calculated, `BigDecimal` is permitted exclusively with explicit scale and rounding modes (`RoundingMode.HALF_UP`), and the final result must immediately be converted back to an immutable `long`.

### Q2: What is the fundamental accounting equation, and how does a core banking posting engine enforce it?
**Answer:**
The fundamental accounting equation is:
$$\text{Assets} = \text{Liabilities} + \text{Equity}$$
In double-entry bookkeeping, every financial transaction consists of at least two posting legs (a debit and a credit). The posting engine enforces the invariant:
$$\sum \text{Debits} \equiv \sum \text{Credits}$$
Before any journal entry is persisted, the engine calculates the sum of all debit legs and credit legs. If $\sum \text{Debit} - \sum \text{Credit} \ne 0$, the engine immediately rejects the request with an `UnbalancedJournalException` and aborts the database transaction.

### Q3: What is the difference between a Customer Subledger and a General Ledger (GL) Control Account?
**Answer:**
A Customer Subledger maintains the individual account balances and transaction histories for millions of individual customers (e.g., Alice's checking account with $1,250.00). A GL Control Account is a summary balance in the Chart of Accounts that aggregates all balances of a specific product type (e.g., Account `201001 - Demand Deposits Control`).
At any point in time, the sum of all customer subledger balances must exactly equal the balance of the GL control account:
$$\sum_{i=1}^{N} \text{CustomerAccount}_i.\text{balance} \equiv \text{GL\_Control\_Account}.\text{balance}$$
Subledger reconciliation is executed daily during EOD batch processing to guarantee zero accounting drift.

### Q4: Why are financial ledgers append-only, and how are errors corrected?
**Answer:**
Financial ledgers are legal records of financial history. Modifying or deleting a historical journal row violates regulatory auditability and compliance standards (such as Sarbanes-Oxley). Therefore, `gl_journal_entries` and `gl_posting_legs` tables are append-only.
When a transaction is made in error (e.g., wrong amount or wrong account), it is corrected exclusively via an explicit **Reversal Journal** (`REVERSAL`). The reversal journal creates mirror-opposite debit and credit legs referencing the original `parent_journal_id`, preserving an immutable, tamper-evident audit trail.

### Q5: How is a Trial Balance derived, and what does it prove?
**Answer:**
A Trial Balance is derived by querying the ending balances of all active accounts in the Chart of Accounts for a specific business date, categorizing them into Debits (Assets, Expenses) and Credits (Liabilities, Equity, Revenue).
$$\sum \text{Debit Balances} \equiv \sum \text{Credit Balances}$$
A balanced Trial Balance mathematically proves that double-entry integrity has been preserved across all transactions posted on that ledger. It serves as the prerequisite foundation for preparing the Balance Sheet and Profit & Loss (P&L) statements.

---

## Section 2: Concurrency, Locking & Transactions

### Q6: How do you prevent deadlocks when executing high-concurrency inter-account transfers?
**Answer:**
Deadlocks occur when two concurrent transactions attempt to lock the same two resources in reverse order:
- Transaction 1: Locks Account A, attempts to lock Account B.
- Transaction 2: Locks Account B, attempts to lock Account A.
This creates a circular-wait condition. To mathematically prevent this, the system enforces **deterministic resource acquisition order**. Accounts are always locked in ascending primary key order:
```java
UUID firstId = fromId.compareTo(toId) < 0 ? fromId : toId;
UUID secondId = fromId.compareTo(toId) < 0 ? toId : fromId;
Account first = accountRepository.findWithLockById(firstId);
Account second = accountRepository.findWithLockById(secondId);
```
Because both transactions acquire locks in identical primary key order, circular wait is impossible.

### Q7: Why is pessimistic locking (`SELECT ... FOR UPDATE`) preferred over optimistic locking (`@Version`) for bank account balances?
**Answer:**
Under high contention (e.g., multiple channel debits, recurring payments, and standing instructions hitting a busy merchant or corporate account simultaneously), optimistic locking causes frequent `OptimisticLockingFailureException` rollbacks. Retrying rolled-back transactions wastes database CPU and network bandwidth and can lead to thread starvation.
Pessimistic row locking (`SELECT ... FOR UPDATE`) serializes access at the database row level for the duration of the transfer transaction, guaranteeing deterministic execution without rollback storms.

### Q8: What is an Idempotency Key, and how is it implemented in core banking APIs?
**Answer:**
Network requests can experience packet loss, client timeouts, or retries. If a client attempts a $500 transfer and times out, retrying could debit the customer $1,000 if the server is not idempotent.
An `Idempotency-Key` (a unique UUID generated by the client) is sent in the HTTP request header. The server checks the `idempotency_records` table:
1. If the key exists and the status is `COMPLETED`, the cached response payload is immediately returned without re-executing business logic.
2. If the key is currently `PROCESSING`, the request is rejected with HTTP 409 Conflict.
3. If the key does not exist, a record is inserted, the transaction is executed, the response is persisted, and HTTP 200/201 is returned.

### Q9: What database isolation level should be used for core banking systems?
**Answer:**
Core banking systems typically operate on **READ COMMITTED** or **REPEATABLE READ** with explicit pessimistic row locks (`SELECT ... FOR UPDATE`).
While `SERIALIZABLE` provides the strongest isolation, it relies heavily on SSI (Serializable Snapshot Isolation) which throws serialization errors (`40001`) under write contention, requiring application-level retries. Using `READ COMMITTED` paired with deterministic pessimistic row locking achieves exact serializability for balance mutations while maintaining high throughput and low latency.

### Q10: How do Holds and Liens affect the calculation of Available Balance?
**Answer:**
A customer's Ledger Balance is the actual settled funds in the account. However, funds may be temporarily reserved (Holds, e.g., debit card pre-authorizations) or legally pledged (Liens, e.g., collateral or court garnishments).
The Available Balance formula is:
$$\text{Available} = \text{Ledger Balance} + \text{Approved Overdraft Limit} - \text{Active Holds} - \text{Active Liens} - \text{Product Minimum Balance}$$
Transactions can only proceed if the transaction amount is less than or equal to the Available Balance, preventing unauthorized overdrafts.

---

## Section 3: Architecture & System Design

### Q11: What are the trade-offs between a Modular Monolith and Microservices in Core Banking?
**Answer:**
- **Microservices Trade-offs**: In microservices, financial transfers across accounts require distributed transactions (Two-Phase Commit or Saga pattern). 2PC has high latency and single points of failure; Sagas require compensating transactions, during which balances can be temporarily inconsistent or overdrawn (an unacceptable risk in banking).
- **Modular Monolith Trade-offs**: A Modular Monolith allows ACID transactions across multiple bounded contexts (e.g., CASA Account + General Ledger + Limits) within a single database transaction. It enforces strict module boundaries using package visibility and ArchUnit tests while avoiding network latency and distributed failure modes. Microservices can still be extracted at the channel gateway or analytics boundaries.

### Q12: Why is the Business Date decoupled from the Operating System clock?
**Answer:**
In banking, financial events are tied to the official "Business Date" of the branch or clearing house. Server hardware clocks can drift, undergo NTP leaps, or differ across global timezones.
Furthermore, during End-of-Day (EOD) batch processing, operations must be conducted under the previous day's accounting books while the calendar date has already rolled past midnight. Decoupling time behind a `BusinessDateProvider` allows the system to deterministically execute EOD, back-dated value transactions, and calendar rollbacks in test environments.

### Q13: What is the Transactional Outbox Pattern, and why is it used?
**Answer:**
When an application needs to update a database (e.g., save an inter-bank payment) and publish an event to an external message broker (e.g., Kafka or clearing network), doing both without a distributed transaction introduces dual-write hazards (the database write succeeds, but the message publish fails).
The Transactional Outbox Pattern writes the event to an `outbox_events` table within the same ACID database transaction as the business entity. An asynchronous background worker (`OutboxPublisherService`) polls the outbox table, sends events to the broker, and updates their status to `PUBLISHED`, ensuring guaranteed at-least-once delivery.

### Q14: How does the End-of-Day (EOD) 12-Step Batch Pipeline achieve idempotency and restartability?
**Answer:**
The EOD pipeline decomposes nightly processing into distinct sequential steps:
1. Validate Tills -> 2. Freeze Posting -> 3. Post Accruals -> 4. Standing Instructions -> 5. Process Charges -> 6. Mature Deposits -> 7. Tax Withholding -> 8. Clear Outbox -> 9. Statements -> 10. Reconcile Subledgers -> 11. Roll Date -> 12. Unfreeze Posting.
Each step records its execution status in `batch_step_execution`. If Step 5 fails (e.g., network timeout), the pipeline halts. Upon restart, the orchestrator inspects the log, skips already-completed steps (Steps 1-4), and resumes execution from Step 5 without duplicating interest accruals or standing instruction debits.

---

## Section 4: Interest Math & Calculations

### Q15: How is daily balance interest calculated for Savings Accounts?
**Answer:**
Daily interest accrues on the end-of-day cleared balance:
$$\text{Daily Accrual} = \text{round}\left( \frac{\text{Cleared Balance} \times \text{Annual Rate}}{\text{Day Count Basis}} \right)$$
The day count basis is typically 365 (Actual/365) or 360 (Actual/360, Money Market).
In tiered interest products (slab pricing), the balance is sliced across tiers (e.g., 2% on first $10k, 3.5% on balance above $10k). Daily accruals accumulate in an accrual liability subledger and are credited to customer accounts at monthly or quarterly capitalization cycles.

### Q16: How is Compound Interest calculated on Fixed/Term Deposits?
**Answer:**
For fixed deposits with quarterly compounding:
$$A = P \left(1 + \frac{r}{n}\right)^{n \cdot t}$$
Where $P$ is principal, $r$ is annual rate, $n$ is compounding frequency (4 for quarterly), and $t$ is time in years.
In core banking, this is calculated using `BigDecimal` with 10 decimal digits of precision and rounded to minor currency units at each compounding milestone.

### Q17: What happens during Premature Closure of a Term Deposit?
**Answer:**
If a customer liquidates a term deposit before maturity:
1. The deposit no longer qualifies for the contracted tenure rate.
2. The system determines the effective rate for the elapsed tenure (e.g., completed 6 months instead of 2 years).
3. A penalty rate is deducted (e.g., contracted rate minus 1.00% penalty).
4. Interest is recomputed over the elapsed days. Excess accrued interest is reversed from the GL interest expense account, and the remaining net principal and earned interest are credited to the customer's settlement CASA account.

### Q18: What is Tax Deducted at Source (TDS) / Withholding Tax?
**Answer:**
Tax authorities require banks to deduct tax from interest earned by customers if total interest exceeds statutory thresholds within a financial year.
During interest payout or capitalization, `TdsCalculator` evaluates cumulative interest paid. If it crosses the threshold, the tax amount (e.g., 10%) is deducted from the customer's interest credit leg and credited to a government withholding tax liability GL (`205001 - Tax Withholding Liability`).

---

## Section 5: Maker-Checker & Security

### Q19: What is Maker-Checker dual control and why is it mandatory?
**Answer:**
Maker-Checker (also known as the Four-Eyes principle) is an internal risk control mechanism preventing fraud, insider threats, and operational errors. Any sensitive or irreversible action (e.g., opening high-value accounts, adjusting overdraft limits, waiving penalties, freezing accounts) must be initiated by one operator (Maker) and reviewed/approved by a different operator (Checker).
The system enforces:
$$\text{Checker.id} \ne \text{Maker.id}$$
If a user attempts to approve an authorization request they created, the domain layer throws `MakerCheckerSelfApprovalException`.

### Q20: How should sensitive personal identifiable information (PII) be stored in a core banking database?
**Answer:**
PII (such as Social Security Numbers, National ID numbers, passport numbers, and bank card PANs) must be encrypted at rest using AES-GCM-256 field-level encryption with keys managed in a Hardware Security Module (HSM) or secret manager (e.g., AWS KMS, HashiCorp Vault).
Furthermore, PII must be masked in API responses (e.g., `****-****-****-1234`), and log sanitization filters must redact sensitive fields from application logs to comply with PCI-DSS and GDPR.

### Q21: What is Step-Up Authentication?
**Answer:**
Step-Up Authentication is a risk-based security mechanism where an authenticated user is prompted for an additional factor of authentication (TOTP OTP, SMS OTP, or biometrics) only when attempting high-risk operations (such as initiating high-value transfers, adding new third-party beneficiaries, or changing account contact details). Low-risk browsing uses standard JWT bearer tokens.

### Q22: How does the system handle rotating refresh tokens securely?
**Answer:**
When an access token expires (typically 15 minutes), the client presents a refresh token. The server validates the token, issues a new short-lived access token, and **rotates the refresh token** (invalidating the old one and issuing a new one). If an old refresh token is reused, the security system detects potential token theft, immediately revokes all tokens associated with that user session, and forces re-authentication.

---

## Section 6: Compliance & AML

### Q23: How does Sanctions Screening work in Core Banking?
**Answer:**
Before onboarding a customer (CIF) or executing international clearing transfers, parties must be screened against government watchlists (e.g., OFAC SDN list, UN Sanctions, EU Consolidated list, and Politically Exposed Persons / PEP lists).
The screening engine applies exact matching and fuzzy name matching (Levenshtein distance, Jaro-Winkler, Soundex) across full names, aliases, and passport numbers. If a match exceeds the confidence threshold (e.g., >85%), the transaction or onboarding is placed in `SANCTION_PENDING` hold for manual compliance officer review.

### Q24: What is a Currency Transaction Report (CTR)?
**Answer:**
Under Anti-Money Laundering (AML) regulations (e.g., US Bank Secrecy Act), financial institutions must report any cash deposit or cash withdrawal exceeding a statutory threshold (e.g., $10,000) within a single business day.
The core banking system logs all cash transactions, and during EOD, the AML pipeline aggregates cash movements per customer tax ID. If total cash transactions exceed $10,000, an automated CTR filing event is generated in the compliance case management system.

### Q25: What is Structuring / Smurfing in AML, and how is it detected?
**Answer:**
Structuring (or smurfing) is the deliberate practice of splitting a large cash transaction into multiple smaller transactions below the reporting threshold (e.g., making three deposits of $3,500 on the same day or over consecutive days) to evade CTR detection.
Rule-based AML detection queries look for customers with cumulative cash transactions near the threshold (e.g., between $8,000 and $9,999 within a 3-day rolling window) and flag them for Suspicious Activity Report (SAR) investigation.

---

## Section 7: Channels, Clearing & Settlement

### Q26: What is the ISO 8583 standard, and how does a Core Banking Channel Gateway interact with it?
**Answer:**
ISO 8583 is the international standard for financial transaction card originated messages. It defines message type identifiers (MTIs, e.g., `0100` for Authorization Request, `0200` for Financial Presentment) and bitmap data elements (e.g., DE 3: Processing Code, DE 4: Transaction Amount, DE 41: Terminal ID).
The Channel Gateway receives network packets from ATM/POS switches, parses the ISO 8583 fields, maps them to internal Core Banking transfer commands, invokes `PostingEngineService`, and constructs an ISO 8583 response (`0110`/`0210`) with response code `00` (Approved) or error codes (e.g., `51` Insufficient Funds).

### Q27: How does ACH / Clearing House settlement differ from internal book transfers?
**Answer:**
An internal book transfer occurs between two accounts within the same core banking ledger, settling instantly in real time via an atomic journal entry.
An Automated Clearing House (ACH) or wire transfer involves another financial institution. The core banking system debits the customer's account and credits an **Interbank Clearing Suspense GL Account**. At scheduled clearing windows, batches of clearing files (e.g., NACHA, ISO 20022 `pacs.008`) are exchanged with the central clearing house. Net settlement occurs across the bank's central bank reserve account.

### Q28: How are ACH Returns and Dishonored Cheques handled?
**Answer:**
If an outward transfer is rejected by the beneficiary bank (e.g., account closed, invalid account number), the clearing house issues an ACH Return. The core banking system posts an offsetting reversal entry: crediting the customer's account and debiting the Clearing Suspense GL, while assessing return fees if applicable.
For cheques, when a cheque is presented at the teller desk, it enters a `CLEARING_HOLD` status until clearing window confirmation arrives. If the paying bank dishonors the cheque, the hold is released without settlement.

---

## Section 8: Testing & Verification Invariants

### Q29: What is ArchUnit, and how is it used to protect core banking architecture?
**Answer:**
ArchUnit is a Java testing library that enforces architectural rules via unit tests. In `atm-core-banking`, ArchUnit validates:
1. **No Field Injection**: Prohibits `@Autowired` on class fields, forcing constructor injection.
2. **Layer Separation**: Ensures classes in `com.atm.cbs.domain` never import or depend on classes in `com.atm.cbs.api` or presentation layers.
3. **Naming Conventions**: Ensures all Spring web controllers reside in `..api..` packages and end with `Controller`.
If an engineer violates architecture boundaries, the test suite fails immediately.

### Q30: How do you write automated stress tests to verify race conditions on account balances?
**Answer:**
Using multi-threaded execution pools (`ExecutorService`, `CountDownLatch`, `CompletableFuture`):
1. Spawn 10 concurrent threads transferring $10 back and forth between Account A and Account B 50 times simultaneously (500 total transfers).
2. The `CountDownLatch` releases all threads concurrently at the exact same instant to maximize lock contention.
3. Assert that:
   - Zero deadlock exceptions occurred.
   - The sum of Account A and Account B balances after the test equals the starting total balance.
   - The GL control account balance matches the subledger total.
This is implemented in `HighContentionBalanceStressTest`.

### Q31: What is a Fixed-Vector Test in financial calculations?
**Answer:**
A fixed-vector test asserts financial formulas against a pre-calculated, verified matrix of known inputs and expected outputs (often derived from regulatory tables or financial standards).
Instead of asserting random or calculated properties, the test verifies exact values (e.g., "Given balance $1,250,000.00 at 4.25% interest with 30 elapsed days in a 365-day year, expected interest is exactly $4,366.44"). This guarantees that future refactorings do not alter rounding behaviors or interest formulas.

### Q32: Why is testing against in-memory databases like H2 forbidden in production core banking suites?
**Answer:**
In-memory H2 databases have fundamentally different concurrency semantics, SQL dialects, locking implementations, and type systems compared to enterprise production databases like PostgreSQL 17. For instance, H2 does not replicate PostgreSQL row-level MVCC locking, `SELECT ... FOR UPDATE` contention behaviors, Flyway PostgreSQL syntax, or JSONB indexing.
Using Testcontainers with real PostgreSQL 17 ensures that integration tests execute against the exact database engine and concurrency characteristics that run in production.

---

## Section 9: Frontend & Operational Design

### Q33: How do Angular 22 Signals improve financial frontend performance?
**Answer:**
Traditional Angular change detection re-evaluates component trees across entire zones. Angular 22 Signals provide fine-grained, reactive state primitives (`signal()`, `computed()`, `effect()`).
When a teller updates a single denomination input (e.g., changing the count of $100 bills), only the computed total balance signal updates and re-renders, with zero unnecessary DOM re-renders of the customer lookup or transaction history tables.

### Q34: How is the Luhn Algorithm (Mod 10) utilized in core banking?
**Answer:**
The Luhn algorithm computes a checksum check-digit for account numbers and card numbers. In the teller cash desk and portal transfer forms, client-side validation runs the Luhn algorithm on every keystroke. This immediately catches manual typographical errors before an expensive network round-trip is made to the core banking database.

### Q35: How does the system handle database point-in-time recovery (PITR) and backups?
**Answer:**
The core banking database uses PostgreSQL Write-Ahead Logging (WAL) archiving combined with scheduled full base backups (via `scripts/db-backup.sh`). In the event of a catastrophic disaster, the database can be restored to any exact transaction or timestamp by restoring the latest base backup and replaying WAL records up to the desired point in time, ensuring zero data loss (RPO = 0) and minimal recovery time (RTO).
