# ATM-Core-Banking: Business Rules & Algorithmic Recipes
## Mathematical Formulas, Double-Entry Posting Recipes, Concurrency Algorithms, EOD Pipeline, AML Rules, and 40+ Concrete Worked Examples

**Document Identifier**: `DOC-05-BUSINESS-RULES`  
**Classification**: Normative Algorithmic Specification  
**Status**: APPROVED  

---

### 1. Account Number Generation & Luhn Modulo 10 Check Digit

To prevent customer entry errors and fraudulent misdirection, every deposit and loan account number is deterministically synthesized using a 14-character structured format:

$$\text{AccountNumber} = \text{BranchPrefix (3 digits)} - \text{ProductTypeCode (3 chars)} - \text{SequentialNumber (6 digits)} - \text{CheckDigit (1 digit)}$$

Example: `001-SAV-000102-4`

#### Check Digit Algorithm (Luhn Modulo 10 Variant for Alphanumeric Payload):
1. Extract all alphanumeric characters from the prefix, product code, and sequence, converting uppercase letters to their ASCII-based positional digits ($A=1, B=2, \dots, Z=26$).
2. Take the resulting numeric string $D_1 D_2 \dots D_k$.
3. Starting from the rightmost digit, double every second digit. If doubling results in a number $> 9$, sum its digits ($2 \times 7 = 14 \implies 1 + 4 = 5$).
4. Compute the sum $S$ of all processed digits.
5. The check digit $C$ is:
   $$C = (10 - (S \pmod{10})) \pmod{10}$$
6. Verification: When validating an account number, computing Luhn across the full string (including $C$) must yield $S_{total} \pmod{10} \equiv 0$.

---

### 2. Available Balance & Overdraft Mathematics

A fundamental law of core banking is the strict separation between **Ledger Balance** (historical posted accounting reality) and **Available Balance** (withdrawable purchasing power).

#### Mathematical Formula:
$$\text{AvailableBalance} = \text{LedgerBalance} + \text{OverdraftLimit} - \sum \text{ActiveHolds} - \sum \text{ActiveLiens} - \text{MinimumBalance}$$

Where:
- $\text{LedgerBalance}$: Net sum of all posted credits minus posted debits. Can be negative up to $-\text{OverdraftLimit}$ for current accounts.
- $\text{OverdraftLimit}$: Approved credit buffer ($0$ for standard savings accounts).
- $\text{ActiveHolds}$: Temporary authorizations (card holds, pending counter drafts) with status `ACTIVE` and expiry date $\ge \text{CurrentBusinessDate}$.
- $\text{ActiveLiens}$: Formal legal or collateral encumbrances with status `ACTIVE`.
- $\text{MinimumBalance}$: Contractual minimum balance defined by product factory or custom account override.

#### Debit Validation Rule:
For any debit transaction of amount $A$:
$$\text{If } A \le \text{AvailableBalance} \implies \text{PERMITTED}$$
$$\text{If } A > \text{AvailableBalance} \implies \text{REJECT with } \texttt{ERR\_INSUFFICIENT\_FUNDS}$$

---

### 3. Double-Entry Posting Engine & Journal Recipes

The General Ledger adheres to immutable, balanced, double-entry bookkeeping:
$$\sum \text{Debit Amounts} \equiv \sum \text{Credit Amounts}$$

Every financial event maps to a predefined Transaction Code and journal recipe:

```mermaid
flowchart TD
    TXN[Incoming Transaction Event] --> VAL[Validate Account State & Available Balance]
    VAL --> LOCK[Acquire Row Locks in Ascending Account ID Order]
    LOCK --> RECIPE[Lookup Predefined Journal Posting Recipe]
    RECIPE --> POST[Create Immutable Journal Entry + Posting Legs]
    POST --> BAL[Update Account & Till / Vault Ledger Balances]
    BAL --> OUTBOX[Insert Outbox Event for Asynchronous Notification]
```

#### Standard Transaction Code Journal Recipes:

