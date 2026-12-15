import { describe, it, expect, beforeEach } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { FinancialReportsComponent } from './financial-reports.component';
import { AdminService } from '../admin.service';

describe('FinancialReportsComponent', () => {
  let component: FinancialReportsComponent;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [FinancialReportsComponent],
      providers: [AdminService],
    }).compileComponents();

    const fixture = TestBed.createComponent(FinancialReportsComponent);
    component = fixture.componentInstance;
  });

  it('initializes on Trial Balance tab and verifies balanced status', () => {
    expect(component.activeTab()).toBe('TRIAL_BALANCE');
    const tb = component.trialBalance();
    expect(tb.isBalanced).toBe(true);
    expect(tb.totalDebit).toBe(tb.totalCredit);
  });

  it('switches tabs between Trial Balance, Balance Sheet, and P&L', () => {
    component.activeTab.set('BALANCE_SHEET');
    expect(component.activeTab()).toBe('BALANCE_SHEET');
    expect(component.balanceSheet().isBalanced).toBe(true);

    component.activeTab.set('P_AND_L');
    expect(component.activeTab()).toBe('P_AND_L');
    expect(component.profitAndLoss().netIncome).toBe(
      component.profitAndLoss().totalRevenue - component.profitAndLoss().totalExpense,
    );
  });
});
