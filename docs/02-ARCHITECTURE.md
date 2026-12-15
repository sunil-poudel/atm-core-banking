# ATM-Core-Banking: Architecture Blueprint
## Modular Monolith Topology, Package Boundaries, ArchUnit Rules, Ports & Adapters, Concurrency Model, and Architectural Decision Records (ADRs)

**Document Identifier**: `DOC-02-ARCHITECTURE`  
**Classification**: Normative Architectural Specification  
**Status**: APPROVED  

---

### 1. Architectural Philosophy: The Modular Monolith

`atm-core-banking` is engineered as a high-cohesion, low-coupling **Modular Monolith**. In enterprise banking, distributed microservices often introduce catastrophic operational hazards: distributed two-phase commits across financial ledgers, network partitioning mid-transfer, eventual consistency anomalies, and extreme infrastructure complexity.

By contrast, a disciplined modular monolith running on Spring Boot 4.1.2 and PostgreSQL 17 provides:
1. **ACID Transaction Boundaries**: Absolute single-database transactional guarantees for multi-account postings and general ledger updates.
2. **Deterministic Locking**: Native PostgreSQL row-level pessimistic locking (`SELECT ... FOR UPDATE`) eliminating distributed locks and split-brain risks.
3. **In-Process Performance**: Zero network serialization overhead for internal balance lookups, hold checks, and limit validations (sub-millisecond domain dispatch).
4. **Enforced Boundary Integrity**: Strict internal package boundaries, private module internals, and dependency verification enforced at build-time via ArchUnit.

```mermaid
flowchart TB
    subgraph PresentationLayer ["1. Presentation / Ingress Layer"]
        STAFF_CTRL["Staff / Branch REST Controllers"]
        ADMIN_CTRL["Operations / Admin REST Controllers"]
        CUST_CTRL["Customer Internet Banking REST Controllers"]
        CHAN_CTRL["Channel Switch REST Controllers (HMAC Signed)"]
    end

    subgraph SecurityLayer ["2. Security & Cross-Cutting Layer"]
        AUTH_FILTER["JWT + Rotating Refresh Filter"]
        HMAC_FILTER["Channel HMAC-SHA256 Signature Filter"]
        RBAC_GUARD["RBAC & Branch Scoping Method Interceptors"]
        IDEMP_INTERCEPT["Idempotency Filter (RFC 9457 / UUID Key)"]
        AUDIT_ASPECT["Audit Trail & Logging Masking Aspects"]
    end

    subgraph DomainModules ["3. Core Domain Feature Modules (Package-by-Feature)"]
        ORG_MOD["Organization, Branch & Calendar Module"]
        CIF_MOD["Customer & KYC Module (CIF)"]
        PROD_MOD["Product Factory & Rate Versioning Module"]
        ACC_MOD["Account Lifecycle & State Machine Module"]
        POST_MOD["Posting Engine & Immutable Ledger Module"]
        HOLDS_MOD["Amount Holds & Channel Limits Module"]
        CHEQUE_MOD["Cheque Management & Clearing Module"]
        TERM_MOD["Term Deposits Module (FD / RD)"]
        SI_MOD["Standing Instructions & Scheduling Module"]
        INT_MOD["Interest Calculation & Tax Engine Module"]
        FEE_MOD["Charges, Fees & Waivers Module"]
        EOD_MOD["End-of-Day (EOD) Batch Pipeline Module"]
        CLEAR_MOD["Clearing House & Inter-Bank Settlement Module"]
        AML_MOD["AML, CTR & Sanctions Compliance Module"]
        RECON_MOD["General Ledger & Subledger Reconciliation Module"]
    end

    subgraph InfrastructureLayer ["4. Infrastructure, Ports & Adapters Layer"]
        CLOCK_PORT["Business Date & Clock Port"]
        CLEAR_PORT["Simulated Clearing House Rail Adapter"]
        SANCT_PORT["Sanctions Screening Engine Adapter"]
        OUTBOX_PORT["Transactional Outbox & Event Dispatcher"]
        DEV_OUTBOX["Dev Notifications Adapter (SMS/Email Outbox)"]
        JPA_REPOS["Spring Data JPA Repositories (ddl-auto=validate)"]
    end

    subgraph DatabaseLayer ["5. Persistence Layer (PostgreSQL 17)"]
        PG_DB[(PostgreSQL 17 Database<br/>Flyway Managed V1-V17)]
    end

    PresentationLayer --> SecurityLayer
    SecurityLayer --> DomainModules
    DomainModules --> InfrastructureLayer
    InfrastructureLayer --> DatabaseLayer
```