| Transaction Code | Event Description | Debit Leg (DR) | Credit Leg (CR) |
|---|---|---|---|
| `CASH_DEP` | Cash deposit at teller station | Asset GL `101002` (Teller Till Cash) | Customer Account / Liability GL `201001` (Savings Control) |
| `CASH_WDL` | Cash withdrawal at teller station | Customer Account / Liability GL `201001` (Savings Control) | Asset GL `101002` (Teller Till Cash) |
| `VAULT_TILL_TRF` | Replenish till cash from vault | Asset GL `101002` (Teller Till Cash) | Asset GL `101001` (Vault Cash) |
| `TILL_VAULT_TRF` | Return surplus till cash to vault | Asset GL `101001` (Vault Cash) | Asset GL `101002` (Teller Till Cash) |
| `TRF_INT` | Internal transfer between customer accounts | Sender Customer Account (Liability) | Recipient Customer Account (Liability) |
| `TRF_EXT_DR` | Outward inter-bank transfer initiated | Sender Customer Account (Liability) | Asset GL `102002` (Clearing House Settlement) |
| `TRF_EXT_CR` | Inward inter-bank transfer received | Asset GL `102002` (Clearing House Settlement) | Recipient Customer Account (Liability) |
| `CHEQUE_DEP` | Cheque deposited at counter | Asset GL `103001` (Cheques in Transit) | Customer Account (with Amount Hold placed) |
| `CHEQUE_CLR` | Inward cheque presented and cleared | Paying Customer Account (Liability) | Asset GL `103001` (Cheques in Transit) |
| `INT_ACCRUAL` | Daily interest accrued on savings | Expense GL `501001` (Savings Interest Expense) | Liability GL `202001` (Accrued Interest Payable) |
| `INT_CAPITALIZE`| Periodic interest paid to customer | Liability GL `202001` (Accrued Interest Payable) | Customer Account / Liability GL `201001` (Savings Control) |
| `TAX_TDS` | Statutory withholding tax deducted | Customer Account (Liability) | Liability GL `203001` (TDS Tax Payable) |
| `FEE_MAINT` | Monthly ledger maintenance fee | Customer Account (Liability) | Revenue GL `402001` (Fee Income) |
| `FD_BOOK` | Fixed deposit booked from savings | Savings Customer Account (Liability) | Fixed Deposit Principal GL `201003` |
| `FD_MAT_PAYOUT` | Fixed deposit matured and paid out | Fixed Deposit Principal GL `201003` | Savings Customer Account (Liability) |
| `REVERSAL` | Correction of previous erroneous journal | Swaps original Debit and Credit legs exactly | Swaps original Debit and Credit legs exactly |

---

### 4. Interest Engine Algorithms: Daily Balance Method & Day-Count Conventions

Interest accrues daily on qualifying balances during the End-of-Day batch cycle.

#### 4.1 Day-Count Conventions
Let $B$ be the qualifying balance on date $t$, $R$ be the annual interest rate (as a decimal, e.g., $0.04$ for $4\%$), and $D$ be the day-count factor:

1. **Actual/365**:
   $$I_{daily} = B \times \frac{R}{365}$$
2. **Actual/360**:
   $$I_{daily} = B \times \frac{R}{360}$$
3. **30/360 (Bond Basis)**:
   Assumes 30 days in every calendar month and 360 days in a year:
   $$I_{daily} = B \times \frac{R}{360}$$

#### 4.2 Tiered Interest Slabs (Progressive vs Non-Progressive)
- **Progressive (Marginal Tiering)**: Different portions of the balance earn different rates.
  For slabs $[0, S_1]$ at $R_1$, $(S_1, S_2]$ at $R_2$, and $(S_2, \infty)$ at $R_3$:
  $$\text{If } B > S_2: \quad I_{daily} = \frac{S_1 \times R_1 + (S_2 - S_1) \times R_2 + (B - S_2) \times R_3}{\text{DaysInYear}}$$
- **Non-Progressive (Whole-Balance Tiering)**: The entire balance earns the rate of the tier into which the balance falls.

#### 4.3 Interest Capitalization and Tax Withholding (TDS)
At the end of the compounding period (e.g., month-end or quarter-end):
1. Sum all daily accrued interest: $I_{gross} = \sum_{t=1}^N I_{daily}(t)$.
2. If $I_{gross}$ exceeds statutory threshold (or per product rules), calculate withholding tax:
   $$TDS = \text{round}\left(I_{gross} \times \frac{TaxRate\%}{100}, \text{HALF\_UP}\right)$$
3. Net interest credited to customer:
   $$I_{net} = I_{gross} - TDS$$
4. Execute balanced postings:
   - Debit Liability GL `202001` (Accrued Interest Payable): $I_{gross}$
   - Credit Customer Account: $I_{net}$
   - Credit Liability GL `203001` (TDS Payable): $TDS$

---

### 5. Fixed & Recurring Deposit Mathematics

#### 5.1 Fixed Deposit Compound Interest
For a Fixed Deposit with principal $P$, annual rate $r$, compounding frequency $n$ times per year, and tenure $t$ years:
$$A_{maturity} = P \times \left(1 + \frac{r}{n}\right)^{n \times t}$$

#### 5.2 Premature Liquidation Penalty Formula
If an FD is liquidated prior to its contractual maturity date:
1. Determine elapsed tenure $t_{elapsed}$.
2. Look up applicable base rate for elapsed tenure $r_{base}(t_{elapsed})$.
3. Deduct contractual penalty rate $r_{penalty}$ (e.g., $1.00\%$):
   $$r_{effective} = \max(0, r_{base}(t_{elapsed}) - r_{penalty})$$
