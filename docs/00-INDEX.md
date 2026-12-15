# ATM-Core-Banking: System Specification & Technical Blueprint
## Document Index, Terminology, and Architectural Precedence Rules

**Document Identifier**: `DOC-00-INDEX`  
**System Name**: ATM-Core-Banking (Core Banking System)  
**Specification Version**: `1.0.0`  
**Target Platform**: Java 21, Spring Boot 4.1.2, PostgreSQL 17, Angular 22.2  
**Classification**: Technical Architecture & Domain Specification  

---

### 1. Document Index and Navigation Map

This specification suite documents the architecture, domain design, security controls, ledger invariants, business logic, API contracts, frontend interfaces, and operational procedures for `atm-core-banking`.

| Document Name | File Path | Scope & Contents |
|---|---|---|
| **00: Index & Precedence** | [`docs/00-INDEX.md`](00-INDEX.md) | Specification index, precedence rules, actor taxonomy, banking glossary. |
| **01: Product & Scope** | [`docs/01-PRODUCT-AND-SCOPE.md`](01-PRODUCT-AND-SCOPE.md) | Product overview, personas, customer/staff journeys, scope, and non-functional requirements. |
| **02: Architecture** | [`docs/02-ARCHITECTURE.md`](02-ARCHITECTURE.md) | Modular monolith topology, package-by-feature layout, ArchUnit rules, ports/adapters, business date engine, concurrency model, ADR catalog. |
| **03: Domain & Database** | [`docs/03-DOMAIN-AND-DATABASE.md`](03-DOMAIN-AND-DATABASE.md) | Domain ERD, Flyway SQL migrations (V1 to V17), chart of accounts, state machine tables, index strategy. |
| **04: API Specification** | [`docs/04-API-SPEC.md`](04-API-SPEC.md) | OpenAPI 3.1 specification, REST conventions, RFC 9457 errors, staff/back-office/customer/channel endpoints, JSON schemas, event catalog. |
| **05: Business Rules** | [`docs/05-BUSINESS-RULES.md`](05-BUSINESS-RULES.md) | Mathematical formulas, posting recipes for transaction codes, balance calculation, interest engine, FD/RD math, EOD pipeline, worked examples. |
| **06: Security & Compliance** | [`docs/06-SECURITY.md`](06-SECURITY.md) | Threat model, JWT + rotating refresh tokens, TOTP 2FA, RBAC matrix, maker-checker enforcement, field encryption, audit logging. |
| **07: Backend Standards** | [`docs/07-BACKEND-STANDARDS.md`](07-BACKEND-STANDARDS.md) | Java 21/Spring Boot 4.1.2 standards, JPA/Hibernate rules, transaction boundaries, deterministic locking, error propagation, JaCoCo gates. |
| **08: Frontend Spec** | [`docs/08-FRONTEND-SPEC.md`](08-FRONTEND-SPEC.md) | Angular 22 architecture (signals, standalone), design tokens, light/dark themes, Branch, Admin, and Customer portal screens. |
| **09: DevOps & Operations** | [`docs/09-DEVOPS-AND-QUALITY.md`](09-DEVOPS-AND-QUALITY.md) | Multi-stage Dockerfiles, Docker Compose topology, CI pipeline, Prometheus metrics, Logback JSON logging, verification scripts. |
| **11: Test Plan** | [`docs/11-TEST-PLAN.md`](11-TEST-PLAN.md) | Test suite catalog, financial invariant proofs, concurrency stress testing, security matrix, Playwright E2E suites. |
| **12: Learning Guide** | [`docs/12-LEARNING-GUIDE.md`](12-LEARNING-GUIDE.md) | Study program, engineering exercises, guided demo script, banking Q&A. |

---

### 2. Normative Precedence and Conflict Resolution

If a discrepancy or perceived conflict arises across project artifacts, the following hierarchy of authority governs all design and implementation choices:

1. **Safety & Financial Invariant Law (Highest Precedence)**:
   - Money is strictly represented as an immutable `long` integer representing minor currency units (e.g., cents, paise, pence). No floating-point or double-precision representations are permitted under any circumstance.
   - The General Ledger is strictly double-entry, immutable, and append-only. Debits must equal credits for every journal entry ($\sum Debit \equiv \sum Credit$). Journal entries are never edited or deleted; corrections occur solely through explicit reversal journals.
   - Concurrency control must guarantee zero lost updates, zero phantom reads, and zero deadlocks through deterministic pessimistic locking (ordering locks by primary account identifier ascending).
   - Segregation of duties (Maker-Checker / Four-Eyes principle) cannot be bypassed: a maker cannot approve their own action.
2. **Business Rules & Accounting Recipes (`docs/05-BUSINESS-RULES.md`)**:
   - Governs exact mathematical calculations, rounding conventions (`RoundingMode.HALF_UP`), interest day-count algorithms, balance derivation formulas, and transaction posting recipes.
3. **Domain Model & Database Schema (`docs/03-DOMAIN-AND-DATABASE.md`)**:
   - Governs table definitions, column constraints, primary/foreign keys, indexes, and database-level state machine constraints.
4. **API Specification (`docs/04-API-SPEC.md`)**:
   - Governs HTTP verb selection, URL routing, request/response payload schemas, header requirements (`Idempotency-Key`, `X-Correlation-ID`), and error payload structures (RFC 9457).
5. **Security & Identity Architecture (`docs/06-SECURITY.md`)**:
   - Governs token lifecycles, hashing algorithms, encryption schemes, role-to-privilege bindings, and audit log formats.
6. **Architecture & Engineering Standards (`docs/02-ARCHITECTURE.md`, `docs/07-BACKEND-STANDARDS.md`, `docs/08-FRONTEND-SPEC.md`)**:
   - Governs package boundaries, dependency directions, framework versions, component patterns, and code hygiene rules.
7. **Implementation Plan & Test Plan (`docs/10-IMPLEMENTATION-PLAN.md`, `docs/11-TEST-PLAN.md`)**:
   - Governs execution sequencing and testing gates.

---

### 3. Actor Taxonomy & System Roles

The system enforces strict multi-tenant branch boundaries and role-based access control (RBAC). The following actors interact with the core banking system:

```mermaid
flowchart TD
    subgraph ExternalChannels ["External Channels & Customers"]
        CUST["Retail / Corporate Customer<br/>(Internet Banking)"]
        CHAN["Channel Partner / Switch<br/>(ATM, POS, Mobile Network)"]
        CLEAR["Simulated Clearing House<br/>(NEFT / RTGS Settlement)"]
    end

    subgraph BranchStaff ["Branch Staff (Branch Scoped)"]
        TELLER["Teller / Cashier<br/>(Cash, Cheques, Till Operations)"]
        CSR["Customer Service Rep (CSR)<br/>(CIF, Account Opening Maker)"]
        BM["Branch Manager<br/>(Checker, Limit Overrides, Day Close)"]
    end

    subgraph BackOfficeStaff ["Back-Office Staff (Enterprise Scoped)"]
        OPS["Operations Officer<br/>(EOD Operator, Clearing Processor)"]
        FIN["Finance / GL Officer<br/>(Chart of Accounts, Reconciliation)"]
        COMP["Compliance Officer<br/>(AML Alerts, PEP/Sanctions, CTR)"]
        AUD["Internal Auditor<br/>(Read-Only System & Audit Trail)"]
        ADM["System Administrator<br/>(Users, Branches, Configuration)"]
    end

    ExternalChannels -->|OAuth2 / Customer Auth / HMAC| GATEWAY["ATM Core Banking Gateway"]
    BranchStaff -->|Staff JWT + Branch Header| GATEWAY
    BackOfficeStaff -->|Staff JWT + 2FA| GATEWAY
```

