import { Injectable, signal } from '@angular/core';
import {
  EodStatusResponse,
  GlAccountDetails,
  TrialBalanceReport,
  BalanceSheetReport,
  ProfitAndLossReport,
  ReconciliationRun,
  ReconDiscrepancy,
  AmlAlert,
} from '../core/models/banking.models';

@Injectable({
  providedIn: 'root',
})
export class AdminService {
  // Business Date State
  readonly businessDate = signal<string>('2026-10-24');

  // EOD 12-Step Batch Pipeline State
  readonly eodStatus = signal<EodStatusResponse>({
    batchRunId: 101,
    businessDate: '2026-10-24',
    status: 'IN_PROGRESS',
    startedAt: '2026-10-24T22:00:00Z',
    steps: [
      {
        stepSequence: 1,
        stepName: 'VALIDATE_SYSTEM_PRECONDITIONS',
        description: 'Validate Vault & Cash Desks Closed',
        status: 'COMPLETED',
        recordsProcessed: 4,
      },
      {
        stepSequence: 2,
        stepName: 'PROCESS_STANDING_INSTRUCTIONS',
        description: 'Execute Due Standing Instructions',
        status: 'COMPLETED',
        recordsProcessed: 12,
      },
      {
        stepSequence: 3,
        stepName: 'COMPUTE_DAILY_INTEREST_ACCRUALS',
        description: 'Accrue Daily Interest Across Active Accounts',
        status: 'COMPLETED',
        recordsProcessed: 1420,
      },
      {
        stepSequence: 4,
        stepName: 'CAPITALIZE_MONTHLY_INTEREST',
        description: 'Capitalize Monthly Compounded Interest & TDS',
        status: 'COMPLETED',
        recordsProcessed: 0,
      },
      {
        stepSequence: 5,
        stepName: 'PROCESS_TERM_DEPOSIT_MATURITIES',
        description: 'Process Term Deposit Maturities & Rollovers',
        status: 'COMPLETED',
        recordsProcessed: 3,
      },
      {
        stepSequence: 6,
        stepName: 'SWEEP_DORMANT_ACCOUNTS',
        description: 'Mark Accounts Dormant (Inactivity > 730d)',
        status: 'COMPLETED',
        recordsProcessed: 2,
      },
      {
        stepSequence: 7,
        stepName: 'ASSESS_CHARGES_AND_TAX',
        description: 'Assess Maintenance Charges & TDS Withholding',
        status: 'COMPLETED',
        recordsProcessed: 85,
      },
      {
        stepSequence: 8,
        stepName: 'SNAPSHOT_ACCOUNT_BALANCES',
        description: 'Snapshot Daily Account Balances',
        status: 'COMPLETED',
        recordsProcessed: 1420,
      },
      {
        stepSequence: 9,
        stepName: 'CLOSE_GENERAL_LEDGER',
        description: 'Close General Ledger for Business Date T',
        status: 'COMPLETED',
        recordsProcessed: 1,
      },
      {
        stepSequence: 10,
        stepName: 'RECONCILE_SUBLEDGER_GL',
        description: 'Execute Subledger vs GL Reconciliation',
        status: 'COMPLETED',
        recordsProcessed: 5,
      },
      {
        stepSequence: 11,
        stepName: 'GENERATE_REPORTS',
        description: 'Generate Regulatory & Management Reports',
        status: 'COMPLETED',
        recordsProcessed: 3,
      },
      {
        stepSequence: 12,
        stepName: 'DAY_ROLL',
        description: 'Day Roll (Advance Business Date T -> T+1)',
        status: 'PENDING',
        recordsProcessed: 0,
      },
    ],
  });

