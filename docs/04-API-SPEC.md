# ATM-Core-Banking: API Specification & Contracts
## REST API Endpoints, Complete Schemas, RFC 9457 Problem Details, Idempotency Protocol, and Event Outbox Catalog

**Document Identifier**: `DOC-04-API-SPEC`  
**Classification**: Normative Interface Specification  
**Status**: APPROVED  

---

### 1. Global API Conventions & Protocol Standards

All HTTP APIs exposed by `atm-core-banking` adhere to the following strict conventions:

1. **Protocol & Wire Format**: HTTPS, JSON (`application/json`), UTF-8 encoding.
2. **Path Versioning**: All production API routes are prefixed with `/api/v1/`.
3. **HTTP Methods**:
   - `GET`: Safe, idempotent read operations. Never modifies server state.
   - `POST`: Non-idempotent creation or state transition command (unless protected by `Idempotency-Key`).
   - `PUT`: Complete idempotent resource replacement.
   - `PATCH`: Partial state modification.
   - `DELETE`: Logical deactivation or cancellation.
4. **Mandatory Request Headers**:
   - `Authorization: Bearer <JWT>`: Mandatory for all authenticated endpoints.
   - `Idempotency-Key: <UUID-v4>`: Mandatory for all mutating financial endpoints (`POST /api/v1/teller/transactions/*`, `POST /api/v1/customer/transfers/*`, `POST /api/v1/channel/*`).
   - `X-Correlation-ID: <UUID-v4>`: Request tracing identifier passed to logs and downstream events.
   - `X-Branch-ID: <BranchCode>`: Branch context for branch-scoped staff operations.
5. **Standard Success Response Wrapper**:
   ```json
   {
     "success": true,
     "data": { ... },
     "meta": {
       "correlationId": "d3b07384-d113-4a18-971e-7b75b9f91a9f",
       "timestamp": "2026-10-24T10:30:00Z",
       "businessDate": "2026-10-24"
     }
   }
   ```
6. **Standard Paginated Response Wrapper**:
   ```json
   {
     "success": true,
     "data": [ ... ],
     "pagination": {
       "pageNumber": 0,
       "pageSize": 20,
       "totalElements": 142,
       "totalPages": 8,
       "hasNext": true,
       "hasPrevious": false
     },
     "meta": {
       "correlationId": "d3b07384-d113-4a18-971e-7b75b9f91a9f",
       "timestamp": "2026-10-24T10:30:00Z",
       "businessDate": "2026-10-24"
     }
   }
   ```

---

### 2. RFC 9457 Standardized Error Problem Details

All error responses return HTTP status $4xx$ or $5xx$ using the standard RFC 9457 `application/problem+json` structure:

```json
{
  "type": "https://api.atm-core-banking.local/errors/ERR_INSUFFICIENT_FUNDS",
  "title": "Insufficient Funds",
  "status": 422,
  "detail": "Account 001-SAV-000124-7 has available balance of $140.00, which is insufficient for requested debit of $200.00.",
  "instance": "/api/v1/teller/transactions/withdrawal",
  "errorCode": "ERR_INSUFFICIENT_FUNDS",
  "timestamp": "2026-10-24T10:30:15Z",
  "invalidParams": []
}
```

#### Comprehensive Error Code Catalog:

| Error Code | HTTP Status | Title | Description / Trigger Condition |
|---|---|---|---|
| `ERR_UNAUTHORIZED` | 401 | Unauthorized | Missing, expired, or invalid JWT access token. |
| `ERR_FORBIDDEN_PRIVILEGE` | 403 | Forbidden Privilege | Caller lacks required RBAC role. |
| `ERR_FORBIDDEN_BRANCH_SCOPE` | 403 | Branch Access Denied | Staff user attempted operation outside assigned branch. |
| `ERR_MAKER_CANNOT_BE_CHECKER` | 403 | Segregation of Duties Violation | The maker of a request attempted to approve their own submission. |
| `ERR_STEP_UP_OTP_REQUIRED` | 403 | Step-Up 2FA Required | High-value transfer requires valid customer OTP in `X-Step-Up-OTP`. |
| `ERR_RESOURCE_NOT_FOUND` | 404 | Resource Not Found | Account, CIF, Product, or Transaction ID does not exist. |
| `ERR_IDEMPOTENCY_PAYLOAD_MISMATCH` | 409 | Idempotency Conflict | Same `Idempotency-Key` sent with differing request payload. |
| `ERR_ACCOUNT_NOT_ACTIVE` | 422 | Account Not Active | Account is in `DRAFT`, `CLOSED`, or `PENDING_APPROVAL` status. |
| `ERR_ACCOUNT_FROZEN` | 422 | Account Frozen | Account is under legal or compliance freeze (`FROZEN`). |
| `ERR_POST_NO_DEBIT` | 422 | Post No Debit Restricted | Outgoing debit rejected due to active `POST_NO_DEBIT` flag. |
| `ERR_INSUFFICIENT_FUNDS` | 422 | Insufficient Funds | Requested debit exceeds Available Balance ($Ledger + Overdraft - Holds - Liens - MinBal$). |
| `ERR_LIMIT_EXCEEDED` | 422 | Transaction Limit Exceeded | Amount breaches channel single-transaction or daily limit. |
| `ERR_TILL_NOT_OPEN` | 422 | Till Not Open | Teller attempted cash transaction without an active open till. |
| `ERR_TILL_INSUFFICIENT_CASH` | 422 | Insufficient Till Cash | Physical cash in teller drawer is less than cash withdrawal amount. |
| `ERR_CHEQUE_STOPPED` | 422 | Cheque Payment Stopped | Cheque leaf has an active stop-payment order. |
| `ERR_CHEQUE_ALREADY_USED` | 422 | Cheque Already Used | Cheque leaf status is already `CLEARED` or `BOUNCED`. |
| `ERR_EOD_PIPELINE_RUNNING` | 409 | EOD Pipeline Running | Monolithic operations locked while End-of-Day batch is executing. |
| `ERR_UNBALANCED_JOURNAL` | 500 | Unbalanced Journal Entry | Internal ledger safety violation: sum of debits $\ne$ sum of credits. |

---

### 3. Staff / Branch API Endpoint Catalog with Complete JSON Schemas

```mermaid
flowchart LR
    TELLER[Branch Teller / Staff] --> AUTH["POST /api/v1/auth/login"]
    TELLER --> TILL["POST /api/v1/teller/till/open|close"]
    TELLER --> DEPOSIT["POST /api/v1/teller/transactions/deposit"]
    TELLER --> WITHDRAW["POST /api/v1/teller/transactions/withdrawal"]
    TELLER --> TRF["POST /api/v1/teller/transactions/transfer"]
    TELLER --> CHEQUE["POST /api/v1/teller/cheques/deposit"]
    TELLER --> PASSBOOK["GET /api/v1/accounts/{id}/passbook"]
```

#### 3.1 Authentication & Till Management Endpoints

##### Endpoint: `POST /api/v1/auth/login`
- **Role Required**: Public / Any Staff User
- **Description**: Authenticate staff user with username, password, and RFC 6238 TOTP code.
- **Request Body (JSON)**:
  ```json
  {
    "username": "priya.teller",
    "password": "PriyaSecurePassword123!",
    "totpCode": "583921"
  }
  ```
- **Response 200 OK**:
  ```json
  {
    "success": true,
    "data": {
      "accessToken": "eyJhbGciOiJIUzUxMiIsInR5cCI6IkpXVCJ9...",
      "tokenType": "Bearer",
      "expiresIn": 900,
      "user": {
        "id": 12,
        "username": "priya.teller",
        "firstName": "Priya",
        "lastName": "Sharma",
        "email": "priya.teller@atm-core-banking.local",
        "branchId": 1,
        "branchCode": "BR001",
        "branchName": "Downtown Metro Branch",
        "roles": ["ROLE_TELLER"]
      }
    },
    "meta": {
      "correlationId": "d3b07384-d113-4a18-971e-7b75b9f91a9f",
      "timestamp": "2026-10-24T08:30:00Z",
      "businessDate": "2026-10-24"
    }
  }
  ```