| Actor / Role Code | Scope | Primary Responsibilities & Permissions |
|---|---|---|
| `ROLE_TELLER` | Branch | Operates assigned cash till, performs cash deposits/withdrawals, accepts cheque deposits, initiates internal counter transfers, issues counter receipts, views customer balance/signatures. |
| `ROLE_CUSTOMER_SERVICE` | Branch | Creates and updates CIF records, captures KYC documents, initiates account opening requests (Maker), updates customer contact info, registers beneficiaries, issues cheque books. |
| `ROLE_BRANCH_MANAGER` | Branch | Acts as primary Checker for branch maker requests (approves accounts, limit changes, fee waivers), authorizes transactions exceeding teller limits, oversees vault-till cash balancing, executes branch day-open and day-close. |
| `ROLE_OPERATIONS` | Global / Enterprise | Monitors and triggers End-of-Day (EOD) batch pipelines, resolves batch step failures, processes inward/outward inter-bank clearing files, manages standing instruction exceptions, handles cheque clearing batches. |
| `ROLE_FINANCE` | Global / Enterprise | Manages General Ledger chart of accounts, inspects trial balance, balance sheet, and profit & loss statements, reviews financial subledger-to-GL reconciliations, manages tax (TDS) remittance records. |
| `ROLE_COMPLIANCE_OFFICER` | Global / Enterprise | Investigates AML alerts (CTR threshold breaches, structuring patterns, velocity anomalies), reviews PEP and sanctions screening hits, manages AML case workflows (escalate, dismiss, file report), maintains system blacklists. |
| `ROLE_AUDITOR` | Global / Enterprise | Read-only access across the entire system: customer records, financial journals, posting history, security audit trail, maker-checker logs, compliance filings, and system configuration. |
| `ROLE_ADMIN` | Global / Enterprise | Manages staff user accounts, role assignments, branch master data, system parameters, calendar schedules, and product definitions. Cannot execute financial transactions or approve maker requests. |
| `ROLE_CUSTOMER` | Self (Owned Accounts Only) | Authenticated retail or corporate account holder. Views owned balances and transaction statements, initiates own-account and third-party transfers, executes inter-bank transfers with OTP step-up, books and manages FDs/RDs, requests cheque books. |
| `CHANNEL_PARTNER` | Machine-to-Machine | External ATM, POS switch, or mobile banking gateway authenticated via service credentials and HMAC-SHA256 request signatures. Executes balance inquiries, mini-statements, and channel debit/credit transfers. |

---

### 4. Comprehensive Core Banking Glossary

Below are normative definitions for over 100 core banking, accounting, financial risk, and architectural concepts implemented within `atm-core-banking`:

#### A
1. **Account Mandate**: The legally binding operating instructions governing an account (e.g., Single, Either or Survivor, Jointly, Any Two to Operate).
2. **Account Numbering Scheme**: Deterministic, structured account identifier incorporating branch identifier, product code, sequence number, and a Luhn check digit.
3. **Accrual (Interest Accrual)**: The daily recognition of interest income or expense incurred on an account before it is capitalized or paid out, adhering to the accrual accounting principle.
4. **Actual/360 Day-Count**: Day-count convention where interest is calculated based on the actual number of elapsed days divided by a 360-day nominal year.
5. **Actual/365 Day-Count**: Day-count convention where interest is calculated based on the actual number of elapsed days divided by a 365-day (or 366-day leap) calendar year.
6. **AML (Anti-Money Laundering)**: Regulatory framework and software controls designed to prevent financial criminals from disguising illegally obtained funds as legitimate income.
7. **Amount Hold (Hold)**: A temporary reservation of funds on an account for a specific purpose (e.g., card pre-authorization, pending cheque clearance) which reduces available balance but does not affect ledger balance until settled or expired.
8. **Append-Only Ledger**: A database storage strategy wherein journal entries are exclusively inserted and never updated or deleted, guaranteeing historical auditability.
9. **ArchUnit**: A Java architecture testing library used to assert layered architecture, circular dependency freedom, and naming conventions via automated tests.
10. **Asset Account**: A General Ledger account representing resources owned by or owed to the bank (e.g., Cash in Vault, Loans, Reserves at Central Bank). Normal balance is Debit.
11. **Audit Trail**: An immutable, chronological record of system events detailing who performed what action, when, from which IP/station, and the exact state delta before and after the change.
12. **Available Balance**: The portion of funds in an account that the customer can immediately withdraw or transfer. Calculated as: $Available = LedgerBalance + OverdraftLimit - Holds - Liens - MinimumBalance$.

