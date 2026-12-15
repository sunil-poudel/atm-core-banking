# ATM-Core-Banking: Security & Compliance Specification
## Threat Model (STRIDE), Authentication Lifecycles, RBAC Matrix, Maker-Checker Controls, Field-Level Encryption, and OWASP ASVS Verification

**Document Identifier**: `DOC-06-SECURITY`  
**Classification**: Normative Security Specification  
**Status**: APPROVED  

---

### 1. Threat Model & STRIDE Analysis

In accordance with banking industry risk governance, the threat landscape of `atm-core-banking` is evaluated using Microsoft's STRIDE framework:

```mermaid
mindmap
  root((STRIDE Banking<br/>Threat Model))
    Spoofing Identity
      Staff Credential Theft
      Channel API Replay
      Mitigation: MFA TOTP + HMAC
    Tampering with Data
      Direct DB Ledger Mutation
      In-Transit Payload Modification
      Mitigation: Balanced Ledger Invariants + Reversals
    Repudiation
      Disputed Cash Withdrawals
      Denied Maker Requests
      Mitigation: Immutable Audit Log + IP + Signatures
    Information Disclosure
      PII Exposure in Logs
      Leaked SSN or Passwords
      Mitigation: AES-GCM-256 + Log Redaction Filter
    Denial of Service
      Concurrent Lock Saturation
      EOD Batch Starvation
      Mitigation: Deterministic Ascending Locks + Timeouts
    Elevation of Privilege
      Maker Approving Own Account
      Cross-Branch Access Bypass
      Mitigation: Four-Eyes Check + Branch Scope Guard
```

| STRIDE Threat Category | Potential Attack Vector | Core Banking Countermeasure & Control |
|---|---|---|
| **Spoofing Identity** | Attacker compromises staff password or steals customer session token. | Mandatory RFC 6238 TOTP 2FA for staff and customer transfers; short-lived 15-minute JWT access tokens; rotating refresh tokens with automatic reuse revocation. |
| **Tampering with Data** | Malicious insider attempts to alter account balance or tamper with journal amounts. | Flyway-managed append-only ledger; row-level balance derivation verified against immutable posting legs; automated nightly subledger-to-GL reconciliation. |
| **Repudiation** | Teller or customer claims a financial transaction was never authorized. | Immutable `audit_log` records capturing user ID, role, branch, IP, user-agent, correlation ID, before/after JSON state snapshots; mandatory unique `Idempotency-Key`. |
| **Information Disclosure** | Sensitive customer identifiers (tax IDs, national ID, passport numbers) exposed in database dumps or logs. | Field-level encryption (AES-GCM-256) at rest; Logback redaction filters masking tax IDs, account numbers, and cryptographic secrets. |
| **Denial of Service** | Malicious actor triggers concurrent transfers between cross-locked accounts to exhaust DB connection pools. | Deterministic ascending account ID locking algorithm eliminates deadlocks; pessimistic query timeouts (`javax.persistence.query.timeout = 5000ms`). |
| **Elevation of Privilege** | Teller opens account without authorization or CSR approves own overdraft increase. | Dual-control Maker-Checker framework enforced at service level; hard database check constraint `chk_maker_ne_checker CHECK (maker_user_id != checker_user_id)`. |

---

### 2. Authentication Architectures & Lifecycles

#### 2.1 Staff Authentication with Rotating Refresh Tokens
```mermaid
sequenceDiagram
    autonumber
    actor Staff as Priya (Teller)
    participant Client as Branch App
    participant Auth as Auth Controller & JwtService
    participant DB as PostgreSQL 17

    Staff->>Client: Enter Username + Password + TOTP
    Client->>Auth: POST /api/v1/auth/login {username, password, totp}
    Auth->>DB: Fetch StaffUser, verify BCrypt password hash
    Auth->>Auth: Validate RFC 6238 TOTP code against totp_secret
    Auth->>DB: INSERT refresh_token (Family ID, Hash, Expiry: 7 days)
    Auth-->>Client: 200 OK (Body: Access JWT [15 min]; Cookie: Refresh Token [HTTP-Only, SameSite=Strict])
    
    Note over Client,Auth: 15 minutes later - Access Token Expires
    Client->>Auth: POST /api/v1/auth/refresh (Cookie: Refresh Token)
    Auth->>DB: Validate Refresh Token Hash
    alt Token Reused / Stolen
        Auth->>DB: UPDATE refresh_token SET is_revoked = TRUE WHERE family_id = ?
        Auth-->>Client: 401 Unauthorized (Session Terminated)
    else Token Valid
        Auth->>DB: Mark old token revoked, INSERT new refresh token in same family
        Auth-->>Client: 200 OK (New Access JWT + New Refresh Cookie)
    end
```