##### Endpoint: `POST /api/v1/auth/refresh`
- **Role Required**: Valid Refresh Cookie
- **Description**: Rotates the HTTP-only refresh token and returns a fresh JWT access token.
- **Response 200 OK**: Same data structure as login with updated `accessToken`.

##### Endpoint: `POST /api/v1/teller/till/open`
- **Role Required**: `ROLE_TELLER`
- **Description**: Opens physical cash till for shift, requisitions cash from branch vault, and posts `VAULT_TILL_TRF` journal.
- **Request Body (JSON)**:
  ```json
  {
    "tillCode": "TILL-BR001-01",
    "openingCashBalance": 1000000,
    "currency": "USD",
    "denominations": [
      { "denomination": 100, "count": 70 },
      { "denomination": 50, "count": 40 },
      { "denomination": 20, "count": 50 }
    ]
  }
  ```
- **Response 201 Created**:
  ```json
  {
    "success": true,
    "data": {
      "tillId": 4,
      "tillCode": "TILL-BR001-01",
      "branchId": 1,
      "assignedUserId": 12,
      "isOpen": true,
      "currentBalance": 1000000,
      "glAccountNumber": "101002",
      "openedAt": "2026-10-24T08:35:12Z"
    }
  }
  ```

##### Endpoint: `POST /api/v1/teller/till/close`
- **Role Required**: `ROLE_TELLER`
- **Description**: Closes assigned till at shift end, returns cash to vault, reconciles physical counts with ledger.
- **Request Body (JSON)**:
  ```json
  {
    "tillCode": "TILL-BR001-01",
    "closingCashPhysicalCount": 1450000,
    "currency": "USD",
    "denominations": [
      { "denomination": 100, "count": 100 },
      { "denomination": 50, "count": 70 },
      { "denomination": 20, "count": 50 }
    ],
    "closingNotes": "Shift reconciled perfectly, zero variance."
  }
  ```

---

#### 3.2 Customer Information File (CIF) & KYC Endpoints

##### Endpoint: `POST /api/v1/customers`
- **Role Required**: `ROLE_CUSTOMER_SERVICE`, `ROLE_BRANCH_MANAGER`
- **Description**: Creates CIF record for Individual, Joint, or Business customer.
- **Request Body (JSON)**:
  ```json
  {
    "customerType": "INDIVIDUAL",
    "firstName": "Anita",
    "middleName": "Rani",
    "lastName": "Patel",
    "dateOfBirth": "1988-04-12",
    "taxIdentifier": "TAX-994-22-1092",
    "nationalIdNumber": "NID-88219401",
    "email": "anita.patel@example.com",
    "phoneNumber": "+1-555-019-2831",
    "addressLine1": "742 Evergreen Terrace",
    "addressLine2": "Apt 4B",
    "city": "Springfield",
    "postalCode": "97477",
    "countryCode": "USA",
    "homeBranchId": 1
  }
  ```
- **Response 201 Created**:
  ```json
  {
    "success": true,
    "data": {
      "id": 101,
      "cifNumber": "CIF-IND-20261024-00101",
      "customerType": "INDIVIDUAL",
      "fullName": "Anita Rani Patel",
      "email": "anita.patel@example.com",
      "kycStatus": "PENDING",
      "riskRating": "LOW",
      "homeBranchId": 1,
      "createdAt": "2026-10-24T09:15:00Z"
    }
  }
  ```