#### B
13. **Back-Office**: Administrative, operational, compliance, and accounting departments of a bank that do not directly interact with counter customers.
14. **Balance Sheet**: A primary financial statement reflecting the financial position of the bank at a specific date, adhering to the fundamental equation: $Assets = Liabilities + Equity$.
15. **Bank Identification Number (BIN) / Routing Transit Number**: Structured identifier representing the financial institution in payment rails and cheque clearing.
16. **Beginning-of-Day (BOD)**: The operational phase wherein system controls, calendars, exchange rates, and daily limits are initialized for the new business date.
17. **Beneficiary**: A pre-registered external or internal counterparty account designated to receive fund transfers, often subject to a cooling-off period upon registration.
18. **Blacklist / Blocklist**: A curated list of individuals, entities, or account identifiers barred from conducting financial transactions due to fraud or legal sanction.
19. **BOM (Bill of Materials)**: In Maven/Gradle dependency management, a curated set of library versions tested to work cohesively without dependency version conflicts.
20. **Branch**: A physical or logical operating unit of the bank possessing its own vault, tills, staff, and general ledger sub-entity accounting code.
21. **Business Date (Accounting Date)**: The official working calendar date of the core banking system, decoupled from the operating system wall-clock time, advanced only upon successful completion of the End-of-Day pipeline.

#### C
22. **Capitalization (Interest Posting)**: The formal transfer of accrued interest balance into the principal ledger balance of an account, making it subject to future compounding.
23. **Cash In Vault**: Physical currency held in the secure central branch storage, represented in the General Ledger under Asset GL `101001`.
24. **Cash In Till**: Physical currency held in an individual teller's station cash drawer, represented in the General Ledger under Asset GL `101002`.
25. **Channel API**: High-throughput REST API exposed to peripheral delivery channels (ATMs, POS terminals, Internet Banking, Mobile Apps) requiring cryptographic request signing.
26. **Chart of Accounts (COA)**: A structured, hierarchical categorization of all General Ledger accounts utilized by the bank, classified into Assets, Liabilities, Equity, Revenue, and Expense.
27. **Checker**: The authorizing officer in a Maker-Checker workflow who reviews and either approves or rejects a pending operation submitted by a Maker.
28. **Cheque Book**: A numbered series of pre-printed negotiable draft instruments issued to current or savings account holders for payment disbursement.
29. **Cheque Clearing**: The multi-step process of presenting a deposited cheque to the paying institution, verifying signatures/funds, and executing settlement.
30. **Cheque Leaf**: An individual cheque within a cheque book, tracked through states: Unused, Deposited, Cleared, Bounced, Stopped, or Cancelled.
31. **CIF (Customer Information File)**: A unified master data record capturing the complete demographic, identity, tax, and relationship profile of a legal individual or corporate entity.
32. **Clearing House**: A central entity or simulated rail (e.g., Automated Clearing House / NEFT) through which banks exchange batched debit and credit transactions.
33. **Compound Interest**: Interest computed on the initial principal and the accumulated interest from prior capitalization periods.
34. **Contra Account**: An account that offsets the balance of a related account on financial statements (e.g., Allowance for Doubtful Accounts offsetting Loans).
35. **Control Account**: A General Ledger summary account that reflects the aggregate balance of all individual customer subledger accounts of a given product class.
36. **CTR (Currency Transaction Report)**: A regulatory compliance report triggered whenever a cash transaction exceeds a statutory threshold (e.g., \$10,000 or local equivalent).
37. **Cumulative Fixed Deposit**: A term deposit where interest is accrued periodically, compounded, and paid out in full together with principal upon maturity.
38. **Current Account (Checking Account)**: A demand deposit account designed for frequent transactional activity, typically non-interest bearing or low-interest, with optional overdraft privileges.