  // Chart of Accounts Seed Data
  readonly glAccounts = signal<GlAccountDetails[]>([
    {
      id: 1,
      glCode: '101001',
      accountName: 'Cash in Vault',
      category: 'ASSET',
      normalBalance: 'DEBIT',
      parentGlCode: '100000',
      controlAccount: false,
      active: true,
    },
    {
      id: 2,
      glCode: '101002',
      accountName: 'Cash in Hand Tills',
      category: 'ASSET',
      normalBalance: 'DEBIT',
      parentGlCode: '100000',
      controlAccount: false,
      active: true,
    },
    {
      id: 3,
      glCode: '102001',
      accountName: 'Central Bank Reserve Settlement',
      category: 'ASSET',
      normalBalance: 'DEBIT',
      parentGlCode: '100000',
      controlAccount: false,
      active: true,
    },
    {
      id: 4,
      glCode: '104001',
      accountName: 'Customer Overdraft Facilities',
      category: 'ASSET',
      normalBalance: 'DEBIT',
      parentGlCode: '100000',
      controlAccount: true,
      active: true,
    },
    {
      id: 5,
      glCode: '201001',
      accountName: 'Savings Deposit Control Account',
      category: 'LIABILITY',
      normalBalance: 'CREDIT',
      parentGlCode: '201000',
      controlAccount: true,
      active: true,
    },
    {
      id: 6,
      glCode: '201002',
      accountName: 'Current Deposit Control Account',
      category: 'LIABILITY',
      normalBalance: 'CREDIT',
      parentGlCode: '201000',
      controlAccount: true,
      active: true,
    },
    {
      id: 7,
      glCode: '201003',
      accountName: 'Fixed Deposit Control Account',
      category: 'LIABILITY',
      normalBalance: 'CREDIT',
      parentGlCode: '201000',
      controlAccount: true,
      active: true,
    },
    {
      id: 8,
      glCode: '202001',
      accountName: 'Accrued Interest Payable Savings',
      category: 'LIABILITY',
      normalBalance: 'CREDIT',
      parentGlCode: '200000',
      controlAccount: false,
      active: true,
    },
    {
      id: 9,
      glCode: '301001',
      accountName: 'Paid-in Share Capital',
      category: 'EQUITY',
      normalBalance: 'CREDIT',
      parentGlCode: '300000',
      controlAccount: false,
      active: true,
    },
    {
      id: 10,
      glCode: '401001',
      accountName: 'Account Maintenance & Service Fees',
      category: 'REVENUE',
      normalBalance: 'CREDIT',
      parentGlCode: '400000',
      controlAccount: false,
      active: true,
    },
    {
      id: 11,
      glCode: '501001',
      accountName: 'Interest Expense - Savings Deposits',
      category: 'EXPENSE',
      normalBalance: 'DEBIT',
      parentGlCode: '500000',
      controlAccount: false,
      active: true,
    },
  ]);

  // Reconciliation Runs & Discrepancies
  readonly reconciliationRuns = signal<ReconciliationRun[]>([
    {
      id: 1,
      runReference: 'REC-SUB-2026-10-24-001',
      reconType: 'SUBLEDGER_TO_GL',
      businessDate: '2026-10-24',
      subledgerTotal: 542050000, // $5,420,500.00
      glBalanceTotal: 542050000,
      discrepancyAmount: 0,
      status: 'BALANCED',
      reconciledAt: '2026-10-24T22:15:00Z',
    },
    {
      id: 2,
      runReference: 'REC-TILL-2026-10-24-002',
      reconType: 'CASH_TILL_TO_GL',
      businessDate: '2026-10-24',
      subledgerTotal: 12000000, // $120,000.00
      glBalanceTotal: 12000000,
      discrepancyAmount: 0,
      status: 'BALANCED',
      reconciledAt: '2026-10-24T22:20:00Z',
    },
  ]);

  readonly discrepancies = signal<ReconDiscrepancy[]>([]);

  // AML Alerts
  readonly amlAlerts = signal<AmlAlert[]>([
    {
      id: 1,
      alertReference: 'AML-CTR-20261024-001',
      alertType: 'CTR_THRESHOLD',
      severity: 'HIGH',
      status: 'OPEN',
      description:
        'Single Cash Deposit of $15,000.00 exceeds statutory BSA reporting threshold ($10,000.00). Automatic CTR filed.',
      detectedAt: '2026-10-24T11:30:00Z',
    },
    {
      id: 2,
      alertReference: 'AML-STR-20261024-002',
      alertType: 'STRUCTURING_SUSPECT',
      severity: 'CRITICAL',
      status: 'INVESTIGATING',
      description:
        'Customer executed 3 cash deposits ($9,500, $9,200, $9,800) within 72 hours aggregating to $28,500.00.',
      detectedAt: '2026-10-24T14:15:00Z',
    },
    {
      id: 3,
      alertReference: 'AML-SANC-20261024-003',
      alertType: 'SANCTIONS_MATCH',
      severity: 'CRITICAL',
      status: 'ESCALATED',
      description:
        'Customer name "Viktor Ivanov Bout" matched OFAC SDN Blocklist with 92% fuzzy similarity.',
      detectedAt: '2026-10-24T15:45:00Z',
    },
  ]);

