# ATM-Core-Banking: System Learning Guide & Engineering Masterclass
## 10-Day Study Program, Core Banking Theory Deep-Dives, Hands-On Exercises, Demonstration Script, and 40+ Senior CBS Interview Q&A

**Document Identifier**: `DOC-12-LEARNING-GUIDE`  
**Classification**: Educational & Architectural Reference  
**Status**: APPROVED  

---

### 1. 10-Day Structured Study Plan for Senior CBS Engineers

This curriculum is structured for senior software engineers, architects, and technical leaders seeking deep mastery of core banking systems (CBS):

```mermaid
timeline
    title 10-Day CBS Mastery Curriculum
    Day 1 : Double-Entry Accounting & Bank Chart of Accounts
    Day 2 : Concurrency Control & Row Locking in Financial Ledgers
    Day 3 : Account Lifecycle & Maker-Checker Dual Controls
    Day 4 : Interest Calculation Engine & Day-Count Conventions
    Day 5 : Term Deposits (FD / RD) & Premature Penalties
    Day 6 : End-of-Day (EOD) Batch Architecture & Day Roll
    Day 7 : Inter-Bank Clearing (ACH / NEFT) & Cheque Operations
    Day 8 : Anti-Money Laundering (AML), CTR & Sanctions Screening
    Day 9 : Channel Gateways, HMAC Signatures & Outbox Events
    Day 10 : Financial Statements, Reconciliation & System Audit
```

| Day | Focus Area | Core Concepts & Required Reading | Hands-On Exercise |
|---|---|---|---|
| **Day 1** | **General Ledger & Double-Entry** | Assets, Liabilities, Equity, Revenue, Expense; Normal balances; Reversal-only accounting; Immutable journals. | Inspect `src/main/resources/db/migration/V4__...sql` and trace a cash deposit journal. |
| **Day 2** | **Concurrency & Deadlock Safety** | Pessimistic locking (`SELECT FOR UPDATE`); Deterministic lock ordering (`min(id1, id2)`); Lost-update prevention. | Run `HighContentionBalanceStressTest` and observe lock serialization logs. |
| **Day 3** | **Dual Control (Maker-Checker)** | Four-eyes principle; Segregation of duties; Account state machines (`DRAFT` $\to$ `ACTIVE`). | Submit an account opening as a CSR and attempt to approve it with the same user. |
| **Day 4** | **Interest Calculation Engines** | Daily balance method; Actual/365 vs Actual/360; Progressive rate slabs; TDS withholding tax math. | Verify fixed-vector calculations in `DailyBalanceInterestEngineTest`. |
| **Day 5** | **Term Deposit Lifecycles** | Compound interest formulas; Auto-rollover instructions; Premature liquidation penalties; RD schedules. | Book a Fixed Deposit, simulate premature liquidation, and inspect penalty journal legs. |
| **Day 6** | **EOD Batch Pipeline** | Business Date vs Clock; 12-step restartable batch pipeline; Step failure recovery; Atomic day roll. | Trigger an EOD run in `/admin/batch/eod`, inject a step failure, and trigger step retry. |
| **Day 7** | **Clearing & Payment Rails** | Outward vs Inward clearing; Settlement files; Cheque clearing float; Cheque bounce penalties. | Present a cheque against an account with insufficient balance and verify bounce fee posting. |
| **Day 8** | **AML & Compliance** | CTR threshold reporting ($\ge \$10,000$); Structuring pattern detection; Sanctions fuzzy name matching. | Execute two $\$9,500$ deposits within 48 hours and inspect the generated AML alert queue. |
| **Day 9** | **Channel Integration & Outbox** | HMAC-SHA256 request signing; ATM/POS debit idempotency; Transactional outbox event dispatching. | Craft an HMAC signature using curl and invoke the Channel Gateway balance inquiry. |
| **Day 10** | **Reconciliation & Auditing** | Subledger-to-GL automated reconciliation; Trial balance; Balance sheet equation; Immutable audit logs. | Inject a discrepancy into a subledger balance and observe the reconciliation workbench alert. |

---

### 2. Core Banking Concept Deep-Dives