4. Recompute interest earned:
   $$I_{penalty} = P \times \left(1 + \frac{r_{effective}}{n}\right)^{n \times t_{elapsed}} - P$$
5. Net payout to customer:
   $$\text{Payout} = P + I_{penalty}$$
6. Adjust previously accrued interest on the General Ledger by reversing excess accrued payable.

#### 5.3 Recurring Deposit (RD) Monthly Installment Formula
For an RD with monthly instalment $M$, annual interest rate $r$, compounded quarterly, and tenure of $n$ months:
$$A_{maturity} = \sum_{k=1}^n M \times \left(1 + \frac{r}{4}\right)^{\frac{4 \times (n - k + 1)}{12}}$$

Missed instalment fee: If an instalment is unpaid beyond the grace period (5 days), a fixed penalty fee of $\$5.00$ (500 minor units) is debited.

---

### 6. End-of-Day (EOD) 12-Step Execution Pipeline

The EOD engine advances the bank's business date through a strict, sequenced, restartable pipeline:

```mermaid
stateDiagram-v2
    [*] --> STEP_01 : Operator Initiates EOD
    STEP_01 : Step 1 - Validate All Tills Balanced & Closed
    STEP_01 --> STEP_02 : Pass
    STEP_02 : Step 2 - Process Due Standing Instructions
    STEP_02 --> STEP_03 : Pass
    STEP_03 : Step 3 - Compute Daily Interest Accruals
    STEP_03 --> STEP_04 : Pass
    STEP_04 : Step 4 - Post Accrual Journals to General Ledger
    STEP_04 --> STEP_05 : Pass
    STEP_05 : Step 5 - Process Term Deposit Maturities & Rollovers
    STEP_05 --> STEP_06 : Pass
    STEP_06 : Step 6 - Mark Accounts Dormant (Inactivity > 730d)
    STEP_06 --> STEP_07 : Pass
    STEP_07 : Step 7 - Assess Maintenance Charges & TDS Withholding
    STEP_07 --> STEP_08 : Pass
    STEP_08 : Step 8 - Snapshot Daily Account Balances
    STEP_08 --> STEP_09 : Pass
    STEP_09 : Step 9 - Close General Ledger for Business Date T
    STEP_09 --> STEP_10 : Pass
    STEP_10 : Step 10 - Execute Subledger vs GL Reconciliation
    STEP_10 --> STEP_11 : Pass
    STEP_11 : Step 11 - Generate Regulatory & Management Reports
    STEP_11 --> STEP_12 : Pass
    STEP_12 : Step 12 - Day Roll (Advance Business Date T -> T+1)
    STEP_12 --> [*] : System in BOD for Date T+1
```

#### Restartability Guarantee:
Each step tracks state in `eod_step_execution`. If Step 5 fails due to a data error, the operator corrects the underlying issue and triggers `/api/v1/batch/eod/steps/5/retry`. Steps 1 through 4 remain recorded as `COMPLETED` and are never re-executed, preventing duplicate interest accruals or double postings.

---

### 7. AML & Fraud Compliance Detection Rules

1. **Currency Transaction Report (CTR) Rule**:
   - Trigger: Single or aggregated cash deposit/withdrawal $\ge \$10,000.00$ ($1,000,000$ minor units) within business date $T$.
   - Action: Auto-generate `ctr_record` for regulatory filing.
2. **Structuring / Smurfing Rule**:
   - Trigger: Two or more cash transactions between $\$8,000.00$ and $\$9,999.00$ ($800,000$ to $999,900$ minor units) conducted by the same customer within a sliding 72-hour window.
   - Action: Generate `aml_alert` with severity `HIGH` and alert type `STRUCTURING_PATTERN`.
3. **Velocity Rule**:
   - Trigger: More than 5 outward fund transfers exceeding $\$1,000.00$ from an account within a 1-hour window.
   - Action: Temporary hold on subsequent transfers pending OTP step-up or compliance clearance.
4. **Sanctions / PEP Screening Rule**:
   - Trigger: Customer name Levenshtein similarity distance $\ge 85\%$ against blocked persons database.
   - Action: Flag CIF as `kyc_status = 'PENDING'` and create compliance case.

---

### 8. 40+ Concrete Worked Mathematical Examples

The following 40+ examples provide exact numbers, minor units, balance transitions, and journal entries across the system:

#### Example 1: Standard Cash Deposit at Counter
- **Actor**: Priya (Teller) | **Till**: `TILL-01` (Balance: $\$5,000.00$)
- **Account**: `001-SAV-000101-1` (Ledger: $\$1,000.00$, Available: $\$1,000.00$)
- **Action**: Cash deposit of $\$500.00$ ($50,000$ minor units)
- **Journal Entry**:
  - `DR Asset GL 101002 (Till Cash)`: $\$500.00$ ($50,000$)
  - `CR Liability GL 201001 (Savings Control)`: $\$500.00$ ($50,000$)