##### Endpoint: `GET /api/v1/customers/{id}`
- **Role Required**: `ROLE_TELLER`, `ROLE_CUSTOMER_SERVICE`, `ROLE_BRANCH_MANAGER`, `ROLE_AUDITOR`
- **Description**: Returns 360 customer view, including demographic data, KYC verification documents, and linked accounts.
- **Response 200 OK**:
  ```json
  {
    "success": true,
    "data": {
      "id": 101,
      "cifNumber": "CIF-IND-20261024-00101",
      "customerType": "INDIVIDUAL",
      "fullName": "Anita Rani Patel",
      "kycStatus": "VERIFIED",
      "riskRating": "LOW",
      "homeBranchCode": "BR001",
      "documents": [
        {
          "id": 1,
          "documentType": "PASSPORT",
          "referenceNumber": "P98214012",
          "verificationStatus": "VERIFIED",
          "verifiedAt": "2026-10-24T09:20:00Z"
        }
      ],
      "accounts": [
        {
          "id": 44,
          "accountNumber": "001-SAV-000102-4",
          "productCode": "SAVINGS_STANDARD",
          "accountStatus": "ACTIVE",
          "ledgerBalance": 500000,
          "availableBalance": 500000,
          "currency": "USD"
        }
      ]
    }
  }
  ```

---

#### 3.3 Account Opening & Maker-Checker Workflows

##### Endpoint: `POST /api/v1/accounts` (Maker)
- **Role Required**: `ROLE_CUSTOMER_SERVICE`
- **Description**: Initiates account opening. Creates account in `DRAFT` status and inserts `approval_request` for checker review.
- **Request Body (JSON)**:
  ```json
  {
    "customerId": 101,
    "productCode": "SAVINGS_STANDARD",
    "operatingMode": "SINGLE",
    "initialDeposit": 50000,
    "currency": "USD",
    "minimumBalanceOverride": null
  }
  ```
- **Response 202 Accepted**:
  ```json
  {
    "success": true,
    "data": {
      "requestId": 82,
      "requestType": "ACCOUNT_OPENING",
      "status": "PENDING",
      "makerUserId": 14,
      "branchId": 1,
      "requestedAt": "2026-10-24T09:30:00Z",
      "message": "Account opening submitted for manager approval."
    }
  }
  ```

##### Endpoint: `POST /api/v1/maker-checker/requests/{id}/approve` (Checker)
- **Role Required**: `ROLE_BRANCH_MANAGER`
- **Description**: Authorizes pending request. Enforces $Maker \ne Checker$. Activates account and generates check-digit account number.
- **Response 200 OK**:
  ```json
  {
    "success": true,
    "data": {
      "requestId": 82,
      "status": "APPROVED",
      "checkerUserId": 8,
      "resolvedAt": "2026-10-24T09:35:00Z",
      "activatedAccountNumber": "001-SAV-000102-4",
      "accountStatus": "ACTIVE"
    }
  }
  ```

---

#### 3.4 Teller Counter Financial Transactions

##### Endpoint: `POST /api/v1/teller/transactions/deposit`
- **Role Required**: `ROLE_TELLER`
- **Headers**: `Idempotency-Key: <UUID>`
- **Description**: Executes cash deposit at teller counter with denomination breakdown.
- **Request Body (JSON)**:
  ```json
  {
    "accountNumber": "001-SAV-000102-4",
    "amount": 25000,
    "currency": "USD",
    "narrative": "Counter cash deposit",
    "denominations": [
      { "denomination": 100, "count": 2 },
      { "denomination": 50, "count": 1 }
    ]
  }
  ```
- **Response 201 Created**:
  ```json
  {
    "success": true,
    "data": {
      "transactionReference": "TXN-20261024-884920",
      "journalEntryId": 4021,
      "accountNumber": "001-SAV-000102-4",
      "transactionCode": "CASH_DEP",
      "amount": 25000,
      "newLedgerBalance": 75000,
      "newAvailableBalance": 75000,
      "postedAt": "2026-10-24T10:14:22Z"
    }
  }
  ```

##### Endpoint: `POST /api/v1/teller/transactions/withdrawal`
- **Role Required**: `ROLE_TELLER`
- **Headers**: `Idempotency-Key: <UUID>`
- **Description**: Executes cash withdrawal at counter under pessimistic row lock.
- **Request Body (JSON)**:
  ```json
  {
    "accountNumber": "001-SAV-000102-4",
    "amount": 10000,
    "currency": "USD",
    "narrative": "Counter cash withdrawal"
  }
  ```