#### 2.2 Customer Internet Banking Authentication & Step-Up 2FA
- **Primary Authentication**: Username / Email and BCrypt password (cost factor 12).
- **Mandatory 2FA**: TOTP code verified on login via Google Authenticator / FreeOTP compatible generator.
- **High-Value Transfer Step-Up**: Outward transfers exceeding $\$1,000.00$ ($100,000$ minor units) require secondary one-time challenge delivered to customer notification dev outbox, passed via `X-Step-Up-OTP` header.

#### 2.3 Channel Gateway HMAC-SHA256 Machine-to-Machine Authentication
Channel partners (ATMs, switches, mobile networks) authenticate using symmetric pre-shared keys:
- The request body is hashed via SHA-256.
- A canonical signature string is constructed:
  $$\text{StringToSign} = \text{HTTP\_VERB} + "\backslash n" + \text{URI} + "\backslash n" + \text{TIMESTAMP} + "\backslash n" + \text{BODY\_HASH}$$
- The client computes $\text{Base64}(\text{HMAC-SHA256}(SecretKey, \text{StringToSign}))$ and transmits it in header `X-Channel-Signature`.
- Replay prevention: Requests with timestamps older than 300 seconds are rejected with HTTP 401.

---

### 3. Role-Based Access Control (RBAC) & Branch Scoping Matrix

The system enforces multi-tier authorization. Operations require specific roles, and branch-scoped staff are restricted to their assigned branch:

| Feature / Endpoint Resource | TELLER | CUSTOMER SERVICE | BRANCH MANAGER | OPERATIONS | FINANCE | COMPLIANCE OFFICER | AUDITOR | ADMIN | CUSTOMER |
|---|:---:|:---:|:---:|:---:|:---:|:---:|:---:|:---:|:---:|
| **Open / Close Assigned Till** | ✅ (Own) | ❌ | ✅ (Auth) | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| **Counter Cash Deposit / Withdrawal** | ✅ | ❌ | ✅ (Override) | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| **Create CIF / Upload KYC** | ❌ | ✅ | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| **Verify KYC Documents** | ❌ | ✅ | ✅ | ❌ | ❌ | ✅ | ❌ | ❌ | ❌ |
| **Account Opening Maker** | ❌ | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| **Account Opening Checker** | ❌ | ❌ | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| **Place / Release Amount Hold** | ✅ (Counter) | ✅ | ✅ | ✅ | ❌ | ✅ (Lien) | ❌ | ❌ | ❌ |
| **Issue Cheque Book** | ❌ | ✅ | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ |
| **Stop Cheque Payment** | ✅ | ✅ | ✅ | ✅ | ❌ | ❌ | ❌ | ❌ | ✅ (Own) |
| **Trigger / Monitor EOD Pipeline** | ❌ | ❌ | ❌ | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ |
| **Inter-Bank Clearing Processing** | ❌ | ❌ | ❌ | ✅ | ❌ | ❌ | ❌ | ❌ | ❌ |
| **Chart of Accounts Maintenance** | ❌ | ❌ | ❌ | ❌ | ✅ | ❌ | ❌ | ❌ | ❌ |
| **Trial Balance / Balance Sheet** | ❌ | ❌ | ❌ | ❌ | ✅ | ❌ | ✅ (Read) | ❌ | ❌ |
| **Subledger-to-GL Reconciliation** | ❌ | ❌ | ❌ | ❌ | ✅ | ❌ | ✅ (Read) | ❌ | ❌ |
| **AML Alerts & Case Adjudication**| ❌ | ❌ | ❌ | ❌ | ❌ | ✅ | ✅ (Read) | ❌ | ❌ |
| **CTR Regulatory Filing** | ❌ | ❌ | ❌ | ❌ | ❌ | ✅ | ✅ (Read) | ❌ | ❌ |
| **Staff User & Branch Admin** | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ✅ | ❌ |
| **View Audit Trail** | ❌ | ❌ | ❌ | ❌ | ❌ | ✅ (AML) | ✅ (Full) | ✅ | ❌ |
| **Customer Self-Service Banking** | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ❌ | ✅ (Own) |