  // EOD Pipeline Actions
  triggerEod(): void {
    const current = this.eodStatus();
    const updatedSteps = current.steps.map((s) => ({
      ...s,
      status: 'COMPLETED' as const,
      completedAt: new Date().toISOString(),
    }));

    this.eodStatus.set({
      ...current,
      status: 'COMPLETED',
      completedAt: new Date().toISOString(),
      steps: updatedSteps,
    });
  }

  retryStep(stepSeq: number): void {
    const current = this.eodStatus();
    const updatedSteps = current.steps.map((s) =>
      s.stepSequence === stepSeq
        ? { ...s, status: 'COMPLETED' as const, errorMessage: undefined }
        : s,
    );
    this.eodStatus.set({ ...current, steps: updatedSteps });
  }

  dayRoll(): void {
    const current = new Date(this.businessDate());
    current.setDate(current.getDate() + 1);
    const nextDate = current.toISOString().split('T')[0];
    this.businessDate.set(nextDate);

    // Reset steps for next business day
    const resetSteps = this.eodStatus().steps.map((s) => ({
      ...s,
      status: (s.stepSequence === 1 ? 'RUNNING' : 'PENDING') as any,
      recordsProcessed: 0,
      errorMessage: undefined,
      completedAt: undefined,
    }));

    this.eodStatus.set({
      batchRunId: (this.eodStatus().batchRunId || 100) + 1,
      businessDate: nextDate,
      status: 'IN_PROGRESS',
      startedAt: new Date().toISOString(),
      steps: resetSteps,
    });
  }

  // Financial Reports Generation
  getTrialBalance(): TrialBalanceReport {
    const lineItems = [
      {
        glCode: '101001',
        glName: 'Cash in Vault',
        category: 'ASSET' as const,
        debitBalance: 150000000,
        creditBalance: 0,
      },
      {
        glCode: '101002',
        glName: 'Cash in Hand Tills',
        category: 'ASSET' as const,
        debitBalance: 12000000,
        creditBalance: 0,
      },
      {
        glCode: '102001',
        glName: 'Central Bank Reserve Settlement',
        category: 'ASSET' as const,
        debitBalance: 450000000,
        creditBalance: 0,
      },
      {
        glCode: '104001',
        glName: 'Customer Overdraft Facilities',
        category: 'ASSET' as const,
        debitBalance: 25000000,
        creditBalance: 0,
      },
      {
        glCode: '201001',
        glName: 'Savings Deposit Control Account',
        category: 'LIABILITY' as const,
        debitBalance: 0,
        creditBalance: 320000000,
      },
      {
        glCode: '201002',
        glName: 'Current Deposit Control Account',
        category: 'LIABILITY' as const,
        debitBalance: 0,
        creditBalance: 222050000,
      },
      {
        glCode: '201003',
        glName: 'Fixed Deposit Control Account',
        category: 'LIABILITY' as const,
        debitBalance: 0,
        creditBalance: 80000000,
      },
      {
        glCode: '301001',
        glName: 'Paid-in Share Capital',
        category: 'EQUITY' as const,
        debitBalance: 0,
        creditBalance: 12000000,
      },
      {
        glCode: '401001',
        glName: 'Account Maintenance & Service Fees',
        category: 'REVENUE' as const,
        debitBalance: 0,
        creditBalance: 5950000,
      },
      {
        glCode: '501001',
        glName: 'Interest Expense - Savings Deposits',
        category: 'EXPENSE' as const,
        debitBalance: 3000000,
        creditBalance: 0,
      },
    ];

    const totalDebit = lineItems.reduce((s, l) => s + l.debitBalance, 0);
    const totalCredit = lineItems.reduce((s, l) => s + l.creditBalance, 0);

    return {
      asOfDate: this.businessDate(),
      lineItems,
      totalDebit,
      totalCredit,
      isBalanced: totalDebit === totalCredit,
    };
  }

