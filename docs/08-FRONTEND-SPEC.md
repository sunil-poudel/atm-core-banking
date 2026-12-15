# ATM-Core-Banking: Frontend Specification & UX Blueprint
## Angular 22 Architecture, Signals State Management, Complete Screen Catalogs, Design System Tokens, and WCAG AA Accessibility

**Document Identifier**: `DOC-08-FRONTEND-SPEC`  
**Classification**: Normative Frontend Specification  
**Status**: APPROVED  

---

### 1. Frontend Architectural Blueprint

The frontend architecture of `atm-core-banking` is built on **Angular 22** using a high-performance modern pattern:

```mermaid
flowchart TB
    subgraph CoreFrontend ["Angular 22 Core Architecture"]
        STANDALONE["Standalone Components (No NgModules)"]
        SIGNALS["Fine-Grained Signals State Management (signal, computed, effect)"]
        CHANGE_DET["OnPush & Zoneless Change Detection"]
        HTTP_CLIENT["Fetch-based HttpClient with Functional Interceptors"]
        DESIGN_SYS["Angular Material 22 Design System (Light / Dark Tokens)"]
    end

    subgraph AppSuite ["Dedicated Banking Applications"]
        BRANCH_APP["1. Branch / Teller Portal (/teller)"]
        ADMIN_APP["2. Back-Office & Operations Portal (/admin)"]
        CUST_APP["3. Customer Internet Banking Portal (/portal)"]
    end

    CoreFrontend --> AppSuite
```

#### Key Architecture Invariants:
1. **Standalone Architecture**: 100% Standalone Components, Directives, and Pipes. Zero legacy `NgModule` declarations.
2. **Signal-Driven Reactive State**: Component state is managed via Angular Signals (`signal()`, `computed()`, and `effect()`). No complex Redux boilerplate for local component UI state.
3. **In-Memory Token Security**: JWT access tokens are maintained strictly in memory within an Angular `AuthSignalService`. Refresh tokens reside in secure `HttpOnly`, `SameSite=Strict` cookies.
4. **Universal State Handling**: Every data-driven screen implements explicit UI representations for all four fundamental states:
   - **Loading State**: Content-shaped shimmer skeletons (no raw spinner center screen).
   - **Success / Loaded State**: Clean, responsive layout with formatted currency and dates.
   - **Empty State**: Contextual illustration, friendly explanatory copy, and clear action button.
   - **Error State**: Non-blocking RFC 9457 error banner with error code, human explanation, and retry CTA.

#### 1.1 Angular Signals State Pattern Example
```typescript
@Component({
  selector: 'app-cash-desk',
  standalone: true,
  imports: [CommonModule, FormsModule, MatCardModule, MatButtonModule],
  templateUrl: './cash-desk.component.html',
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class CashDeskComponent {
  private readonly tellerService = inject(TellerService);
  
  // Reactive Signals
  readonly account = signal<AccountDetails | null>(null);
  readonly depositAmount = signal<number>(0);
  readonly isLoading = signal<boolean>(false);
  readonly errorMessage = signal<string | null>(null);
  
  // Computed Signal: Validate deposit
  readonly isValidDeposit = computed(() => {
    return this.account() !== null && this.depositAmount() > 0 && !this.isLoading();
  });
  
  // Computed Signal: Anticipated New Balance
  readonly anticipatedBalance = computed(() => {
    const acc = this.account();
    return acc ? acc.ledgerBalance + this.depositAmount() : 0;
  });

  async executeDeposit(): Promise<void> {
    if (!this.isValidDeposit()) return;
    this.isLoading.set(true);
    this.errorMessage.set(null);
    try {
      const res = await this.tellerService.postDeposit({
        accountNumber: this.account()!.accountNumber,
        amount: this.depositAmount()
      });
      this.account.set(res.updatedAccount);
      this.depositAmount.set(0);
    } catch (err: any) {
      this.errorMessage.set(err.detail || 'Failed to post deposit');
    } finally {
      this.isLoading.set(false);
    }
  }
}
```

---

### 2. Design System Tokens, Themes, and Accessibility Standards

#### 2.1 Color Palette & Theme Tokens (CSS Custom Properties)
The design system supports seamless Light and Dark modes compliant with WCAG 2.1 AA contrast ratios ($\ge 4.5:1$ for normal text, $\ge 3:1$ for large headings and icons):