#### 2.1 Double-Entry Bookkeeping vs Single-Entry Ledger
In standard web applications, account balance is often stored as a single numeric column mutated via `UPDATE account SET balance = balance + amount`. In enterprise banking, this is an unacceptable vulnerability:
- A single column update provides zero mathematical proof of where funds originated or where they were transferred.
- Any bug or unauthorized database modification destroys accounting integrity with zero audit trail.
- By contrast, **Double-Entry Bookkeeping** enforces the universal conservation law:
  $$\sum \text{Debits} \equiv \sum \text{Credits}$$
  Every monetary movement is an immutable `JournalEntry` containing at least two balanced `PostingLeg` records. Balance is the mathematically proven sum of historical postings. Corrections are executed solely via compensating **Reversal Journals**, preserving a permanent historical record.

#### 2.2 Value Date vs Posting Date
- **Posting Date (Book Date)**: The official accounting/business date on which the transaction is committed into the ledger.
- **Value Date**: The contractual date from which the transaction begins earning (or incurring) interest.
- *Real-World Example*: If a customer deposits an out-of-station cheque on Friday (Posting Date = Friday), funds may not clear until Tuesday. The bank may credit the ledger balance immediately but set the Value Date to Tuesday, ensuring interest does not accrue during the clearing float.

#### 2.3 Shadow Balances: Available Balance vs Ledger Balance
A bank account has multiple balance dimensions:
1. **Ledger Balance**: The exact posted book balance ($\sum \text{Credits} - \sum \text{Debits}$).
2. **Available Balance**: What the customer can actually spend right now.
   $$\text{Available} = \text{Ledger} + \text{OverdraftLimit} - \text{Holds} - \text{Liens} - \text{MinBalance}$$
Temporary holds (e.g., hotel check-in card authorization of $\$200$) decrease Available Balance immediately to prevent double-spending, while leaving Ledger Balance untouched until final capture or expiry.

#### 2.4 The End-of-Day (EOD) Pipeline and the Day Roll
A bank's core system does not tick with the computer's wall clock. It operates on an explicit **Business Date**.
During the day, transactions are processed in real-time. At branch closing, the system enters `EOD_PROCESSING`.
A sequenced pipeline executes batch tasks:
1. Verify all teller cash drawers are reconciled and closed.
2. Execute due recurring standing instructions.
3. Compute daily interest accruals for thousands of accounts.
4. Capitalize monthly interest and deduct withholding taxes.
5. Snapshot daily balances for historical reporting.
6. Verify Subledger == GL control accounts.
7. Execute the **Day Roll**: Atomically increment `current_business_date` from $T$ to $T+1$.

---

### 3. Guided System Demonstration Walkthrough Script

Follow this script to demonstrate the complete system to stakeholders:

#### Step 1: Launch Stack & Seed Data
```bash
# Start PostgreSQL, Backend, Frontend, and Dev Outbox
docker compose up -d

# Verify containers are healthy
docker compose ps

# Seed demo data (branches, users, products, sample customers)
./scripts/seed-data.sh
```

#### Step 2: Teller Counter Shift & Cash Deposit
1. Open browser to `http://localhost:4200/teller`.
2. Log in as Teller: `priya.teller` / `Password123!` (TOTP: `123456`).
3. Click **"Open Shift Till"**. Enter $\$10,000.00$ cash requisition from vault. Confirm till opened.
4. Navigate to **"Cash Desk"**. Enter account `001-SAV-000101-1`.
5. Enter cash deposit of $\$500.00$ (Denominations: $5 \times \$100$).
6. Click **"Post Deposit"**. Observe instant balance update and printed counter receipt voucher.

#### Step 3: Maker-Checker Account Opening Workflow
1. Navigate to **"Account Opening"**. Select customer `CIF-1002` (Carlos Gomez).
2. Select Product: **"Standard Savings Deposit"**. Initial deposit: $\$250.00$.
3. Click **"Submit for Authorization"**. Account created in `PENDING_APPROVAL`.
4. Log out. Log in as Branch Manager: `marcus.manager` / `Password123!`.
5. Open **"Approval Inbox"**. Inspect Carlos Gomez's pending account opening.
6. Click **"Authorize Account"**. System assigns calculated account number with Luhn check digit (`001-SAV-000102-4`).

#### Step 4: Customer Internet Banking Transfer with Step-Up 2FA
1. Open browser to `http://localhost:4200/portal`.
2. Log in as Customer: `anita.customer` / `Password123!` (TOTP: `123456`).
3. View dashboard cards showing active savings account with $\$5,000.00$ balance.
4. Click **"Transfer Funds"** $\to$ **"Inter-Bank Wire"**. Enter amount $\$2,500.00$.
5. Notice high-value transfer triggers **Step-Up 2FA modal**.
6. Open dev notification outbox drawer at bottom right. Copy 6-digit OTP (`782914`).
7. Paste OTP into challenge modal and confirm. Transfer executes. Ledger reflects debit.