#### D
39. **Daily Balance Method**: An interest calculation method applying the daily interest rate ($AnnualRate / DaysInYear$) to the qualifying ledger balance for each day in the accrual cycle.
40. **Day Roll**: The atomic transition of the core banking system business date from $T$ to $T+1$ following the completion of all mandatory EOD batch steps.
41. **Debit**: An accounting entry recording an addition to an Asset or Expense account, or a reduction to a Liability, Equity, or Revenue account.
42. **Credit**: An accounting entry recording an addition to a Liability, Equity, or Revenue account, or a reduction to an Asset or Expense account.
43. **Demand Deposit**: Funds held in an account that can be withdrawn by the customer at any time without prior notice (e.g., Savings, Current accounts).
44. **Discretionary Limit**: The maximum transaction amount a teller or manager is authorized to approve without escalating to higher authority.
45. **Dormancy**: An account state triggered when no customer-initiated financial transactions occur for an extended statutory duration (e.g., 24 months), restricting automated debits.
46. **Double-Entry Bookkeeping**: An accounting framework where every transaction generates equal and offsetting debit and credit entries, maintaining the balance equation.

#### E
47. **Effective Dating (Rate Versioning)**: The mechanism whereby interest rate schedules and fee tariffs have explicit activation and expiration timestamps, ensuring historical repeatability.
48. **End-of-Day (EOD)**: A sequenced, idempotent batch processing pipeline executed at the end of each business date to accrue interest, evaluate limits, post standing orders, close GL books, and advance the business date.
49. **Equity Account**: A General Ledger account representing the net residual interest in the bank's assets after deducting all liabilities (Capital, Retained Earnings). Normal balance is Credit.
50. **Expense Account**: A General Ledger account representing operational costs incurred by the bank (Interest Paid, Staff Salaries, Depreciation). Normal balance is Debit.

#### F
51. **Fee Schedule**: A configurable tariff table specifying flat or percentage-based charges for banking services (maintenance fees, cheque issuance, remittance fees).
52. **Field-Level Encryption**: Cryptographic encryption (e.g., AES-GCM-256) applied directly to sensitive individual database columns (such as National ID, Passport Number, Tax ID).
53. **Fixed Deposit (FD) / Term Deposit**: A financial deposit contract where money is locked for a predetermined duration at an agreed fixed interest rate.
54. **Floating-Rate Product**: A banking product whose interest rate is pegged to an underlying benchmark rate and fluctuates automatically with benchmark revisions.
55. **Four-Eyes Principle**: A mandatory governance policy requiring two distinct authorized persons to approve a sensitive transaction or data modification.
56. **Frozen Account**: An account state imposed by court order, compliance, or fraud prevention preventing all debit and credit movements.

#### G
57. **General Ledger (GL)**: The master set of accounts that summarizes all financial transactions of the bank, serving as the definitive basis for statutory financial statements.
58. **GL Control Reconciliation**: The automated verification process ensuring that the sum of all customer subledger account balances exactly equals the controlling GL account balance.
59. **Grace Period**: A designated duration following a due date (e.g., recurring deposit instalment or loan payment) during which overdue penalties are waived.