- **Post-State**: Till: $\$5,500.00$; Account Ledger: $\$1,500.00$; Available: $\$1,500.00$.

#### Example 2: Cash Withdrawal with Minimum Balance Restriction
- **Account**: `001-SAV-000102-2` (Ledger: $\$120.00$, MinBalance: $\$50.00$, Overdraft: $\$0$)
- **Available Balance**: $\$120.00 - \$50.00 = \$70.00$ ($7,000$ minor units)
- **Action**: Customer requests $\$80.00$ cash withdrawal.
- **Result**: Rejected with `ERR_INSUFFICIENT_FUNDS` (Available balance $\$70.00 < \$80.00$).

#### Example 3: Cash Withdrawal within Available Balance
- **Account**: Same account `001-SAV-000102-2`
- **Action**: Customer requests $\$60.00$ ($6,000$ minor units) cash withdrawal.
- **Journal Entry**:
  - `DR Liability GL 201001 (Savings Control)`: $\$60.00$ ($6,000$)
  - `CR Asset GL 101002 (Till Cash)`: $\$60.00$ ($6,000$)
- **Post-State**: Account Ledger: $\$60.00$; Available: $\$10.00$.

#### Example 4: Till Replenishment from Central Vault
- **Vault**: `101001` (Balance: $\$250,000.00$) | **Till**: `101002` (Balance: $\$2,000.00$)
- **Action**: Branch Manager transfers $\$15,000.00$ ($1,500,000$ minor units) to Till.
- **Journal Entry**:
  - `DR Asset GL 101002 (Till Cash)`: $\$15,000.00$
  - `CR Asset GL 101001 (Vault Cash)`: $\$15,000.00$
- **Post-State**: Vault: $\$235,000.00$; Till: $\$17,000.00$.

#### Example 5: Till Return of Excess Cash to Vault
- **Till**: `101002` (Balance: $\$45,000.00$) | **Vault**: `101001` (Balance: $\$235,000.00$)
- **Action**: End-of-shift cash return of $\$35,000.00$ to Vault.
- **Journal Entry**:
  - `DR Asset GL 101001 (Vault Cash)`: $\$35,000.00$
  - `CR Asset GL 101002 (Till Cash)`: $\$35,000.00$
- **Post-State**: Till: $\$10,000.00$; Vault: $\$270,000.00$.

#### Example 6: Internal Account-to-Account Transfer
- **Sender**: `001-SAV-000103-3` (Ledger: $\$2,500.00$, Available: $\$2,500.00$)
- **Recipient**: `001-SAV-000104-4` (Ledger: $\$400.00$, Available: $\$400.00$)
- **Action**: Transfer $\$350.00$ ($35,000$ minor units)
- **Journal Entry**:
  - `DR Liability GL 201001 (Sender Account)`: $\$350.00$
  - `CR Liability GL 201001 (Recipient Account)`: $\$350.00$
- **Post-State**: Sender: $\$2,150.00$; Recipient: $\$750.00$. Total GL Control: Unchanged.

#### Example 7: Current Account Overdraft Utilization
- **Account**: `001-CUR-000201-5` (Ledger: $\$300.00$, OverdraftLimit: $\$1,000.00$, MinBalance: $\$0$)
- **Available Balance**: $\$300.00 + \$1,000.00 = \$1,300.00$
- **Action**: Transfer $\$900.00$ to supplier.
- **Journal Entry**:
  - `DR Liability/Asset GL 201002/104001 (Current Control)`: $\$900.00$
  - `CR Recipient / Clearing`: $\$900.00$
- **Post-State**: Ledger Balance: $-\$600.00$; Available: $\$400.00$.

#### Example 8: Overdraft Limit Breach Rejection
- **Account**: Same account `001-CUR-000201-5` (Ledger: $-\$600.00$, Available: $\$400.00$)
- **Action**: Attempted withdrawal of $\$450.00$.
- **Result**: Rejected with `ERR_INSUFFICIENT_FUNDS` (Available $\$400.00 < \$450.00$).

#### Example 9: Temporary Amount Hold Placement (Card Pre-Authorization)
- **Account**: `001-SAV-000105-6` (Ledger: $\$1,000.00$, Holds: $\$0$, Available: $\$1,000.00$)
- **Action**: Hotel pre-authorization hold of $\$250.00$ ($25,000$ minor units).
- **Post-State**: Ledger: $\$1,000.00$; Holds: $\$250.00$; Available: $\$750.00$. Zero GL movement.

#### Example 10: Hold Expiration without Settlement
- **Account**: Same account `001-SAV-000105-6`
- **Action**: Hold expires after 7 days without presentment.
- **Post-State**: Hold marked `EXPIRED`. Ledger: $\$1,000.00$; Holds: $\$0$; Available: $\$1,000.00$.