---

### 2. Package Structure & Package-by-Feature Taxonomy

The backend code base is structured under the root package `com.atm.cbs`. Every functional domain is encapsulated within its own dedicated feature package containing its own API controllers, domain entities, value objects, business services, repositories, and DTO records:

```
com.atm.cbs
├── common/                         # Shared kernel: Money, Currency, Idempotency, RFC 9457, Clock
│   ├── api/                        # ApiResponse, ProblemDetail, PageResponse, Cursor
│   ├── domain/                     # Money (long minor units), CurrencyCode, ValueDate
│   ├── exception/                  # BankingException hierarchy, ErrorCodes
│   ├── idempotency/                # IdempotencyFilter, IdempotencyService, IdempotencyEntity
│   ├── security/                   # JwtService, CurrentUserContext, SecurityUtils
│   └── time/                       # BusinessDateProvider, SystemClockProvider
│
├── organization/                   # Branch hierarchy, teller stations, cash vaults, working calendar
│   ├── api/                        # BranchController, TillController, CalendarController
│   ├── domain/                     # Branch, Vault, Till, HolidayCalendar, WorkingDay
│   ├── repository/                 # BranchRepository, TillRepository, CalendarRepository
│   └── service/                    # BranchService, TillManagementService, CalendarService
│
├── identity/                       # Staff users, roles, permissions, 2FA TOTP, refresh tokens
│   ├── api/                        # AuthController, StaffUserController, RoleController
│   ├── domain/                     # StaffUser, Role, Permission, RefreshToken, TotpSecret
│   ├── repository/                 # StaffUserRepository, RoleRepository, RefreshTokenRepository
│   └── service/                    # StaffAuthService, StaffUserService, TotpService
│
├── customer/                       # Customer Information File (CIF), KYC docs, relationships, blacklists
│   ├── api/                        # CustomerController, KycController, BeneficiaryController
│   ├── domain/                     # Customer, CustomerType, KycDocument, Nominee, BlacklistEntry
│   ├── repository/                 # CustomerRepository, KycRepository, BlacklistRepository
│   └── service/                    # CustomerService, KycVerificationService, BlacklistService
│
├── product/                        # Product Factory: Savings, Current, FD, RD, interest slabs
│   ├── api/                        # ProductController, InterestSlabController
│   ├── domain/                     # Product, ProductType, InterestSlab, RateVersion
│   ├── repository/                 # ProductRepository, InterestSlabRepository
│   └── service/                    # ProductFactoryService, RateVersioningService
│
├── account/                        # Account lifecycle, state machine, numbering, maker-checker
│   ├── api/                        # AccountController, MakerCheckerController
│   ├── domain/                     # Account, AccountState, OperatingMode, ApprovalRequest
│   ├── repository/                 # AccountRepository, ApprovalRequestRepository
│   └── service/                    # AccountLifecycleService, MakerCheckerService, AccountNumberGenerator
│
├── posting/                        # Posting engine, immutable double-entry journals, cash desk
│   ├── api/                        # PostingController, TellerTransactionController
│   ├── domain/                     # JournalEntry, PostingLeg, DebitCredit, TransactionCode
│   ├── repository/                 # JournalEntryRepository, PostingRepository
│   └── service/                    # PostingEngineService, BalanceMutationService, ReversalService
│
├── holds/                          # Amount holds, liens, channel transaction limits, overdraft limits
│   ├── api/                        # HoldController, LienController, LimitController
│   ├── domain/                     # AmountHold, Lien, AccountLimit, ChannelLimit
│   ├── repository/                 # AmountHoldRepository, LienRepository, LimitRepository
│   └── service/                    # HoldManagementService, LienService, LimitEnforcementService
│
├── cheque/                         # Cheque books, individual leaves, cheque clearing, stop orders
│   ├── api/                        # ChequeBookController, ChequeClearingController
│   ├── domain/                     # ChequeBook, ChequeLeaf, ChequeStatus, StopPaymentOrder
│   ├── repository/                 # ChequeBookRepository, ChequeLeafRepository
│   └── service/                    # ChequeIssueService, ChequeClearingService, ChequeStopService
│
├── deposit/                        # Term deposits: Fixed Deposits (FD) & Recurring Deposits (RD)
│   ├── api/                        # FixedDepositController, RecurringDepositController
│   ├── domain/                     # FixedDeposit, RecurringDeposit, RdSchedule, MaturityInstruction
│   ├── repository/                 # FixedDepositRepository, RecurringDepositRepository
│   └── service/                    # FixedDepositService, RecurringDepositService, RdInstallmentService
│
├── standinginstruction/           # Recurring scheduled transfers and mandates
│   ├── api/                        # StandingInstructionController
│   ├── domain/                     # StandingInstruction, ExecutionFrequency, SiExecutionLog
│   ├── repository/                 # StandingInstructionRepository, SiExecutionLogRepository
│   └── service/                    # StandingInstructionService, SiExecutionService
│
├── interest/                       # Daily balance accrual, interest posting, tax withholding (TDS)
│   ├── api/                        # InterestAccrualController, TaxStatementController
│   ├── domain/                     # InterestAccrualLog, InterestCapitalizationLog, TaxDeduction
│   ├── repository/                 # InterestAccrualRepository, TaxDeductionRepository
│   └── service/                    # DailyBalanceInterestEngine, CapitalizationService, TdsCalculatorService
│
├── charges/                        # Fee schedules, maintenance fees, fee waivers
│   ├── api/                        # FeeScheduleController, FeeWaiverController
│   ├── domain/                     # FeeSchedule, ChargeEvent, FeeWaiverRequest
│   ├── repository/                 # FeeScheduleRepository, FeeWaiverRepository
│   └── service/                    # ChargeAssessmentService, FeeWaiverService
│
├── batch/                          # End-of-Day (EOD) / Beginning-of-Day (BOD) pipeline
│   ├── api/                        # EodMonitorController, BatchStepController
│   ├── domain/                     # EodBatchRun, EodStepExecution, EodStepName, StepStatus
│   ├── repository/                 # EodBatchRunRepository, EodStepExecutionRepository
│   └── service/                    # EodOrchestratorService, EodStepRegistry, DayRollService
│
├── clearing/                       # Inter-bank clearing house simulator (NEFT/RTGS)
│   ├── api/                        # InterbankTransferController, ClearingBatchController
│   ├── domain/                     # InterbankTransfer, ClearingBatch, ClearingStatus, ReturnReason
│   ├── repository/                 # InterbankTransferRepository, ClearingBatchRepository
│   └── service/                    # ClearingHouseService, OutwardClearingService, InwardClearingService
│
├── compliance/                     # AML, CTR threshold reporting, structuring rules, sanctions
│   ├── api/                        # AmlAlertController, SanctionsCheckController, CtrReportController
│   ├── domain/                     # AmlAlert, AmlCase, CtrRecord, SanctionsEntity, StructuringRule
│   ├── repository/                 # AmlAlertRepository, AmlCaseRepository, CtrRepository
│   └── service/                    # AmlDetectionService, StructuringAnalyzer, SanctionsScreeningService
│
├── channel/                        # Channel Gateway: Partner / ATM / POS Switch integrations
│   ├── api/                        # ChannelGatewayController (HMAC authenticated)
│   ├── domain/                     # ChannelPartner, ChannelApiKey, ChannelRequestLog
│   ├── repository/                 # ChannelPartnerRepository, ChannelRequestLogRepository
│   └── service/                    # ChannelAuthService, ChannelPostingService
│
├── outbox/                         # Transactional Outbox pattern & Developer Notification Outbox
│   ├── domain/                     # OutboxEvent, OutboxStatus, DevNotification
│   ├── repository/                 # OutboxEventRepository, DevNotificationRepository
│   └── service/                    # OutboxPublisherService, DevOutboxService, NotificationDispatcher
│
├── ledger/                         # General Ledger (GL), Chart of Accounts, Financial Statements
│   ├── api/                        # GeneralLedgerController, FinancialReportController
│   ├── domain/                     # GlAccount, GlCategory, GlHierarchy, TrialBalanceEntry
│   ├── repository/                 # GlAccountRepository, GlPostingRepository
│   └── service/                    # ChartOfAccountsService, TrialBalanceService, FinancialStatementService
│
├── reconciliation/                 # Subledger vs GL, Vault/Till vs Cash GL, Clearing Reconciliation
│   ├── api/                        # ReconciliationController
│   ├── domain/                     # ReconciliationRun, ReconDiscrepancy, ReconType
│   ├── repository/                 # ReconciliationRepository, ReconDiscrepancyRepository
│   └── service/                    # SubledgerReconService, CashTillReconService, ClearingReconService
│
└── audit/                          # Central immutable audit logging
    ├── domain/                     # AuditLog, AuditAction, SecurityEvent
    ├── repository/                 # AuditLogRepository
    └── service/                    # AuditLogService, AuditAspect
```