- **Response 201 Created**:
  ```json
  {
    "success": true,
    "data": {
      "transactionReference": "TXN-20261024-884925",
      "journalEntryId": 4022,
      "accountNumber": "001-SAV-000102-4",
      "transactionCode": "CASH_WDL",
      "amount": 10000,
      "newLedgerBalance": 65000,
      "newAvailableBalance": 65000,
      "postedAt": "2026-10-24T10:16:05Z"
    }
  }
  ```

##### Endpoint: `POST /api/v1/teller/transactions/transfer`
- **Role Required**: `ROLE_TELLER`
- **Headers**: `Idempotency-Key: <UUID>`
- **Description**: Inter-account counter transfer with deterministic ascending account lock ordering.
- **Request Body (JSON)**:
  ```json
  {
    "sourceAccountNumber": "001-SAV-000102-4",
    "destinationAccountNumber": "001-SAV-000103-5",
    "amount": 15000,
    "currency": "USD",
    "narrative": "Internal transfer per customer instruction"
  }
  ```
- **Response 201 Created**:
  ```json
  {
    "success": true,
    "data": {
      "transactionReference": "TXN-20261024-884930",
      "journalEntryId": 4023,
      "sourceAccountNumber": "001-SAV-000102-4",
      "destinationAccountNumber": "001-SAV-000103-5",
      "amount": 15000,
      "sourceNewLedgerBalance": 50000,
      "destinationNewLedgerBalance": 85000,
      "postedAt": "2026-10-24T10:20:10Z"
    }
  }
  ```

---

### 4. Back-Office / Operations & Administration API Catalog

#### 4.1 Product Factory & Rate Configuration
- `POST /api/v1/products`: Defines new deposit product template.
- `POST /api/v1/products/{id}/rate-versions`: Configures effective-dated tiered interest slabs.
- `GET /api/v1/products`: Lists all configured products and active interest rates.

#### 4.2 End-of-Day (EOD) Pipeline Controls
- `POST /api/v1/batch/eod/trigger`: Starts the 12-stage EOD batch cycle for business date $T$.
- `GET /api/v1/batch/eod/status`: Real-time execution status of all 12 pipeline steps.
- `POST /api/v1/batch/eod/steps/{stepSeq}/retry`: Idempotently resumes failed pipeline step.
- `POST /api/v1/batch/eod/day-roll`: Advances business date to $T+1$.

#### 4.3 General Ledger & Financial Reporting
- `GET /api/v1/gl/accounts`: Interactive Chart of Accounts tree with live balances.
- `GET /api/v1/gl/reports/trial-balance?asOfDate=2026-10-24`: Generates balanced Trial Balance.
- `GET /api/v1/gl/reports/balance-sheet?asOfDate=2026-10-24`: Generates statutory Balance Sheet ($Assets = Liabilities + Equity$).
- `GET /api/v1/gl/reports/profit-and-loss?from=2026-10-01&to=2026-10-24`: Computes net operating income/loss.

#### 4.4 Compliance, AML & Sanctions
- `GET /api/v1/compliance/aml/alerts?status=OPEN`: Retrieves unassigned AML compliance alerts.
- `POST /api/v1/compliance/aml/cases/{id}/escalate`: Escalates compliance alert to full SAR investigation.
- `POST /api/v1/compliance/sanctions/screen`: Computes fuzzy name similarity against OFAC/UN blocklists.

---

### 5. Customer Internet Banking API Catalog

#### 5.1 Customer Onboarding & Balances
- `POST /api/v1/customer/auth/register`: Self-service portal registration with OTP verification.
- `POST /api/v1/customer/auth/login`: Customer authentication with password and RFC 6238 TOTP.
- `GET /api/v1/customer/accounts`: Lists all deposit accounts owned by customer.
- `GET /api/v1/customer/accounts/{id}/statement?from=2026-09-01&to=2026-10-24`: Historical transaction ledger with running balance.