#### Example 11: Hold Settlement to Debit
- **Account**: Same account `001-SAV-000105-6` with active hold of $\$250.00$
- **Action**: Merchant presents settled charge of $\$250.00$.
- **Journal Entry**:
  - `DR Liability GL 201001 (Savings Control)`: $\$250.00$
  - `CR Asset GL 102002 (Clearing Settlement)`: $\$250.00$
- **Post-State**: Hold marked `SETTLED`. Ledger: $\$750.00$; Holds: $\$0$; Available: $\$750.00$.

#### Example 12: Collateral Lien Placement
- **Account**: `001-SAV-000106-7` (Ledger: $\$10,000.00$, Available: $\$10,000.00$)
- **Action**: Court lien placed for $\$3,000.00$ pending litigation.
- **Post-State**: Ledger: $\$10,000.00$; Liens: $\$3,000.00$; Available: $\$7,000.00$.

#### Example 13: Lien Lifting
- **Account**: Same account `001-SAV-000106-7`
- **Action**: Court order dismissed; compliance lifts lien.
- **Post-State**: Lien status `LIFTED`. Ledger: $\$10,000.00$; Liens: $\$0$; Available: $\$10,000.00$.

#### Example 14: Daily Interest Accrual (Actual/365 Day-Count)
- **Account**: `001-SAV-000107-8` (Balance: $\$36,500.00 = 3,650,000$ minor units)
- **Product**: 4.00% annual interest rate, Actual/365.
- **Calculation**:
  $$I_{daily} = 3,650,000 \times \frac{0.0400}{365} = 400 \text{ minor units } (\$4.00)$$
- **Journal Entry (EOD Step 4)**:
  - `DR Expense GL 501001 (Savings Interest Expense)`: $\$4.00$ (400)
  - `CR Liability GL 202001 (Accrued Interest Payable)`: $\$4.00$ (400)
- **Post-State**: Account Accrued Interest Payable: $+\$4.00$. Ledger balance unchanged.

#### Example 15: Progressive Interest Slab Daily Calculation
- **Account**: Balance: $\$60,000.00$ ($6,000,000$ minor units)
- **Slabs**: Tier 1: $[0, \$10,000]$ at $3.00\%$; Tier 2: $(\$10,000, \$50,000]$ at $4.00\%$; Tier 3: $>\$50,000$ at $5.00\%$.
- **Calculation (Annualized)**:
  - Tier 1: $\$10,000 \times 0.03 = \$300.00$
  - Tier 2: $\$40,000 \times 0.04 = \$1,600.00$
  - Tier 3: $\$10,000 \times 0.05 = \$500.00$
  - Total Annual: $\$2,400.00$ ($240,000$ minor units)
  - Daily (Actual/365): $240,000 / 365 = 657.534 \implies 658$ minor units ($\$6.58$).

#### Example 16: Monthly Interest Capitalization with TDS Withholding
- **Account**: Accumulated accrued interest for the month: $\$120.00$ ($12,000$ minor units).
- **Product**: TDS rate $10.00\%$.
- **Calculation**:
  - $TDS = 12,000 \times 0.10 = 1,200 \text{ minor units } (\$12.00)$
  - $I_{net} = 12,000 - 1,200 = 10,800 \text{ minor units } (\$108.00)$
- **Journal Entry**:
  - `DR Liability GL 202001 (Accrued Interest Payable)`: $\$120.00$ ($12,000$)
  - `CR Customer Account / GL 201001`: $\$108.00$ ($10,800$)
  - `CR Liability GL 203001 (TDS Tax Payable)`: $\$12.00$ ($1,200$)
- **Post-State**: Customer Ledger: $+\$108.00$; Accrued Interest reset to $\$0$.

#### Example 17: Fixed Deposit Booking
- **Customer Savings**: Balance: $\$15,000.00$
- **Action**: Book 1-year Fixed Deposit of $\$10,000.00$ at $6.00\%$ annual interest.
- **Journal Entry**:
  - `DR Liability GL 201001 (Savings Account)`: $\$10,000.00$
  - `CR Liability GL 201003 (Fixed Deposit Principal Control)`: $\$10,000.00$
- **Post-State**: Savings Ledger: $\$5,000.00$; FD Account Principal: $\$10,000.00$.

#### Example 18: Fixed Deposit Maturity with Cumulative Compounding
- **FD Details**: Principal: $\$10,000.00$, 1 year, $6.00\%$ compounded quarterly.
- **Maturity Calculation**:
  $$A = 10,000 \times \left(1 + \frac{0.06}{4}\right)^4 = 10,000 \times (1.015)^4 = \$10,613.64$$
  Total interest earned: $\$613.64$.
- **Action (Auto-Renew Principal, Payout Interest)**:
  - Principal $\$10,000.00$ rolls over for another year.
  - Net Interest $\$613.64$ credited to customer savings account.