---

### 3. Layering Architecture and ArchUnit Invariant Rules

The modular monolith enforces strict architectural rules across all packages, verified continuously by automated ArchUnit tests:

```mermaid
flowchart TD
    API["API Layer (*.api)"]
    SERVICE["Service Layer (*.service)"]
    DOMAIN["Domain Layer (*.domain)"]
    REPO["Repository Layer (*.repository)"]
    COMMON["Common Kernel (com.atm.cbs.common.*)"]

    API --> SERVICE
    SERVICE --> DOMAIN
    SERVICE --> REPO
    REPO --> DOMAIN
    API --> COMMON
    SERVICE --> COMMON
    DOMAIN --> COMMON
    REPO --> COMMON

    %% Violations explicitly prohibited
    DOMAIN -. Forbidden .-> SERVICE
    DOMAIN -. Forbidden .-> API
    REPO -. Forbidden .-> SERVICE
    REPO -. Forbidden .-> API
```

#### ArchUnit Rules Specification:
1. **Rule 1: Layer Dependency Direction**:
   - Classes in `*.api` may only depend on `*.service`, `*.domain`, and `com.atm.cbs.common.*`.
   - Classes in `*.service` may depend on `*.domain`, `*.repository`, and other module `*.service` interfaces.
   - Classes in `*.domain` must NEVER depend on `*.service`, `*.api`, or `*.repository`.