#### H
60. **High-Value Transaction Alert**: A real-time compliance alert triggered when a single transaction amount breaches a predefined risk threshold.
61. **Holiday Calendar**: A system table enumerating non-working days for each branch or jurisdiction, controlling value dating and batch scheduling.

#### I
62. **Idempotency Key**: A unique client-generated UUID sent in the HTTP `Idempotency-Key` header allowing the server to recognize and safely deduplicate retried network requests.
63. **Immutable Journal**: A permanent, tamper-resistant financial journal entry that can never be modified or deleted post-creation.
64. **Inter-Bank Transfer**: A fund transfer between an account at the host bank and an account at another distinct financial institution, routed via a clearing network.
65. **Interest Slab**: A tiered interest rate structure where different rate percentages apply depending on the balance bracket (e.g., 0-\$10k at 3%, \$10k-\$50k at 4%).
66. **Internal Transfer**: A fund transfer occurring entirely within the host bank between two customer accounts or between a customer account and a general ledger account.
67. **Inward Clearing**: The processing of incoming cheques or electronic payments drawn on the host bank presented by external clearing member banks.

#### J
68. **Joint Account**: An account owned by two or more individuals with defined operating modes (e.g., Jointly, Either or Survivor).
69. **Journal Batch**: A logical collection of related financial journal entries processed together as an atomic transaction.
70. **Journal Entry**: An individual financial booking consisting of a balanced set of debit and credit posting legs linked to a specific transaction identifier.

#### K
71. **KYC (Know Your Customer)**: The regulatory due diligence process of verifying the identity of clients using authoritative documentary evidence.

#### L
72. **Ledger Balance**: The net mathematical balance of all posted debits and credits recorded on an account at any given point in time.
73. **Liability Account**: A General Ledger account representing obligations owed by the bank to depositors, lenders, or creditors. Normal balance is Credit.
74. **Lien**: A legal claim or encumbrance placed on an account's funds (e.g., collateral for a loan or tax levy), preventing withdrawal of the encumbered amount until formally released.
75. **Luhn Algorithm**: A modulus-10 check digit algorithm used across banking to validate account and card numbers against transcription errors.

#### M
76. **Maker**: The user who initiates or drafts a transaction, account opening, or configuration change in a dual-control workflow.
77. **Maker-Checker Workflow**: A dual-authorization pattern requiring one user to create a proposal and a second, independent user to inspect and authorize it.
78. **Maturity Date**: The contractual date on which a term deposit or financial obligation terminates and becomes payable to the holder.
79. **Minimum Balance**: The contractual minimum funds an account holder must maintain to avoid service fees or account restriction.
80. **Minor Unit (Currency)**: The smallest discrete unit of a fiat currency (e.g., 1 cent = 1/100 USD, 1 paise = 1/100 INR, 1 JPY = 1 JPY). Represented as an integer.

#### N
81. **NEFT (National Electronic Funds Transfer)**: A batch-based nationwide payment system that operates in half-hourly settlement windows.
82. **Nominee**: A designated beneficiary appointed by the primary account holder to receive account funds in the event of the holder's demise.
83. **Non-Accrual Status**: An account status applied when a loan or balance is in default, halting further automated interest recognition.

#### O
84. **Outbox Pattern (Transactional Outbox)**: A reliable architectural messaging pattern wherein domain events are written to a database table within the same ACID transaction as the business entity changes, then asynchronously dispatched.
85. **Outward Clearing**: The collection and transmission of cheques or electronic payment requests deposited at the host bank but drawn on other financial institutions.
86. **Overdraft Limit**: A credit facility linked to a current account permitting the customer to draw balances below zero up to an agreed negative threshold.