#### Example 19: Fixed Deposit Premature Closure with Penalty
- **FD Details**: Principal: $\$10,000.00$, contracted 1 year at $6.00\%$. Liquidated at 6 months.
- **Rules**: 6-month base rate is $4.50\%$. Penalty deduction is $1.00\%$.
- **Effective Rate**: $4.50\% - 1.00\% = 3.50\%$.
- **Interest Earned**: $\$10,000 \times 0.035 \times 0.5 = \$175.00$.
- **Action**: Payout to savings: $\$10,175.00$.
- **Journal Entry**:
  - `DR Liability GL 201003 (FD Principal)`: $\$10,000.00$
  - `DR Liability GL 202002 (Accrued Interest FD)`: $\$175.00$
  - `CR Liability GL 201001 (Savings Account)`: $\$10,175.00$

#### Example 20: Recurring Deposit Monthly Instalment Execution
- **Funding Account**: Ledger: $\$2,000.00$ | **RD Account**: Total Paid: $\$600.00$
- **Action**: Scheduled monthly instalment of $\$200.00$.
- **Journal Entry**:
  - `DR Liability GL 201001 (Savings Account)`: $\$200.00$
  - `CR Liability GL 201004 (RD Principal Control)`: $\$200.00$
- **Post-State**: Savings: $\$1,800.00$; RD Principal: $\$800.00$; Schedule marked `PAID`.

#### Example 21: Recurring Deposit Missed Instalment Penalty
- **Funding Account**: Balance: $\$10.00$ (Insufficient for $\$200.00$ RD instalment)
- **Action**: Grace period expires. EOD assesses $\$5.00$ penalty.
- **Journal Entry**:
  - `DR Liability GL 201001 (Savings Account)`: $\$5.00$
  - `CR Revenue GL 402001 (Fee Income)`: $\$5.00$
- **Post-State**: RD marked 1 missed instalment; penalty recorded.

#### Example 22: Monthly Account Maintenance Fee Assessment
- **Account**: Ledger: $\$500.00$ | **Product**: Monthly maintenance fee $\$5.00$ ($500$ minor units).
- **Journal Entry**:
  - `DR Liability GL 201001 (Savings Account)`: $\$5.00$
  - `CR Revenue GL 402001 (Maintenance Fee Income)`: $\$5.00$
- **Post-State**: Account Ledger: $\$495.00$.

#### Example 23: Fee Waiver Approval Workflow
- **Action**: Customer appeals $\$15.00$ wire transfer fee. CSR submits waiver request.
- **Checker**: Branch Manager approves waiver.
- **Journal Entry (Compensating Fee Waiver)**:
  - `DR Revenue GL 402002 (Fee Income - Contra)`: $\$15.00$
  - `CR Liability GL 201001 (Customer Account)`: $\$15.00$
- **Post-State**: Customer refunded $\$15.00$.

#### Example 24: Standing Instruction Automatic Execution
- **SI Mandate**: Transfer $\$150.00$ on 1st of month from Acc A to Acc B.
- **Action**: EOD Step 2 encounters due date.
- **Journal Entry**:
  - `DR Liability GL 201001 (Acc A)`: $\$150.00$
  - `CR Liability GL 201001 (Acc B)`: $\$150.00$
- **Log**: `si_execution_log` records status `SUCCESS`. Next date advanced by 1 month.

#### Example 25: Standing Instruction Insufficient Funds Handling
- **SI Mandate**: Transfer $\$500.00$. Sender Available Balance: $\$120.00$.
- **Action**: SI execution attempts debit; detects insufficient funds.
- **Result**: Debit aborted; `consecutive_failures` incremented to 1; status remains `ACTIVE`.

#### Example 26: Inward Cheque Clearing Presentment
- **Drawer Account**: `001-CUR-000301-1` (Ledger: $\$5,000.00$)
- **Action**: Clearing house presents cheque leaf `#1004` for $\$1,200.00$.
- **Validation**: Cheque leaf status is `UNUSED`, amount $\le$ Available Balance, no stop order.
- **Journal Entry**:
  - `DR Liability GL 201002 (Drawer Current Account)`: $\$1,200.00$
  - `CR Asset GL 102002 (Clearing House Settlement Nostro)`: $\$1,200.00$
- **Post-State**: Cheque leaf `#1004` marked `CLEARED`.

#### Example 27: Inward Cheque Return (Bounce for Insufficient Funds)
- **Drawer Account**: Available Balance: $\$400.00$ | **Cheque Leaf**: Amount: $\$1,500.00$.
- **Action**: Cheque dishonored. Returned with code `RETURN_NSF`.
- **Fee Assessment**: $\$35.00$ cheque bounce penalty charged to customer.
- **Journal Entry**:
  - `DR Liability GL 201002 (Customer Account)`: $\$35.00$
  - `CR Revenue GL 402003 (Cheque Bounce Fee Income)`: $\$35.00$