```css
:root {
  /* Brand Primary Colors */
  --cbs-primary-500: #0f4c81; /* Classic Banking Navy */
  --cbs-primary-600: #0c3b64;
  --cbs-primary-100: #e3edf7;
  
  /* Financial Accent Colors */
  --cbs-success-500: #0a7c42; /* Ledger Credit Green */
  --cbs-danger-500:  #b3261e; /* Ledger Debit / Warning Red */
  --cbs-warning-500: #c26100; /* Attention Amber */
  --cbs-neutral-900: #1b1b1f; /* Surface Dark */
  --cbs-neutral-100: #f4f5f8; /* Surface Light */
  
  /* Typography */
  --cbs-font-sans: 'Inter', -apple-system, BlinkMacSystemFont, sans-serif;
  --cbs-font-mono: 'JetBrains Mono', 'Fira Code', monospace; /* Account & Journal entries */
}

[data-theme="dark"] {
  --cbs-surface: #121316;
  --cbs-surface-variant: #1e2025;
  --cbs-text-primary: #e2e2e6;
  --cbs-text-secondary: #a0a4ad;
  --cbs-border: #2b2e35;
  --cbs-primary-500: #4d90cd;
  --cbs-success-500: #2ea043;
  --cbs-danger-500: #f85149;
}
```

#### 2.2 Accessibility (a11y) Invariants
- Full keyboard navigation: Logical `tabindex`, visible focus indicators (`outline: 2px solid var(--cbs-primary-500)`).
- Semantic HTML: Correct usage of `<main>`, `<nav>`, `<header>`, `<table>`, `<dialog>`.
- ARIA semantics: `aria-expanded`, `aria-live="polite"` for dynamic balances, `role="alert"` for RFC 9457 errors.
- Automated testing: Every screen audited via Playwright with `@axe-core/playwright` with zero critical or serious accessibility violations.

---

### 3. Branch / Teller Application Screen Catalog (`/teller`)

```mermaid
flowchart TD
    LOGIN["Teller Shift Login"] --> DASH["Teller Dashboard & Till Balance"]
    DASH --> TILL_OP["Till Open / Close & Vault Requisitions"]
    DASH --> CUST_360["Customer Search & 360 View"]
    DASH --> CASH_DESK["Cash Desk (Deposit / Withdrawal)"]
    DASH --> CHEQUE_DESK["Cheque Deposit & Clearance"]
    DASH --> MAKER_ACC["Account Opening Wizard (Maker)"]
    DASH --> CHECKER_INBOX["Manager Approvals (Checker)"]
    DASH --> PASSBOOK["Passbook & Statement Printing"]
```

#### 3.1 Screen Specifications:
1. **Teller Shift Login & Till Opening (`/teller/shift/open`)**:
   - Displays assigned physical drawer code, system business date, and vault cash status.
   - Allows teller to verify physical cash received from vault and enter starting denominations.
   - Posts `VAULT_TILL_TRF` journal upon manager authorization.
2. **Customer Search & 360 View (`/teller/customers`)**:
   - Instant search by CIF Number, National ID, Phone, or Legal Name.
   - Displays customer overview card: Photo/Signature specimen, KYC status badge, risk category, total aggregated relationship balance, and linked active accounts.
3. **Cash Desk (Deposit & Withdrawal) (`/teller/cash-desk`)**:
   - Account number input with instant Luhn verification and holder name popup.
   - Real-time display of Ledger Balance vs Available Balance.
   - Denomination counter grid ($100, $50, $20, $10, $5, $1, coins) auto-calculating total amount.
   - Automatic Currency Transaction Report (CTR) alert popup if cash amount $\ge \$10,000.00$.
4. **Account Opening Wizard (Maker) (`/teller/accounts/new`)**:
   - 3-step wizard: (1) Select verified customer CIF, (2) Choose product factory template (Savings/Current), (3) Set initial deposit and operating mandates.
   - Submits request to Maker-Checker queue in `PENDING_APPROVAL` status.
5. **Manager Approval Inbox (Checker) (`/teller/approvals`)**:
   - Displays real-time list of branch maker requests requiring four-eyes authorization.
   - Side-by-side comparison of proposed account parameters against customer profile.
   - Enforces check: If active user is the maker, the Approve button is disabled with warning *"Maker cannot approve own request"*.
6. **Passbook & Statement Printing (`/teller/passbook`)**:
   - Formatted physical printer view simulating passbook line-by-line printing with running balance alignment.
7. **Branch Day-Close (`/teller/branch/day-close`)**:
   - Branch manager dashboard verifying that all branch tills are reconciled, variances are cleared, and vault is locked for overnight batch.

---

### 4. Back-Office / Operations & Administration Portal (`/admin`)

