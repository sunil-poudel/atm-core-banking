# ATM-Core-Banking: Backend Engineering Standards
## Java 21, Spring Boot 4.1.2, Hibernate 7, JPA Architecture, Transactional Boundaries, Error Handling, and Quality Gates

**Document Identifier**: `DOC-07-BACKEND-STANDARDS`  
**Classification**: Normative Engineering Standards  
**Status**: APPROVED  

---

### 1. Technology Baseline & Framework Specifications

`atm-core-banking` is built upon the modern Java enterprise stack, verified against official specifications:

| Component | Target Version | Architectural Invariants & Guidance |
|---|---|---|
| **Java Platform** | OpenJDK 21 (LTS) | Extensive use of immutable `records`, pattern matching, sealed interfaces, and sequenced collections. |
| **Spring Boot** | 4.1.2 (Release) | Jakarta EE 11 baseline. Native virtual threads enabled (`spring.threads.virtual.enabled=true`). Milestone/snapshot builds strictly prohibited. |
| **Spring Framework** | 7.0.x | Constructor injection exclusively. No field-level `@Autowired`. |
| **Persistence / ORM** | Hibernate 7.4.x / JPA 3.2 | Strict schema validation (`ddl-auto=validate`), `open-in-view=false`. Zero H2 database usage. |
| **JSON Serialization** | Jackson 3.1.x (`tools.jackson`) | Modern Jackson 3 serialization profiles; immutable record deserialization without reflection hacks. |
| **Database Engine** | PostgreSQL 17 | Advanced row-level locking (`SELECT ... FOR UPDATE`), JSONB document storage, native UUIDs. |
| **Schema Migrations** | Flyway 12.4.x | Pure SQL migrations (`V1__...` through `V17__...`). No programmatic Java migrations. |
| **Quality & Architecture**| Spotless, ArchUnit 1.5.1, JaCoCo | Automated spotless formatting checks; ArchUnit rule enforcement; strict JaCoCo coverage thresholds. |

---

### 2. Core Java 21 & Spring Boot 4 Coding Conventions

#### 2.1 Immutability by Default with Java Records
All Data Transfer Objects (DTOs), API request/response payloads, domain events, and value objects must be declared as immutable Java `records`:

```java
// Correct: Immutable DTO Record
public record CreateAccountRequest(
    @NotNull(message = "Customer ID is required")
    Long customerId,
    
    @NotBlank(message = "Product code is required")
    String productCode,
    
    @PositiveOrZero(message = "Initial deposit cannot be negative")
    long initialDepositMinorUnits,
    
    @NotBlank(message = "Currency code is required")
    String currency,
    
    String operatingMode
) {}
```

#### 2.2 Prohibited Anti-Patterns
To preserve codebase clarity and maintainability, the following patterns are strictly forbidden:
1. **No Lombok**: Project uses pure modern Java 21 features (`record`, explicit constructors, getters). No `@Data`, `@Getter`, `@Setter`, or Lombok annotations.
2. **No MapStruct**: Explicit, typed mapper records or factory methods (`fromEntity()`, `toDto()`) ensure full debuggability and zero annotation processor overhead.
3. **No Catch-All Utility Classes**: Classes named `*Util`, `*Helper`, or `*Manager` are prohibited. Logic belongs in cohesive domain models or specialized services (e.g., use `AccountNumberGenerator` instead of `AccountUtil`).
4. **No Field Injection**: `@Autowired` on private fields is forbidden. All dependencies must be injected via public constructor injection.
5. **No `open-in-view`**: `spring.jpa.open-in-view=false` is enforced. Entity fetching must complete within explicit `@Transactional` service boundaries to prevent lazy initialization exceptions in controllers.