- **Post-State**: Cheque leaf marked `BOUNCED`.

#### Example 28: Stop-Payment Order Placement on Cheque Leaf
- **Account**: `001-CUR-000302-2` | **Cheque Leaf**: `#1055`
- **Action**: Customer reports lost cheque; submits stop-payment.
- **Post-State**: Cheque leaf `#1055` status transitioned to `STOPPED`.

#### Example 29: Stop-Payment Order Intercepts Presentment
- **Action**: Cheque leaf `#1055` presented at clearing house.
- **Result**: Rejected with `ERR_CHEQUE_STOPPED`. Zero funds debited.

#### Example 30: Currency Transaction Report (CTR) Trigger
- **Action**: Customer deposits $\$12,500.00$ ($1,250,000$ minor units) cash at teller.
- **Rule Check**: $\$12,500.00 \ge \$10,000.00$ statutory threshold.
- **Compliance Result**: Transaction allowed; `ctr_record` automatically inserted with status `GENERATED`.

#### Example 31: AML Structuring (Smurfing) Detection
- **Day 1 (10:00)**: Customer deposits $\$9,500.00$ cash.
- **Day 2 (14:30)**: Same customer deposits $\$9,000.00$ cash (within 72 hours).
- **Rule Check**: 2 deposits between $\$8,000$ and $\$9,999$ within 72 hours.
- **Compliance Result**: Auto-generates `aml_alert` with type `STRUCTURING_PATTERN` and severity `HIGH`.

#### Example 32: Sanctions Fuzzy Match Flagging
- **CIF Creation**: Applicant name: "Viktor Ivanov Bout".
- **Sanctions Match**: Similarity score $92\%$ against OFAC blocked entity "Viktor Bout".
- **Result**: CIF created with `kyc_status = 'PENDING'`; compliance case created.

#### Example 33: Dormancy Marking in EOD Step 6
- **Account**: Last transaction date: `2024-10-23` | **Current EOD Date**: `2026-10-24` ($731$ days).
- **Action**: EOD Step 6 identifies inactivity $> 730$ days.
- **Post-State**: Account status transitioned from `ACTIVE` to `DORMANT`. Automated debits restricted.

#### Example 34: Dormancy Reactivation
- **Dormant Account**: Customer visits branch with updated passport and utility bill.
- **Action**: CSR verifies KYC; Manager approves reactivation.
- **Post-State**: Account status restored to `ACTIVE`.

#### Example 35: Reversal of Erroneous Teller Deposit
- **Original Event**: Teller deposited $\$500.00$ to wrong account `Acc-A` instead of `Acc-B`.
- **Original Journal (`JE-101`)**:
  - `DR Asset GL 101002 (Till Cash)`: $\$500.00$
  - `CR Liability GL 201001 (Acc-A)`: $\$500.00$
- **Action**: Manager authorizes reversal.
- **Reversal Journal (`JE-102`)**:
  - `DR Liability GL 201001 (Acc-A)`: $\$500.00$
  - `CR Asset GL 101002 (Till Cash)`: $\$500.00$
- **Post-State**: `JE-101` marked `is_reversed = TRUE`, `reversed_by_entry_id = JE-102`. Zero edit to original rows.

#### Example 36: Idempotent Request Replay
- **Client**: Submits `POST /api/v1/teller/transactions/deposit` with `Idempotency-Key: a5f2...`
- **Network Glitch**: Response lost; client retries identical HTTP request 3 seconds later.
- **Server**: Looks up `idempotency_record`; detects matching key and payload hash; returns cached 201 response.
- **Post-State**: Exactly ONE deposit posted. Zero duplicate money credited.

#### Example 37: Concurrent Multi-Threaded Transfers (Deadlock Freedom)
- **Thread 1**: Transfers $\$100.00$ from `Account 105` to `Account 102`.
- **Thread 2**: Transfers $\$50.00$ from `Account 102` to `Account 105`.
- **Lock Ordering Algorithm**:
  - Thread 1 locks: `min(105, 102) = 102`, then `105`.
  - Thread 2 locks: `min(102, 105) = 102`, then `105`.
- **Result**: Thread 2 blocks on Account 102 until Thread 1 commits. Zero circular wait. Zero deadlock.

#### Example 38: Subledger-to-GL Reconciliation (Balanced State)
- **Subledger Sum**: 1,200 Savings Accounts sum to $\$5,420,500.00$.
- **GL Control Balance**: Liability GL `201001` equals $-\$5,420,500.00$ (Credit).
- **Variance**: $\$5,420,500.00 - \$5,420,500.00 = \$0.00$.
- **Result**: EOD Step 10 logs status `BALANCED`.