2. **Rule 2: Repository Encapsulation**:
   - Classes in `*.api` must NEVER directly inject or call `*.repository` interfaces. All database access must flow through explicit service boundaries.
3. **Rule 3: Value Object Immutability**:
   - All classes in `com.atm.cbs.common.domain` (e.g., `Money`, `CurrencyCode`, `ValueDate`) must be immutable Java `records` or final classes with no mutating methods.
4. **Rule 4: Controller Return Types**:
   - Controllers in `*.api` must NEVER return JPA entities directly. All endpoints must return immutable DTO records wrapped in `ResponseEntity<ApiResponse<T>>` or `ProblemDetail`.
5. **Rule 5: No Cyclic Module Dependencies**:
   - Slices assigned to each feature package (`com.atm.cbs.(*)..`) must remain strictly acyclic. If Module A calls Module B, Module B must never call Module A synchronously.

---

### 4. Ports and Adapters (Hexagonal Architecture) Pattern

To isolate the core banking domain from external physical realities, non-deterministic behaviors, and third-party networks, key external dependencies are abstracted behind strict Java interfaces (Ports) and backed by production-grade local implementations (Adapters):

```mermaid
flowchart LR
    subgraph CoreDomain ["ATM Core Banking Domain"]
        BIZ_LOGIC["Posting, Interest & EOD Engines"]
    end

    subgraph Ports ["Hexagonal Ports (Interfaces)"]
        P_CLOCK["BusinessDateProvider / ClockPort"]
        P_CLEAR["ClearingHousePort"]
        P_SANCT["SanctionsScreeningPort"]
        P_NOTIF["NotificationPort"]
    end

    subgraph Adapters ["Simulated & Local Adapters"]
        A_CLOCK["SystemBusinessDateAdapter (DB Managed)"]
        A_CLEAR["SimulatedClearingHouseAdapter (In-Memory Batches)"]
        A_SANCT["FuzzySanctionsScreeningAdapter (Levenshtein + OFAC list)"]
        A_NOTIF["DevOutboxNotificationAdapter (SQL Dev Outbox)"]
    end

    BIZ_LOGIC --> Ports
    P_CLOCK -.-> A_CLOCK
    P_CLEAR -.-> A_CLEAR
    P_SANCT -.-> A_SANCT
    P_NOTIF -.-> A_NOTIF
```

