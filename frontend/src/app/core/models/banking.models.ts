export interface ApiResponse<T> {
  success: boolean;
  message?: string;
  data: T;
  timestamp: string;
}

export interface UserSession {
  userId: number;
  username: string;
  role:
    | 'ROLE_TELLER'
    | 'ROLE_CHECKER'
    | 'ROLE_OPERATIONS'
    | 'ROLE_FINANCE'
    | 'ROLE_AUDITOR'
    | 'ROLE_COMPLIANCE'
    | 'ROLE_CUSTOMER'
    | 'ROLE_ADMIN';
  branchId?: number;
  customerNumber?: string;
}

export interface CustomerDetails {
  id: number;
  cifNumber: string;
  customerType: 'INDIVIDUAL' | 'CORPORATE';
  firstName?: string;
  lastName?: string;
  businessLegalName?: string;
  kycStatus: 'PENDING' | 'VERIFIED' | 'REJECTED';
  email: string;
  phoneNumber: string;
  addressLine1: string;
  accounts?: AccountDetails[];
}

export interface AccountDetails {
  id: number;
  accountNumber: string;
  customerId: number;
  productCode: string;
  productName: string;
  currency: string;
  accountStatus: 'DRAFT' | 'ACTIVE' | 'DORMANT' | 'FROZEN' | 'CLOSED';
  ledgerBalance: number; // Minor currency units (e.g. cents)
  availableBalance?: number;
  overdraftLimit: number;
  lastTransactionDate?: string;
}

export interface TillDetails {
  id: number;
  branchId: number;
  tillCode: string;
  glAccountNumber: string;
  currentBalance: number; // minor units
  currency: string;
  assignedUserId?: number;
  open: boolean;
  openedAt?: string;
}

export interface EodStepStatus {
  stepSequence: number;
  stepName: string;
  description: string;
  status: 'PENDING' | 'RUNNING' | 'COMPLETED' | 'FAILED' | 'SKIPPED';
  recordsProcessed?: number;
  errorMessage?: string;
  startedAt?: string;
  completedAt?: string;
}

export interface EodStatusResponse {
  batchRunId?: number;
  businessDate: string;
  status: 'NOT_STARTED' | 'IN_PROGRESS' | 'COMPLETED' | 'FAILED';
  startedAt?: string;
  completedAt?: string;
  steps: EodStepStatus[];
}

export interface GlAccountDetails {
  id: number;
  glCode: string;
  accountName: string;
  category: 'ASSET' | 'LIABILITY' | 'EQUITY' | 'REVENUE' | 'EXPENSE';
  normalBalance: 'DEBIT' | 'CREDIT';
  parentGlCode?: string;
  controlAccount: boolean;
  active: boolean;
}

export interface GlLineItem {
  glCode: string;
  glName: string;
  category: 'ASSET' | 'LIABILITY' | 'EQUITY' | 'REVENUE' | 'EXPENSE';
  debitBalance: number;
  creditBalance: number;
}

export interface TrialBalanceReport {
  asOfDate: string;
  lineItems: GlLineItem[];
  totalDebit: number;
  totalCredit: number;
  isBalanced: boolean;
}

export interface BalanceSheetSection {
  sectionName: string;
  lineItems: GlLineItem[];
  totalMinorUnits: number;
}

export interface BalanceSheetReport {
  asOfDate: string;
  assets: BalanceSheetSection;
  liabilities: BalanceSheetSection;
  equity: BalanceSheetSection;
  totalAssets: number;
  totalLiabilities: number;
  totalEquity: number;
  retainedEarnings: number;
  isBalanced: boolean;
}

export interface ProfitAndLossReport {
  fromDate: string;
  toDate: string;
  revenues: GlLineItem[];
  expenses: GlLineItem[];
  totalRevenue: number;
  totalExpense: number;
  netIncome: number;
}

export interface ReconciliationRun {
  id: number;
  runReference: string;
  reconType: 'SUBLEDGER_TO_GL' | 'CASH_TILL_TO_GL' | 'CLEARING_HOUSE';
  businessDate: string;
  subledgerTotal: number;
  glBalanceTotal: number;
  discrepancyAmount: number;
  status: 'BALANCED' | 'VARIANCE_DETECTED';
  reconciledAt: string;
}

export interface ReconDiscrepancy {
  id: number;
  accountNumber: string;
  glCode: string;
  varianceAmount: number;
  notes: string;
  resolved: boolean;
}

export interface AmlAlert {
  id: number;
  alertReference: string;
  alertType: 'CTR_THRESHOLD' | 'STRUCTURING_SUSPECT' | 'SANCTIONS_MATCH' | 'HIGH_VELOCITY';
  severity: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
  status: 'OPEN' | 'INVESTIGATING' | 'ESCALATED' | 'CLOSED_FALSE_POSITIVE';
  description: string;
  detectedAt: string;
}

export interface DevNotification {
  id: number;
  recipient: string;
  channel: 'SMS' | 'EMAIL' | 'PUSH';
  subject: string;
  messageBody: string;
  status: 'PENDING' | 'SENT' | 'FAILED';
  sentAt?: string;
}

export interface StandingInstruction {
  id: number;
  instructionReference: string;
  sourceAccountId: number;
  sourceAccountNumber?: string;
  destinationAccountId: number;
  destinationAccountNumber?: string;
  amount: number;
  frequency: 'DAILY' | 'WEEKLY' | 'MONTHLY';
  nextRunDate: string;
  status: 'ACTIVE' | 'PAUSED' | 'CANCELLED';
}