  getBalanceSheet(): BalanceSheetReport {
    const assets = {
      sectionName: 'Assets',
      lineItems: [
        {
          glCode: '101001',
          glName: 'Cash in Vault',
          category: 'ASSET' as const,
          debitBalance: 150000000,
          creditBalance: 0,
        },
        {
          glCode: '101002',
          glName: 'Cash in Hand Tills',
          category: 'ASSET' as const,
          debitBalance: 12000000,
          creditBalance: 0,
        },
        {
          glCode: '102001',
          glName: 'Central Bank Reserve Settlement',
          category: 'ASSET' as const,
          debitBalance: 450000000,
          creditBalance: 0,
        },
        {
          glCode: '104001',
          glName: 'Customer Overdraft Facilities',
          category: 'ASSET' as const,
          debitBalance: 25000000,
          creditBalance: 0,
        },
      ],
      totalMinorUnits: 637000000, // $6,370,000.00
    };

    const liabilities = {
      sectionName: 'Liabilities',
      lineItems: [
        {
          glCode: '201001',
          glName: 'Savings Deposit Control Account',
          category: 'LIABILITY' as const,
          debitBalance: 0,
          creditBalance: 320000000,
        },
        {
          glCode: '201002',
          glName: 'Current Deposit Control Account',
          category: 'LIABILITY' as const,
          debitBalance: 0,
          creditBalance: 222050000,
        },
        {
          glCode: '201003',
          glName: 'Fixed Deposit Control Account',
          category: 'LIABILITY' as const,
          debitBalance: 0,
          creditBalance: 80000000,
        },
      ],
      totalMinorUnits: 622050000, // $6,220,500.00
    };

    const equity = {
      sectionName: 'Equity',
      lineItems: [
        {
          glCode: '301001',
          glName: 'Paid-in Share Capital',
          category: 'EQUITY' as const,
          debitBalance: 0,
          creditBalance: 12000000,
        },
      ],
      totalMinorUnits: 12000000, // $120,000.00
    };

    const retainedEarnings = 2950000; // $29,500.00 net income (Revenue 5,950,000 - Expense 3,000,000)
    const totalAssets = assets.totalMinorUnits;
    const totalLiabilities = liabilities.totalMinorUnits;
    const totalEquity = equity.totalMinorUnits;
    const isBalanced = totalAssets === totalLiabilities + totalEquity + retainedEarnings;

    return {
      asOfDate: this.businessDate(),
      assets,
      liabilities,
      equity,
      totalAssets,
      totalLiabilities,
      totalEquity,
      retainedEarnings,
      isBalanced,
    };
  }

  getProfitAndLoss(): ProfitAndLossReport {
    const revenues = [
      {
        glCode: '401001',
        glName: 'Account Maintenance & Service Fees',
        category: 'REVENUE' as const,
        debitBalance: 0,
        creditBalance: 5950000,
      },
    ];
    const expenses = [
      {
        glCode: '501001',
        glName: 'Interest Expense - Savings Deposits',
        category: 'EXPENSE' as const,
        debitBalance: 3000000,
        creditBalance: 0,
      },
    ];

    const totalRevenue = 5950000;
    const totalExpense = 3000000;
    const netIncome = totalRevenue - totalExpense;

    return {
      fromDate: '2026-10-01',
      toDate: this.businessDate(),
      revenues,
      expenses,
      totalRevenue,
      totalExpense,
      netIncome,
    };
  }

  // Reconciliation Actions
  runReconciliation(reconType: 'SUBLEDGER_TO_GL' | 'CASH_TILL_TO_GL'): ReconciliationRun {
    const run: ReconciliationRun = {
      id: this.reconciliationRuns().length + 1,
      runReference: `REC-${reconType.substring(0, 3)}-${this.businessDate()}-${Date.now().toString().slice(-4)}`,
      reconType,
      businessDate: this.businessDate(),
      subledgerTotal: 542050000,
      glBalanceTotal: 542050000,
      discrepancyAmount: 0,
      status: 'BALANCED',
      reconciledAt: new Date().toISOString(),
    };

    this.reconciliationRuns.update((list) => [run, ...list]);
    return run;
  }

  resolveDiscrepancy(id: number): void {
    this.discrepancies.update((list) =>
      list.map((d) =>
        d.id === id ? { ...d, resolved: true, notes: d.notes + ' (Resolved by auditor)' } : d,
      ),
    );
  }

  // AML Actions
  escalateAlert(alertId: number): void {
    this.amlAlerts.update((list) =>
      list.map((a) => (a.id === alertId ? { ...a, status: 'ESCALATED' } : a)),
    );
  }

  dismissAlert(alertId: number): void {
    this.amlAlerts.update((list) =>
      list.map((a) => (a.id === alertId ? { ...a, status: 'CLOSED_FALSE_POSITIVE' } : a)),
    );
  }
}