#### Example 39: Subledger-to-GL Reconciliation (Discrepancy Detected)
- **Simulated Glitch**: Direct unauthorized SQL edit altered one account by $\$100.00$.
- **Reconciliation Engine**: Calculates subledger $\$5,420,600.00$ vs GL $\$5,420,500.00$.
- **Action**: Status set to `VARIANCE_DETECTED`; inserts record into `recon_discrepancy`; halts day-roll.

#### Example 40: End-of-Day Day Roll Advancement
- **Business Date**: `2026-10-24` | **System Status**: `OPEN`.
- **Pipeline Execution**: Steps 1 through 11 complete with status `COMPLETED`.
- **Step 12 Execution**:
  - Updates `system_business_date` table:
    - `previous_business_date = '2026-10-24'`
    - `current_business_date = '2026-10-25'`
    - `system_status = 'OPEN'`
- **Post-State**: System opens for business date `2026-10-25`.

#### Example 41: Multi-Currency Journal with Fixed FX Rate Conversion
- **Customer Account**: Account `001-SAV-000108-9` in USD (Ledger: $\$10,000.00 = 1,000,000$ minor units).
- **Incoming Remittance**: EUR 500.00 (50,000 minor units).
- **FX Rate Table**: EUR/USD = 1.0850.
- **Conversion Math**:
  $$\text{USD Amount} = \text{round}(50,000 \times 1.0850, \text{HALF\_UP}) = 54,250 \text{ minor units } (\$542.50)$$
- **Journal Entry**:
  - `DR Asset GL 102002 (Clearing House Settlement - EUR Nostro)`: EUR 500.00 (50,000)
  - `CR Liability GL 201001 (Savings Control - USD)`: USD 542.50 (54,250)
- **Post-State**: Customer USD account ledger increases by $\$542.50$ to $\$10,542.50$.

#### Example 42: Cheque Book Issuance Fee Deduction
- **Customer Account**: `001-CUR-000202-6` (Ledger: $\$4,200.00 = 420,000$ minor units).
- **Action**: CSR issues a 50-leaf cheque book. Product fee schedule charges $\$15.00$ ($1,500$ minor units).
- **Validation**: Available balance $\$4,200.00 \ge \$15.00$.
- **Journal Entry**:
  - `DR Liability GL 201002 (Customer Current Account)`: $\$15.00$ ($1,500$)
  - `CR Revenue GL 402003 (Cheque Book Service Fee Income)`: $\$15.00$ ($1,500$)
- **Post-State**: Customer Ledger: $\$4,185.00$; 50 leaves created in `cheque_leaf` table with status `UNUSED`.

#### Example 43: Term Deposit Collateral Lien for Loan/Overdraft Facility
- **Fixed Deposit**: `FD-401` with Principal $\$20,000.00$ ($2,000,000$ minor units).
- **Action**: Customer applies for an overdraft facility against FD. Bank sets a loan lien of $\$15,000.00$ ($1,500,000$ minor units) on the deposit account.
- **Post-State**: `lien` record created with status `ACTIVE`. Customer's current account overdraft limit approved at $\$15,000.00$. If customer attempts premature closure of `FD-401`, system rejects liquidation because active lien $\$15,000.00 > \$0$.

#### Example 44: Automated Standing Instruction with Fee Waiver
- **Standing Instruction**: Monthly rent payment of $\$1,200.00$ plus $\$2.00$ wire fee from Account A to Landlord Account B.
- **Fee Waiver**: Branch Manager approved fee waiver for wire fees for this high-net-worth customer.
- **Execution Math**: EOD Step 2 evaluates SI. Base transfer executes; fee waiver check detects active waiver.
- **Journal Entry (Transfer)**:
  - `DR Liability GL 201001 (Account A)`: $\$1,200.00$
  - `CR Liability GL 201001 (Account B)`: $\$1,200.00$
- **Fee Assessment**: $\$2.00$ fee waived. Zero fee charged. Status logged as `SUCCESS`.

#### Example 45: EOD Batch Step Failure and Idempotent Recovery
- **Scenario**: During EOD execution for business date `2026-10-24`, Step 5 (Term Deposit Maturities) fails due to a locked record.
- **Initial Execution State**: Steps 1-4 logged as `COMPLETED`. Step 5 logged as `FAILED`. Steps 6-12 remain `PENDING`.
- **System State**: Business date remains `2026-10-24`. System status remains `EOD_PROCESSING`.
- **Operator Action**: Operator releases conflicting lock and triggers `POST /api/v1/batch/eod/steps/5/retry`.
- **Recovery Execution**:
  - Step 5 resumes and completes successfully (`COMPLETED`).
  - Steps 1-4 are NOT re-executed (preventing double interest accruals).
  - Pipeline continues sequentially to Steps 6 through 12.
- **Final State**: All 12 steps `COMPLETED`. Day roll executes. System status restored to `OPEN` for `2026-10-25`.