#### Step 5: End-of-Day Batch Execution & General Ledger Audit
1. Open browser to `http://localhost:4200/admin`.
2. Log in as Operations Officer: `elena.ops` / `Password123!`.
3. Navigate to **"EOD Pipeline Monitor"**. Click **"Trigger EOD Batch"**.
4. Watch 12 sequential pipeline steps transition from `RUNNING` to `COMPLETED`.
5. Observe Day Roll advancing business date to tomorrow.
6. Navigate to **"Financial Reports"** $\to$ **"Trial Balance"**.
7. Confirm Total Debits equal Total Credits ($\Delta = \$0.00$).

---

### 4. 40+ Senior CBS Engineer Technical Interview Questions & Answers

#### Core Accounting & Ledger
1. **Q: Why is double-entry bookkeeping mandatory in core banking instead of single-entry balance columns?**  
   *A*: Single-entry balance columns lack mathematical proof of origin and destination, can be altered arbitrarily without an audit trail, and cannot guarantee that money is conserved. Double-entry bookkeeping guarantees that every debit has an equal and offsetting credit ($\sum DR \equiv \sum CR$), creating a self-balancing, verifiable ledger.

2. **Q: In banking accounting, why are customer deposit accounts classified as Liabilities?**  
   *A*: Customer deposits represent money that depositors have entrusted to the bank, which the bank is legally obligated to return upon demand. Therefore, deposits are liabilities of the bank. A customer deposit increases the bank's liability (Credit), while the physical cash received increases the bank's assets (Debit).

3. **Q: What is the normal balance of an Asset, Liability, Equity, Revenue, and Expense account?**  
   *A*: Assets: Debit; Liabilities: Credit; Equity: Credit; Revenue: Credit; Expenses: Debit.

4. **Q: Why are financial journal entries immutable? How do you correct an erroneous transaction?**  
   *A*: Financial regulations and auditing standards prohibit modifying or deleting posted financial entries. Corrections are executed exclusively through compensating Reversal Journals that negate the original posting legs by swapping debits and credits, preserving a complete audit trail.

5. **Q: What is a Control Account in a General Ledger?**  
   *A*: A Control Account is a summary GL account (e.g., GL `201001` Savings Control) that represents the aggregate balance of all individual customer subledger accounts of that product class. In a balanced system, the sum of all customer subledgers must equal the control account.

#### Concurrency & Concurrency Control
6. **Q: How does `atm-core-banking` prevent race conditions when two ATMs withdraw from the same account simultaneously?**  
   *A*: The system uses PostgreSQL row-level pessimistic locking (`SELECT ... FOR UPDATE`). The first transaction acquires exclusive lock on the account row, validates available balance, debits the balance, and commits. The second transaction blocks until the lock is released, then re-evaluates the updated available balance under its own lock, rejecting if funds are insufficient.

7. **Q: How do you prevent deadlocks during concurrent inter-account transfers?**  
   *A*: By implementing **Deterministic Lock Ordering**. When transferring between Account A and Account B, the service sorts the account primary keys numerically and always acquires locks in ascending order (`min(id_A, id_B)` first, then `max(id_A, id_B)`). Because all threads acquire locks in the exact same sequence, circular waits are mathematically impossible, precluding deadlocks.

8. **Q: Why not use Optimistic Locking (`@Version`) for high-throughput teller postings?**  
   *A*: Under high contention (e.g., payroll batches or shared till accounts), optimistic locking causes high retry rates and transaction aborts (`OptimisticLockException`), degrading throughput. Pessimistic locking queues requests cleanly without aborting.

#### Business Date & EOD Processing
9. **Q: Why must a core banking system decouple from the operating system clock?**  
   *A*: A bank operates on an official accounting "Business Date". During End-of-Day batch processing, the business date must remain static while interest accruals, charges, and reports are finalized, even if the batch crosses midnight wall-clock time. Furthermore, business dates skip weekends and gazetted holidays.

10. **Q: What does "idempotent and restartable" mean in the context of an EOD batch pipeline?**  
    *A*: If a step in an EOD pipeline fails (e.g., Step 5 fails due to a network glitch), the operator can fix the root cause and restart the pipeline from Step 5. Steps 1 through 4 are not re-executed, preventing duplicate interest accruals or double postings.