#### 4.1 Business Date & Clock Port
- **Port Interface**: `BusinessDateProvider`
- **Method**: `LocalDate getBusinessDate()`, `Instant getUtcInstant()`
- **Purpose**: Decouples the core banking system from the host operating system clock. Financial transactions, interest accruals, and day-end processes operate strictly against the database-maintained `business_date`.

#### 4.2 Clearing House Rail Port
- **Port Interface**: `ClearingHousePort`
- **Methods**: `ClearingBatchAck submitOutwardBatch(ClearingBatch batch)`, `List<InwardClearingItem> pollInwardBatch(String clearingCode)`
- **Purpose**: Simulates an automated clearing house (ACH/NEFT/RTGS). In testing and local production, it verifies outward file integrity, simulates inter-bank clearing windows, and returns settlement confirmations and simulated returns without external network calls.

#### 4.3 Sanctions Screening Port
- **Port Interface**: `SanctionsScreeningPort`
- **Method**: `SanctionsScreeningResult screen(CustomerDetails customer)`
- **Purpose**: Evaluates customer names and aliases against an in-memory database of sanctioned individuals (OFAC / UN formats) using Levenshtein distance matching and exact token intersection.

#### 4.4 Notification Port (Transactional Outbox)
- **Port Interface**: `NotificationPort`
- **Method**: `void enqueueNotification(NotificationRequest request)`
- **Purpose**: Decouples transactional operations from messaging. Instead of blocking during a customer transfer to send an SMS/Email, a notification record is inserted into `dev_notification` and `outbox_event` within the same database transaction.

---

### 5. Concurrency Control and Deadlock Prevention Strategy

In a core banking system, high-throughput concurrent operations (multiple ATMs dispensing from the same account, rapid salary credits, automated standing instructions) present severe risks of race conditions, lost updates, balance overdrawing, and database deadlocks.

`atm-core-banking` implements a mathematically guaranteed concurrency model:

```mermaid
sequenceDiagram
    autonumber
    participant T1 as Thread 1: Transfer Acc 105 -> Acc 102 ($50)
    participant T2 as Thread 2: Transfer Acc 102 -> Acc 105 ($80)
    participant DB as PostgreSQL 17 Row Lock Engine

    Note over T1,T2: Deterministic Ordering: Always sort Account IDs ascending!<br/>Order: 102 first, then 105.
    
    T1->>DB: SELECT * FROM account WHERE id = 102 FOR UPDATE
    Note over DB: Lock acquired on 102 by T1
    
    T2->>DB: SELECT * FROM account WHERE id = 102 FOR UPDATE
    Note over DB: T2 BLOCKS waiting for lock on 102. Zero deadlock!
    
    T1->>DB: SELECT * FROM account WHERE id = 105 FOR UPDATE
    Note over DB: Lock acquired on 105 by T1
    
    T1->>DB: Verify balances, execute transfer, commit transaction
    Note over DB: T1 COMMITS. Locks on 102 and 105 released.
    
    DB-->>T2: T2 unblocks, acquires lock on 102
    T2->>DB: SELECT * FROM account WHERE id = 105 FOR UPDATE
    Note over DB: Lock acquired on 105 by T2
    T2->>DB: Verify balances, execute transfer, commit transaction
```

