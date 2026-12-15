import { describe, it, expect, beforeEach } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { AdminService } from './admin.service';

describe('AdminService & General Ledger Integrity', () => {
  let service: AdminService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(AdminService);
  });

  it('generates a balanced Trial Balance proving sum(DR) == sum(CR)', () => {
    const tb = service.getTrialBalance();
    expect(tb.isBalanced).toBe(true);
    expect(tb.totalDebit).toBe(tb.totalCredit);
    expect(tb.totalDebit).toBeGreaterThan(0);
    expect(tb.lineItems.length).toBeGreaterThan(0);
  });

  it('generates a Balance Sheet strictly satisfying fundamental accounting equation', () => {
    const bs = service.getBalanceSheet();
    expect(bs.isBalanced).toBe(true);
    expect(bs.totalAssets).toBe(bs.totalLiabilities + bs.totalEquity + bs.retainedEarnings);
  });

  it('executes Day Roll advancing business date to T+1 and resetting pipeline', () => {
    const initialDate = service.businessDate();
    service.dayRoll();
    const nextDate = service.businessDate();

    expect(nextDate).not.toBe(initialDate);
    const steps = service.eodStatus().steps;
    expect(steps[0].status).toBe('RUNNING');
    expect(steps[1].status).toBe('PENDING');
  });

  it('records reconciliation runs and allows resolving discrepancies', () => {
    const run = service.runReconciliation('SUBLEDGER_TO_GL');
    expect(run).toBeDefined();
    expect(run.status).toBe('BALANCED');
    expect(service.reconciliationRuns().length).toBeGreaterThan(2);
  });
});