11. **Q: What is the difference between Interest Accrual and Interest Capitalization?**  
    *A*: Accrual is the daily recognition of interest expense incurred by the bank, posted to an expense GL and an accrued payable GL. Capitalization (posting) is the periodic transfer of that accumulated interest directly into the customer's account principal, making it available for withdrawal and subsequent compounding.

12. **Q: Explain the Actual/365 vs Actual/360 day-count conventions.**  
    *A*: Actual/365 divides the annual interest rate by 365 days (or 366 in leap years) and multiplies by actual elapsed days. Actual/360 divides the annual rate by 360 days, which yields a slightly higher daily interest payout (favors depositors on liabilities, favors the bank on loans).

13. **Q: What is Tax Deducted at Source (TDS) and how is it accounted for?**  
    *A*: TDS is statutory withholding tax deducted from interest earnings before payout to the customer. When capitalizing interest of $\$100$ at a 10% TDS rate, the customer account is credited with $\$90$, and $\$10$ is credited to Liability GL `203001` (TDS Payable) for government remittance.

#### Products, Accounts & Governance
14. **Q: What is the Maker-Checker (Four-Eyes) principle, and how is it enforced?**  
    *A*: It is a governance control requiring two distinct authorized individuals to execute a sensitive action (one to initiate/make, one to review/authorize). It is enforced by validating $Maker \ne Checker$ at the service layer and via a database constraint `CHECK (maker_user_id != checker_user_id)`.

15. **Q: How does an Amount Hold differ from a Lien?**  
    *A*: An Amount Hold is a temporary operational reservation of funds (e.g., card pre-authorization, cheque clearing hold) with a defined expiration date. A Lien is a formal, enduring legal or collateral encumbrance (e.g., loan collateral or court order) that remains active until formally lifted by compliance.

16. **Q: Why are monetary amounts represented as `long` minor units instead of `double` or `BigDecimal`?**  
    *A*: `double` and `float` use binary floating-point representation, causing catastrophic rounding errors ($0.1 + 0.2 \ne 0.3$). `long` represents exact integer minor units (e.g., cents), guaranteeing zero precision loss and high performance. `BigDecimal` is reserved for interest and FX rate formulas where fractional scale is required before rounding.

17. **Q: How does the Luhn algorithm protect account numbers?**  
    *A*: It calculates a modulus-10 check digit based on alternating doubled digits. It detects 100% of single-digit transcription errors and almost all adjacent digit transposition errors made during manual entry.

18. **Q: What is an account mandate?**  
    *A*: A mandate specifies the legal operating authority for an account (e.g., "Single", "Either or Survivor", "Jointly"). Joint accounts with "Jointly" mandates require multiple signatories to authorize debits.

19. **Q: What happens when an account becomes Dormant?**  
    *A*: If an account has zero customer-initiated transactions for a statutory period (e.g., 730 days), EOD transitions it to `DORMANT`. Automated channel debits are blocked to prevent unauthorized withdrawals until the customer completes KYC re-verification.

20. **Q: What is an Overdraft Limit and how does it affect Available Balance?**  
    *A*: An overdraft limit allows a current account to maintain a negative balance up to the agreed limit. Available balance formula adds the overdraft limit: $\text{Available} = \text{Ledger} + \text{OverdraftLimit} - \text{Holds} - \text{Liens} - \text{MinBal}$.

#### AML, Compliance & Risk
21. **Q: What is a Currency Transaction Report (CTR)?**  
    *A*: A mandatory regulatory filing triggered whenever physical cash deposits or withdrawals equal or exceed a statutory threshold (e.g., $\$10,000.00$) on a single business date.

22. **Q: What is Structuring (Smurfing) and how does the system detect it?**  
    *A*: Structuring is the intentional splitting of large cash transactions into amounts just below the reporting threshold (e.g., depositing $\$9,500$ twice) to evade CTR detection. The system detects structuring using a sliding-window analyzer that flags multiple sub-threshold deposits within 72 hours.

23. **Q: How does fuzzy sanctions screening work?**  
    *A*: It compares customer names and aliases against government sanctions lists (OFAC / UN) using Levenshtein distance matching and token intersection, flagging similarities $\ge 85\%$ for compliance review.

24. **Q: What is a Suspicious Activity Report (SAR)?**  
    *A*: A confidential filing submitted by compliance officers to financial intelligence authorities when an AML case investigation confirms suspicious, unstructured, or potentially illicit transaction patterns.