#### Deterministic Lock Ordering Invariants:
1. **Single Account Mutation**:
   - `SELECT a FROM Account a WHERE a.id = :id` with `LockModeType.PESSIMISTIC_WRITE` (generates `SELECT ... FOR UPDATE`).
2. **Multi-Account Transfers**:
   - The transfer service receives `sourceAccountId` and `destinationAccountId`.
   - Before requesting locks, the service determines lock order:
     ```java
     Long firstLockId = Math.min(sourceAccountId, destinationAccountId);
     Long secondLockId = Math.max(sourceAccountId, destinationAccountId);
     
     Account firstAccount = accountRepository.findByIdForUpdate(firstLockId);
     Account secondAccount = accountRepository.findByIdForUpdate(secondLockId);
     ```
   - Because all concurrent transactions acquire row locks in strictly identical ascending key order, **circular wait conditions are mathematically impossible**, completely eliminating database deadlocks.
3. **Balance Invariant Validation Under Lock**:
   - The available balance is computed strictly while the row lock is held:
     $$Available = LedgerBalance + OverdraftLimit - Holds - Liens - MinimumBalance$$
   - If $Available < DebitAmount$, the transaction immediately throws `InsufficientFundsException` and aborts, guaranteeing that accounts can never be overdrawn beyond authorized limits.

---

### 6. Architectural Decision Records (ADRs)

Below are the binding Architectural Decision Records governing `atm-core-banking`:

#### ADR-001: Modular Monolith vs Distributed Microservices
- **Context**: Core banking systems require absolute consistency across customer subledgers and the General Ledger. Distributed microservices necessitate distributed sagas, two-phase commits, and eventual consistency, introducing critical risks of ledger imbalance and network partition failures.
- **Decision**: Adopt a Modular Monolith architecture packaged by feature within a single deployment unit on Spring Boot 4.1.2 and PostgreSQL 17. Enforce strict package boundaries via ArchUnit.
- **Consequences**: Provides ACID transactions for all multi-account postings, simplifies local testing, eliminates network overhead, and guarantees ledger invariants while preserving clean modular boundaries for future expansion.

#### ADR-002: Money Representation as 64-bit Signed Minor Units
- **Context**: Representing monetary amounts as floating-point numbers (`float`, `double`) introduces catastrophic binary rounding errors. Using `BigDecimal` across entities incurs performance overhead and database mapping complexity.
- **Decision**: Represent all persisted monetary values as 64-bit `long` integers representing minor units of currency (e.g., USD cents, EUR cents, JPY yen). Provide a rich, immutable `Money` value object record in the common kernel. `BigDecimal` is strictly confined to internal calculations within interest slab engines and FX converters, with explicit `RoundingMode.HALF_UP` and scale of 6 before rounding to minor units.
- **Consequences**: Guarantees zero precision loss, fast integer arithmetic, exact database storage (`BIGINT`), and complete mathematical predictability across all financial ledgers.

#### ADR-003: Double-Entry Ledger Invariants & Reversal-Only Accounting
- **Context**: In financial accounting, modifying or deleting previously posted transactions violates basic auditing standards and destroys subledger integrity.
- **Decision**: The General Ledger is strictly double-entry, immutable, and append-only. Every journal entry must contain at least two posting legs where $\sum Debit = \sum Credit$. Financial corrections must NEVER execute SQL `UPDATE` or `DELETE` on journal records; corrections are executed exclusively via explicit Reversal Journals that negate the original posting legs.
- **Consequences**: Permanent, tamper-evident audit trail, adherence to international accounting standards, and guaranteed balance verification.

#### ADR-004: Deterministic Row Lock Ordering for Concurrency Control
- **Context**: Concurrent fund transfers between the same pair of accounts in reverse directions can cause cyclic database deadlocks under pessimistic locking.
- **Decision**: All multi-account database lock acquisitions must sort account primary keys in ascending numerical order (`min(id1, id2)` then `max(id1, id2)`) prior to issuing `SELECT ... FOR UPDATE`.
- **Consequences**: Completely eliminates deadlocks, guarantees serializable execution of transfers on shared accounts, and preserves predictable high-throughput posting.