#### P
87. **Passbook**: A physical or digital booklet issued to a savings account holder detailing historical deposits, withdrawals, interest, and running balances.
88. **PEP (Politically Exposed Person)**: An individual entrusted with prominent public functions, subject to enhanced customer due diligence under AML laws.
89. **Pessimistic Locking**: A database concurrency strategy acquiring exclusive row-level locks (`SELECT FOR UPDATE`) before balance inspection and mutation to prevent race conditions.
90. **Posting Date (Book Date)**: The official business date on which a transaction is recorded in the core banking system ledger.
91. **Post-No-Debit (PND)**: An operational account freeze status allowing incoming credits but rejecting all outgoing debits.
92. **Post-No-Credit (PNC)**: An operational account freeze status allowing outgoing debits but rejecting incoming credits.
93. **Premature Closure**: The liquidation and closure of a fixed or recurring deposit prior to its contractual maturity date, typically incurring an interest penalty.
94. **Profit & Loss (P&L) Statement**: A financial statement summarizing the revenues, costs, and expenses incurred during a specific accounting period.

#### R
95. **Rate Versioning**: A temporal database model storing interest rates with `effective_from` and `effective_to` dates.
96. **Reconciliation Workbench**: A back-office tool enabling finance officers to match internal ledger balances against external statement files and investigate variances.
97. **Recurring Deposit (RD)**: A term product where the customer deposits a fixed monthly amount over a tenure, earning compound interest payable at maturity.
98. **Reversal Journal**: An immutable compensating journal entry that exactly negates an erroneous prior journal entry by swapping debits and credits.
99. **RFC 9457**: Standardized specification for HTTP API problem details, defining machine-readable JSON error responses.
100. **RFC 6238**: Time-Based One-Time Password (TOTP) algorithm specification used for multi-factor authentication.
101. **Risk Rating (KYC)**: A categorical score (Low, Medium, High) assigned to a customer based on geography, business nature, and transaction patterns.
102. **RTGS (Real-Time Gross Settlement)**: A continuous, real-time gross settlement system for large-value inter-bank fund transfers.

#### S
103. **Sanctions Screening**: The automated process of cross-referencing customer demographic data against government-published lists of sanctioned individuals and terrorist organizations.
104. **Savings Account**: An interest-bearing demand deposit account intended for personal savings, subject to withdrawal limits.
105. **Settlement File**: An electronic file generated by a clearing house establishing net bilateral or multilateral settlement obligations between participating banks.
106. **Signatory**: An authorized individual legally empowered to sign cheques or authorize fund transfers on behalf of an account.
107. **Standing Instruction (SI)**: A customer mandate instructing the bank to execute automated, recurring transfers of a specified amount to a target account on specified dates.
108. **Structuring (Smurfing)**: An illegal money laundering practice involving breaking large cash transactions into amounts just below the statutory reporting threshold to evade AML detection.
109. **Suspense Account**: A temporary General Ledger holding account used to park funds when an entry cannot be immediately allocated to its definitive destination account.

#### T
110. **Tax Deducted at Source (TDS)**: A statutory requirement to withhold tax from interest paid to depositors when aggregate earnings breach annual legal thresholds.
111. **Teller Station**: A physical workstation within a branch equipped with a cash drawer (till) assigned to a logged-in teller user.
112. **Threshold Reporting**: Statutory requirement mandate to report single or aggregated transactions exceeding a threshold (e.g., CTR reporting).
113. **Till**: The physical cash drawer and associated subledger balance assigned to an active teller.
114. **Trial Balance**: An internal financial report listing all General Ledger accounts and their debit or credit balances, verifying that total debits equal total credits.

#### V
115. **Value Date**: The effective contractual date from which a transaction begins calculating interest, which may differ from the physical posting date.
116. **Vault**: The fortified bulk cash storage room in a branch, with its own General Ledger control account, used to replenish or absorb teller tills.
117. **Velocity Control**: A fraud prevention rule monitoring the count or volume of transactions executed within a short sliding time window.

#### W
118. **Withholding Tax**: See Tax Deducted at Source (TDS).
119. **Working Calendar**: A schedule tracking open banking days, weekends, and gazetted public holidays for transaction date determination.