#### Architecture, Security & Distributed Patterns
25. **Q: Why adopt a Modular Monolith over Microservices for a Core Banking System?**  
    *A*: Core banking requires absolute ACID consistency across customer accounts and the General Ledger. Microservices introduce distributed transactions (sagas, 2PC) that risk ledger imbalances and eventual consistency anomalies during network partitions. A modular monolith provides single-database ACID reliability while maintaining clean module boundaries.

26. **Q: How does the Transactional Outbox pattern solve the dual-write problem?**  
    *A*: In banking, publishing an event to a message broker during a database transaction risks partial failure (DB commits, message fails, or vice versa). The outbox pattern writes domain events to an `outbox_event` table within the same database transaction. An asynchronous poller dispatches events reliably.

27. **Q: How does the `Idempotency-Key` header prevent double charges?**  
    *A*: Clients submit a unique UUID with mutating requests. The server hashes the payload and stores the response in `idempotency_record`. If the client retries the request due to a network timeout, the server detects the key, verifies payload hash, and returns the cached response without re-executing balance mutations.

28. **Q: How does refresh token rotation with reuse detection protect staff sessions?**  
    *A*: Every time an access token is refreshed, the existing refresh token is invalidated, and a new one is issued within the same family. If an attacker attempts to reuse an old stolen refresh token, the server detects reuse and immediately invalidates the entire family, terminating all active sessions for that user.

29. **Q: What is Field-Level Encryption and why is it used?**  
    *A*: It is the application-level encryption (AES-GCM-256) of specific sensitive database columns (tax identifiers, national IDs) before persistence. Even if an attacker obtains an unauthorized SQL database dump, the sensitive PII remains cryptographically unreadable.

30. **Q: Why does the system enforce `open-in-view=false` in Spring Boot?**  
    *A*: Keeping the database session open during view rendering (`Open Session in View`) allows controllers to lazily load associations outside transaction boundaries, causing uncontrolled N+1 database queries and holding connection pool slots open unnecessarily.

#### Fixed & Recurring Deposits
31. **Q: How is premature closure interest calculated on a Fixed Deposit?**  
    *A*: The bank determines the elapsed tenure, looks up the base interest rate applicable to that shorter elapsed tenure, deducts a contractual penalty rate (e.g., 1.00%), and recalculates interest on the principal. Excess accrued interest on the General Ledger is reversed.

32. **Q: What are the three standard maturity instructions for a Fixed Deposit?**  
    *A*: (1) Auto-renew principal and interest (full rollover); (2) Auto-renew principal and payout accrued interest to savings account; (3) Payout total principal and interest to savings account (close deposit).

33. **Q: How does a Recurring Deposit schedule track missed instalments?**  
    *A*: Each monthly instalment is an individual record in `rd_instalment_schedule`. If an instalment remains unpaid beyond the grace period, EOD marks it `OVERDUE` and assesses a fixed penalty fee.

#### Clearing & Cheques
34. **Q: What is the difference between Inward Clearing and Outward Clearing?**  
    *A*: Outward Clearing refers to cheques or electronic transfers deposited by the bank's customers drawn on external banks. Inward Clearing refers to cheques or transfers drawn on the host bank presented by external institutions for debit settlement.

35. **Q: What is Cheque Float?**  
    *A*: Cheque float represents funds credited to an account or transit account before they are actually settled and collected from the paying bank. The system uses GL `103001` (Cheques in Transit) and amount holds to manage float.

36. **Q: What happens when a customer issues a Stop-Payment order on a cheque?**  
    *A*: The cheque leaf status transitions to `STOPPED`. If the cheque is subsequently presented at the counter or clearing house, the system rejects presentment with `ERR_CHEQUE_STOPPED`.

#### Accounting Statements & Reconciliation
37. **Q: What is a Trial Balance and what does it prove?**  
    *A*: A Trial Balance lists all General Ledger accounts and their net debit or credit balances. It proves that total debits equal total credits ($\sum DR \equiv \sum CR$), verifying that no single-sided or unbalanced journals exist in the system.

38. **Q: What is the fundamental accounting equation of the Balance Sheet?**  
    *A*: $\text{Assets} \equiv \text{Liabilities} + \text{Equity}$.

39. **Q: How does Subledger-to-GL reconciliation work?**  
    *A*: An automated job sums the live ledger balances of all individual customer accounts in a product and compares that sum against the controlling GL account balance. Any variance triggers a `recon_discrepancy` record and alerts finance.

40. **Q: What is a Suspense Account and when is it used?**  
    *A*: A temporary holding GL account (e.g., `204002`) used to park funds when an entry cannot be immediately allocated to its definitive destination (such as an inward clearing transfer with an invalid customer account number).