#### ADR-005: Decoupled Business Date & Clock Architecture
- **Context**: Financial institutions operate on an official business accounting date that must remain static during End-of-Day batch processing and advances only when all daily accruals, limits, and reports are closed. Relying on `LocalDate.now()` from the system clock makes time-travel testing and EOD processing impossible.
- **Decision**: Decouple the system from the host system clock by introducing an injected `BusinessDateProvider` port backed by a dedicated database table `system_business_date`. All domain transactions, interest calculations, and journals record the active business date.
- **Consequences**: Enables deterministic simulation of day-rolls, weekend holiday processing, retroactive value dating, and automated multi-day end-to-end integration tests.

#### ADR-006: Pure SQL Flyway Schema Versioning (No Hibernate DDL Auto)
- **Context**: Allowing JPA/Hibernate to generate or alter database schemas (`ddl-auto=update`) in a banking platform leads to unpredictable schema drift, missing indexes, and unversioned constraints.
- **Decision**: Enforce `spring.jpa.hibernate.ddl-auto=validate`. All database schema changes, table definitions, foreign keys, check constraints, and performance indexes must be authored as explicit, immutable SQL migration files managed by Flyway (`V1__...` through `V17__...`).
- **Consequences**: Full version control over database schemas, zero production surprises, guaranteed reproducible deployments across environments, and optimal PostgreSQL tuning.

#### ADR-007: Maker-Checker Dual-Control Segregation of Duties
- **Context**: Sensitive banking operations (account opening, overdraft limit expansion, fee waivers, account unfreezing) carry severe operational and fraud risk if executed by a single individual.
- **Decision**: Implement a native domain-level Maker-Checker workflow. High-risk operations transition entities into a `PENDING_APPROVAL` state and create an `approval_request` record. The approval service strictly validates that the approving user (Checker) is NOT the same user who initiated the request (Maker) ($Maker \ne Checker$).
- **Consequences**: Enforces statutory four-eyes governance, prevents unauthorized internal modifications, and maintains a complete approval audit history.

#### ADR-008: JWT with Rotating Refresh Tokens & In-Memory Token Handling
- **Context**: Storing long-lived access tokens or storing refresh tokens in browser LocalStorage exposes users to Cross-Site Scripting (XSS) token theft.
- **Decision**: Implement stateless short-lived JWT access tokens (15-minute expiry) and rotating refresh tokens (7-day expiry) stored in secure, HTTP-only, SameSite cookies. Refresh tokens maintain family chains in the database; detecting token reuse immediately invalidates the entire token family. Frontend applications retain access tokens in memory only.
- **Consequences**: High security posture, robust defense against XSS and CSRF token extraction, and instant server-side revocation capability.

#### ADR-009: Tech Stack Selection (Spring Boot 4.1.2 & Angular 22.2)
- **Context**: Modern enterprise platforms require long-term maintainability, strong typing, high performance, and robust ecosystem support.
- **Decision**: Build the backend on Java 21, Spring Boot 4.1.2, Spring Framework 7, Hibernate 7, and PostgreSQL 17. Build the frontend on Angular 22.2 using standalone components, signals, Angular Material, strict TypeScript, and Playwright for end-to-end accessibility testing.
- **Consequences**: Modern language features (Java records, pattern matching, virtual threads; Angular signals, reactive state), enterprise reliability, and long-term supportability.

#### ADR-010: Transactional Outbox Pattern for Asynchronous Events
- **Context**: Publishing events to external queues or sending notifications directly inside business transactions creates distributed dual-write inconsistencies if the database commits but the network fails (or vice versa).
- **Decision**: Implement the Transactional Outbox pattern. Domain events and notification tasks are written to `outbox_event` and `dev_notification` tables within the exact same database transaction as the business entity update. An asynchronous background poller dispatches pending outbox records.
- **Consequences**: Guarantees at-least-once event delivery, zero lost notifications, and decoupled transactional performance.