#### 2.3 Spring Framework 7 & Jackson 3 Details
1. **Jackson 3 Integration**: In Spring Boot 4, Jackson 3 uses package `tools.jackson.databind`. All custom serializers and deserializers must extend `tools.jackson.databind.ValueSerializer` / `ValueDeserializer`.
2. **Jakarta EE 11**: All imports use `jakarta.*` packages (`jakarta.persistence.*`, `jakarta.validation.*`, `jakarta.servlet.*`).
3. **Sealed Domain Hierarchies**: Model state hierarchies using sealed interfaces to enable exhaustive pattern matching in business logic:
   ```java
   public sealed interface AccountOperationResult
       permits AccountOperationResult.Success, AccountOperationResult.Failure {
       record Success(String accountNumber, long newBalance) implements AccountOperationResult {}
       record Failure(String errorCode, String reason) implements AccountOperationResult {}
   }
   ```

---

### 3. JPA and Hibernate 7 Architectural Rules

To guarantee optimal database performance and prevent production memory exhaustion, JPA entities adhere to the following rules:

#### 3.1 Database Connection & Fetching Configurations (`application.yml`)
```yaml
spring:
  jpa:
    open-in-view: false
    hibernate:
      ddl-auto: validate
    properties:
      hibernate:
        default_batch_fetch_size: 25
        jdbc:
          batch_size: 50
        order_inserts: true
        order_updates: true
        query:
          fail_on_pagination_over_collection_fetch: true
        connection:
          provider_disables_autocommit: true
```

#### 3.2 Bidirectional Cascading and N+1 Prevention
1. **Avoid Bidirectional Cascade Leaks**: Parent-child relationships (e.g., `JournalEntry` and `PostingLeg`) must be explicitly managed. Avoid `@OneToMany(cascade = CascadeType.ALL)` unless the child entity has zero independent lifecycle.
2. **Batch Fetching**: `default_batch_fetch_size=25` prevents the classical N+1 query trap when hydrating child associations.
3. **Pessimistic Query Timeouts**: All explicit row lock queries specify a timeout to avoid thread starvation:
   ```java
   @Lock(LockModeType.PESSIMISTIC_WRITE)
   @QueryHints({@QueryHint(name = "jakarta.persistence.lock.timeout", value = "3000")})
   @Query("SELECT a FROM Account a WHERE a.id = :id")
   Optional<Account> findByIdForUpdate(@Param("id") Long id);
   ```

#### 3.3 JPA Entity Structure Standard
Every JPA entity must follow this standard layout:
```java
@Entity
@Table(name = "account")
public class Account {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_number", nullable = false, unique = true, length = 32)
    private String accountNumber;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "branch_id", nullable = false)
    private Long branchId;

    @Column(name = "ledger_balance", nullable = false)
    private long ledgerBalance;

    @Enumerated(EnumType.STRING)
    @Column(name = "account_status", nullable = false, length = 32)
    private AccountState accountStatus;

    // Explicit constructor, getters, and business mutation methods
    public Account() {}

    public void credit(long amountMinor) {
        if (amountMinor <= 0) {
            throw new IllegalArgumentException("Credit amount must be positive");
        }
        this.ledgerBalance += amountMinor;
    }

    public void debit(long amountMinor) {
        if (amountMinor <= 0) {
            throw new IllegalArgumentException("Debit amount must be positive");
        }
        this.ledgerBalance -= amountMinor;
    }

    // Getters...
    public Long getId() { return id; }
    public String getAccountNumber() { return accountNumber; }
    public long getLedgerBalance() { return ledgerBalance; }
    public AccountState getAccountStatus() { return accountStatus; }
}
```

---

### 4. Transaction Boundaries & Deterministic Locking

All financial transactions operate under explicit, predictable ACID boundaries:

```mermaid
sequenceDiagram
    autonumber
    participant Ctrl as PostingController
    participant Svc as PostingEngineService
    participant Repo as AccountRepository
    participant DB as PostgreSQL 17

    Ctrl->>Svc: executeTransfer(req)
    Note over Svc: @Transactional(isolation = READ_COMMITTED)
    Svc->>Svc: Determine lock order: id1 < id2
    Svc->>Repo: findByIdForUpdate(id1)
    Repo->>DB: SELECT * FROM account WHERE id = id1 FOR UPDATE
    Svc->>Repo: findByIdForUpdate(id2)
    Repo->>DB: SELECT * FROM account WHERE id = id2 FOR UPDATE
    Svc->>Svc: Validate Available Balances & Limits
    Svc->>Repo: Save Journal Entry & Posting Legs
    Svc->>Repo: Update Account Balances
    Svc->>Repo: Save Outbox Event
    Note over Svc,DB: Transaction Commits atomically.<br/>Locks released. Outbox ready for dispatch.
    Svc-->>Ctrl: Return TransferResponse DTO
```

#### Deterministic Lock Ordering Rule:
When locking two or more accounts within a single transaction:
```java
Long firstId = Math.min(fromAccountId, toAccountId);
Long secondId = Math.max(fromAccountId, toAccountId);

Account first = accountRepository.findByIdForUpdate(firstId)
    .orElseThrow(() -> new AccountNotFoundException(firstId));
Account second = accountRepository.findByIdForUpdate(secondId)
    .orElseThrow(() -> new AccountNotFoundException(secondId));
```
By acquiring locks in strictly identical ascending key order across all threads, circular waits are prevented, mathematically guaranteeing deadlock freedom.

---

### 5. Standardized Error Handling Architecture (RFC 9457)

All domain exceptions inherit from a sealed `BankingException` base class and map to RFC 9457 `ProblemDetail` responses via a centralized `@ControllerAdvice`:

```java
public abstract class BankingException extends RuntimeException {
    private final String errorCode;
    private final HttpStatus httpStatus;

    protected BankingException(String errorCode, String message, HttpStatus httpStatus) {
        super(message);
        this.errorCode = errorCode;
        this.httpStatus = httpStatus;
    }
    
    public String getErrorCode() { return errorCode; }
    public HttpStatus getHttpStatus() { return httpStatus; }
}

public class InsufficientFundsException extends BankingException {
    public InsufficientFundsException(String accountNumber, long availableMinor, long requestedMinor) {
        super("ERR_INSUFFICIENT_FUNDS",
              String.format("Account %s has available balance of %d, insufficient for debit of %d",
                            accountNumber, availableMinor, requestedMinor),
              HttpStatus.UNPROCESSABLE_ENTITY);
    }
}

public class MakerCannotBeCheckerException extends BankingException {
    public MakerCannotBeCheckerException(Long userId, Long requestId) {
        super("ERR_MAKER_CANNOT_BE_CHECKER",
              String.format("User %d is the maker of request %d and cannot approve their own submission",
                            userId, requestId),
              HttpStatus.FORBIDDEN);
    }
}
```

---

### 6. Automated Testing Standards & JaCoCo Quality Gates

Every backend module is backed by comprehensive tests adhering to the banking test pyramid:

```mermaid
pie title Banking Automated Test Distribution
    "Unit Tests (Fast Domain & Math Invariants)" : 50
    "Slice Tests (@DataJpaTest & Repositories)" : 20
    "Integration Tests (Testcontainers PostgreSQL 17)" : 20
    "Concurrency & Stress Tests (Multi-Threaded)" : 10
```

#### Quality Gate Thresholds (Enforced via JaCoCo in Maven build):
- **Overall Codebase Line Coverage**: Minimum $\ge 85\%$.
- **Overall Codebase Branch Coverage**: Minimum $\ge 75\%$.
- **Core Domain & Accounting Modules** (`com.atm.cbs.posting`, `com.atm.cbs.interest`, `com.atm.cbs.account`):
  - Line Coverage: Minimum $\ge 95\%$.
  - Branch Coverage: Minimum $\ge 90\%$.
- **Test Integrity Rules**:
  - Zero `@Disabled` or `@Ignore` annotations in the main test suite.
  - Zero synthetic sleep calls (`Thread.sleep`). Asynchronous conditions must use Awaitility with explicit timeouts or mock clocks.
  - All database integration tests must run against real PostgreSQL 17 containers via Testcontainers.