---

### 4. Maker-Checker Segregation of Duties Enforcement

Dual authorization is hardcoded into the core business logic to eliminate operational fraud:

```mermaid
flowchart TD
    SUBMIT[Maker submits sensitive request] --> RECORD[Create approval_request: maker_id = M]
    RECORD --> PEND[Entity in PENDING_APPROVAL state]
    PEND --> ATTEMPT[User C attempts to approve request]
    ATTEMPT --> CHECK{Is C == M?}
    CHECK -- Yes --> FORBIDDEN[HTTP 403 Forbidden: ERR_MAKER_CANNOT_BE_CHECKER]
    CHECK -- No --> HAS_ROLE{Does C hold CHECKER role?}
    HAS_ROLE -- No --> DENY[HTTP 403 Forbidden: ERR_FORBIDDEN_PRIVILEGE]
    HAS_ROLE -- Yes --> EXECUTE[Apply Entity State Mutation + Record Approval in Audit Trail]
```

#### Maker-Checker Invariant Rules:
1. **Creator-Approver Identity Separation**: $C_{checker} \ne M_{maker}$. Enforced both in Java service logic and by database constraint `chk_maker_ne_checker`.
2. **Entity State Suspension**: During pending approval, the entity cannot perform operations (e.g., an account in `PENDING_APPROVAL` rejects all debits and credits).
3. **Audit History Retention**: Rejections and cancellations preserve full historical records with comments from both maker and checker.

---

### 5. Field-Level Encryption & Data Protection

Personal Identifiable Information (PII) is encrypted before persistence in PostgreSQL 17:
- **Encrypted Columns**: `customer.tax_identifier`, `customer.national_id_number`.
- **Algorithm**: Authenticated AES-GCM with 256-bit key length and unique 96-bit Initialization Vector (IV) per record.
- **Key Derivation**: Root master key injected via environment variable `CBS_MASTER_ENCRYPTION_KEY`, expanded using HKDF-SHA256.
- **Storage Format**: `Base64(IV [12 bytes] + Ciphertext + GCM Tag [16 bytes])`.

#### 5.1 AES-GCM-256 JPA Attribute Converter Implementation
```java
@Converter
public class FieldEncryptionConverter implements AttributeConverter<String, String> {
    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int TAG_LENGTH_BIT = 128;
    private static final int IV_LENGTH_BYTE = 12;

    private final SecretKey secretKey;
    private final SecureRandom secureRandom = new SecureRandom();

    public FieldEncryptionConverter(@Value("${cbs.master.encryption-key}") String masterKey) {
        byte[] keyBytes = HexFormat.of().parseHex(masterKey);
        this.secretKey = new SecretKeySpec(keyBytes, "AES");
    }

    @Override
    public String convertToDatabaseColumn(String plainText) {
        if (plainText == null || plainText.isBlank()) return plainText;
        try {
            byte[] iv = new byte[IV_LENGTH_BYTE];
            secureRandom.nextBytes(iv);
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, new GCMParameterSpec(TAG_LENGTH_BIT, iv));
            byte[] cipherText = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
            byte[] combined = new byte[iv.length + cipherText.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(cipherText, 0, combined, iv.length, cipherText.length);
            return Base64.getEncoder().encodeToString(combined);
        } catch (Exception e) {
            throw new SecurityException("Failed to encrypt sensitive field", e);
        }
    }

    @Override
    public String convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isBlank()) return dbData;
        try {
            byte[] combined = Base64.getDecoder().decode(dbData);
            byte[] iv = new byte[IV_LENGTH_BYTE];
            System.arraycopy(combined, 0, iv, 0, iv.length);
            byte[] cipherText = new byte[combined.length - iv.length];
            System.arraycopy(combined, iv.length, cipherText, 0, cipherText.length);
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, new GCMParameterSpec(TAG_LENGTH_BIT, iv));
            byte[] plainText = cipher.doFinal(cipherText);
            return new String(plainText, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new SecurityException("Failed to decrypt sensitive field", e);
        }
    }
}
```