#### 4.1 Screen Specifications:
1. **End-of-Day (EOD) Pipeline Monitor (`/admin/batch/eod`)**:
   - Interactive 12-step pipeline visualization showing real-time step status (PENDING, RUNNING, COMPLETED, FAILED).
   - Step execution duration timer, count of records processed, and live terminal log drawer.
   - Action controls: "Trigger EOD", "Retry Step", and "Execute Day Roll".
2. **General Ledger Explorer & Chart of Accounts (`/admin/gl/chart-of-accounts`)**:
   - Interactive hierarchical tree view of 6-digit GL accounts categorized into Assets, Liabilities, Equity, Revenue, and Expense.
   - Filter by control accounts, live debit/credit balances, and drill-down into posting journal legs.
3. **Financial Statements Viewer (`/admin/gl/reports`)**:
   - **Trial Balance**: Verifies $\sum DR \equiv \sum CR$ with zero variance indicator.
   - **Balance Sheet**: Shows classified assets equal liabilities plus equity.
   - **Profit & Loss**: Shows interest income, interest expense, fees, and net operating income.
   - Export buttons for PDF and CSV formats.
4. **Product Factory & Rate Slabs (`/admin/products`)**:
   - Create and configure deposit products, day-count conventions, and dormancy thresholds.
   - Rate Versioning tab: Visual timeline editor for progressive interest slabs with effective activation dates.
5. **Reconciliation Workbench (`/admin/reconciliation`)**:
   - Discrepancy dashboard matching Customer Subledgers vs GL Control Accounts, and Till Drawers vs Cash GL.
   - Resolution workflow for tagging, annotating, and settling variances.
6. **AML Compliance & Case Manager (`/admin/compliance/aml`)**:
   - Filterable alert queue: CTR Threshold hits, Structuring patterns, Velocity breaches, and Sanctions matches.
   - Case detail view: Complete customer financial graph, transaction history, notes log, and actions ("Escalate", "File SAR", "Dismiss as False Positive").
7. **User Administration & Audit Viewer (`/admin/users`, `/admin/audit`)**:
   - Provision staff users, bind to branches, assign RBAC roles, and reset TOTP secrets.
   - Searchable, immutable audit log with JSON diff viewer showing before/after entity state deltas.

---

### 5. Customer Internet Banking Portal (`/portal`)

```mermaid
flowchart TD
    CLOGIN["Customer Login + 2FA TOTP"] --> CDASH["Account Summary & Balances"]
    CDASH --> CSTMNT["Statements & Transaction History"]
    CDASH --> CTRF["Fund Transfers (Internal & Inter-Bank)"]
    CDASH --> CBENEF["Beneficiary Management"]
    CDASH --> CDEPOSIT["Term Deposits (Book FD / RD)"]
    CDASH --> CSERVICES["Cheque Book Request & Stop Payment"]
    CDASH --> CPROFILE["Security & Notification Settings"]
```

#### 5.1 Screen Specifications:
1. **Customer Dashboard (`/portal/dashboard`)**:
   - High-level net worth summary card (Total Deposits, Total Available).
   - Account carousel showing Savings, Current, and Term Deposit cards with quick actions ("Transfer", "View Statement", "Book Deposit").
   - Recent transaction feed with category icons and running balance badges.
2. **Account Statement & Filter (`/portal/accounts/:id/statement`)**:
   - Filter by date range, transaction type (debit/credit), and search keywords.
   - Detailed ledger table with Value Date, Narrative, Reference Number, Debit, Credit, and Running Balance.
   - One-click export to CSV and formatted printable PDF.
3. **Fund Transfers & Step-Up 2FA (`/portal/transfers`)**:
   - Tabbed interface: "Own Accounts", "Internal Payee", "Inter-Bank Wire (NEFT/RTGS)".
   - Real-time Available Balance indicator and fee preview.
   - Step-Up challenge modal automatically prompted if amount $> \$1,000.00$, verifying OTP generated in dev outbox.
4. **Fixed & Recurring Deposit Booking (`/portal/deposits/new`)**:
   - Interactive term deposit calculator: Enter principal and tenure to see interest rate slab and maturity payout instantly.
   - Select maturity instruction (Auto-renew principal + interest vs Payout to savings).
   - Instant booking with atomic debit of source savings account.
5. **Cheque Services (`/portal/cheques`)**:
   - Request new cheque book (25 or 50 leaves).
   - Stop-Payment tool: Enter leaf number and reason, instantly updating status to `STOPPED` and preventing clearing presentment.
6. **Dev Notification Outbox Viewer (`/portal/dev-outbox`)**:
   - In-app utility drawer allowing testers and customers to inspect simulated SMS alerts, transfer OTPs, and email statements delivered by the system outbox.