#### 5.2 Transfers & Term Deposit Self-Service
- `POST /api/v1/customer/transfers/internal`: Transfer to another internal customer account.
- `POST /api/v1/customer/transfers/interbank`: Inter-bank transfer with Step-Up OTP challenge for amounts $> \$1,000.00$.
  - **Headers**: `Idempotency-Key: <UUID>`, `X-Step-Up-OTP: <6-Digit-Code>`
  - **Request Body (JSON)**:
    ```json
    {
      "sourceAccountNumber": "001-SAV-000102-4",
      "beneficiaryAccountNumber": "9988776655",
      "beneficiaryName": "Apex Technologies Inc",
      "beneficiaryRoutingNumber": "ROUTING-021000021",
      "amount": 250000,
      "currency": "USD",
      "narrative": "Consulting invoice 4092 payment"
    }
    ```
  - **Response 201 Created**: Status `PENDING_CLEARING`.
- `POST /api/v1/customer/deposits/fixed`: Instant Fixed Deposit booking with debit of savings.
- `POST /api/v1/customer/deposits/fixed/{id}/premature-closure`: Liquidates FD before maturity with penalty math.
- `POST /api/v1/customer/cheques/stop`: Instant stop-payment order on cheque leaf.

---

### 6. Channel Gateway API (ATM / POS / Switch) with HMAC-SHA256

External payment switches authenticate using cryptographic signatures in header `X-Channel-Signature`.

#### Endpoints:
- `POST /api/v1/channel/balance-inquiry`: Sub-50ms balance check returning Available and Ledger balances.
- `POST /api/v1/channel/debit`: Guaranteed idempotent cash withdrawal debit from ATM/POS.
  - **Headers**: `X-Channel-Id: SWITCH-01`, `X-Channel-Timestamp: 1729766000`, `X-Channel-Signature: Base64(HMAC)`, `Idempotency-Key: <UUID>`
  - **Request Body (JSON)**:
    ```json
    {
      "terminalId": "ATM-NYC-004",
      "accountNumber": "001-SAV-000102-4",
      "amount": 10000,
      "currency": "USD"
    }
    ```
  - **Response 200 OK**:
    ```json
    {
      "success": true,
      "data": {
        "channelAuthorizationCode": "AUTH-ATM-89210",
        "accountNumber": "001-SAV-000102-4",
        "debitedAmount": 10000,
        "remainingAvailableBalance": 40000,
        "clearedAt": "2026-10-24T10:33:20Z"
      }
    }
    ```
- `POST /api/v1/channel/reversal`: Reverses prior channel debit if cash dispenser jammed.

---

### 7. Transactional Outbox Event Catalog

Whenever financial state transitions occur, structured events are written to `outbox_event` within the same database transaction:

| Event Type | Aggregate Type | Trigger Condition | Sample Payload Summary |
|---|---|---|---|
| `AccountOpenedEvent` | `Account` | Account activated by checker | `{ "accountNumber": "001-SAV-102", "cif": "CIF-101", "product": "SAVINGS" }` |
| `TransactionPostedEvent` | `JournalEntry` | Successful ledger journal write | `{ "entryRef": "JE-902", "amount": 50000, "txnCode": "CASH_DEP", "accounts": [...] }` |
| `HoldPlacedEvent` | `AmountHold` | Temporary hold created | `{ "holdRef": "HOLD-301", "account": "001-SAV-102", "amount": 2500 }` |
| `AccountDormantEvent` | `Account` | EOD marked inactivity $> 730$ days | `{ "accountNumber": "001-SAV-102", "daysInactive": 731 }` |
| `TermDepositMaturedEvent`| `FixedDeposit`| EOD detected maturity reached | `{ "depositId": 45, "principal": 1000000, "interestPaid": 52000 }` |
| `AmlThresholdBreachedEvent`| `AmlAlert` | Cash movement $\ge \$10,000.00$ | `{ "txnRef": "TX-401", "amount": 1200000, "customer": "CIF-101" }` |