---

### 6. RFC 6238 TOTP Two-Factor Authentication Engine

The system implements Time-Based One-Time Password (TOTP) compliant with RFC 6238:
- **Base Algorithm**: HMAC-SHA1
- **Time Step Window ($X$)**: 30 seconds
- **Code Length**: 6 decimal digits
- **Allowed Time Skew Window**: $\pm 1$ step (verifies $T-1$, $T$, and $T+1$ to tolerate minor client clock drift)

#### TOTP Verification Algorithm:
```java
public class TotpEngine {
    public static boolean verifyCode(String base32Secret, String inputCode, Instant now) {
        Base32 base32 = new Base32();
        byte[] key = base32.decode(base32Secret);
        long currentWindow = now.getEpochSecond() / 30;

        for (int i = -1; i <= 1; i++) {
            long window = currentWindow + i;
            String generatedCode = generateCode(key, window);
            if (generatedCode.equals(inputCode)) {
                return true;
            }
        }
        return false;
    }

    private static String generateCode(byte[] key, long window) {
        byte[] data = ByteBuffer.allocate(8).putLong(window).array();
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key, "RAW"));
            byte[] hash = mac.doFinal(data);
            int offset = hash[hash.length - 1] & 0x0F;
            int binary = ((hash[offset] & 0x7F) << 24)
                       | ((hash[offset + 1] & 0xFF) << 16)
                       | ((hash[offset + 2] & 0xFF) << 8)
                       | (hash[offset + 3] & 0xFF);
            int otp = binary % 1_000_000;
            return String.format("%06d", otp);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to calculate TOTP HMAC", e);
        }
    }
}
```

---

### 7. Logging Redaction & Audit Safeguards

All structured JSON application logs pass through a Logback masking filter preventing credential leakage:
- **Card / PAN Masking**: First 6 and last 4 digits retained; middle digits masked (`411111******1111`).
- **Account Numbers**: Last 4 digits retained (`*******0102-4`).
- **Secrets & Passwords**: Completely replaced with `[REDACTED]`.
- **PII Tax IDs**: Completely replaced with `[CONFIDENTIAL]`.

---

### 8. OWASP ASVS Level 2 Verification Checklist

The system implements controls mapped to OWASP Application Security Verification Standard (ASVS) Level 2:

| ASVS Section | Verification Requirement | Implementation in ATM-Core-Banking |
|---|---|---|
| **V1: Architecture** | All security controls centralized and enforced server-side. | Spring Security filter chain with custom authorization managers. |
| **V2: Authentication** | Secure password hashing; MFA implementation. | BCrypt work factor 12; RFC 6238 TOTP with time-skew window $\pm 1$. |
| **V3: Session Management** | Protection against session fixation and token theft. | Rotating refresh tokens; short-lived access tokens; in-memory client storage. |
| **V4: Access Control** | Principle of least privilege; no bypass of horizontal/vertical controls. | RBAC permission matrix; Branch scoping interceptor; Maker-Checker guard. |
| **V5: Validation & Sanitization**| Strict input validation; RFC 9457 error contracts. | Jakarta Bean Validation 3.1; parameterized SQL via Spring Data JPA. |
| **V6: Cryptography** | Secure cryptographic algorithms and key management. | AES-GCM-256 for PII; HMAC-SHA256 for channel signatures; SHA-256 for idempotency. |
| **V8: Error Handling & Logging** | Immutable audit trail; zero sensitive data in logs. | Append-only `audit_log` table; Logback regex-based JSON masking filters. |
| **V14: Configuration** | Hardened container environments; zero default secrets. | Multi-stage distroless containers; non-root user execution; env-based secret injection. |
