import { Component, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { AdminService } from '../admin.service';
import { CurrencyMinorPipe } from '../../shared/pipes/currency-minor.pipe';

type ReportTab = 'TRIAL_BALANCE' | 'BALANCE_SHEET' | 'P_AND_L';

@Component({
  selector: 'app-financial-reports',
  standalone: true,
  imports: [CommonModule, CurrencyMinorPipe],
  template: `
    <div class="financial-reports-container">
      <div class="page-header">
        <div>
          <h1>Financial Statements & Statutory Reporting</h1>
          <p class="subtitle">
            General Ledger Trial Balance, Statutory Balance Sheet, and Statement of Operations
            (P&L).
          </p>
        </div>
        <div class="report-date-badge font-mono">As of: {{ adminService.businessDate() }}</div>
      </div>

      <!-- Report Tabs -->
      <div class="report-tabs">
        <button
          type="button"
          class="tab-btn"
          [class.active]="activeTab() === 'TRIAL_BALANCE'"
          (click)="activeTab.set('TRIAL_BALANCE')"
        >
          📑 Trial Balance (&Sigma;DR &equiv; &Sigma;CR)
        </button>
        <button
          type="button"
          class="tab-btn"
          [class.active]="activeTab() === 'BALANCE_SHEET'"
          (click)="activeTab.set('BALANCE_SHEET')"
        >
          🏛️ Statutory Balance Sheet
        </button>
        <button
          type="button"
          class="tab-btn"
          [class.active]="activeTab() === 'P_AND_L'"
          (click)="activeTab.set('P_AND_L')"
        >
          📈 Profit & Loss Statement
        </button>
      </div>

      <!-- Tab 1: Trial Balance -->
      @if (activeTab() === 'TRIAL_BALANCE') {
        @let tb = trialBalance();
        <div class="report-content card">
          <header class="report-header">
            <div>
              <h2>General Ledger Trial Balance</h2>
              <p>Proof of double-entry ledger balance as of {{ tb.asOfDate }}</p>
            </div>
            <div class="status-indicator">
              @if (tb.isBalanced) {
                <span class="badge badge-success"
                  >✓ &Sigma;Debit &equiv; &Sigma;Credit (BALANCED)</span
                >
              } @else {
                <span class="badge badge-danger">✗ Ledger Out of Balance!</span>
              }
            </div>
          </header>

          <div class="table-container">
            <table class="data-table">
              <thead>
                <tr>
                  <th>GL Code</th>
                  <th>Account Description</th>
                  <th>Category</th>
                  <th class="text-right">Debit Balance</th>
                  <th class="text-right">Credit Balance</th>
                </tr>
              </thead>
              <tbody>
                @for (row of tb.lineItems; track row.glCode) {
                  <tr>
                    <td class="font-mono">{{ row.glCode }}</td>
                    <td>{{ row.glName }}</td>
                    <td>
                      <span class="badge badge-secondary">{{ row.category }}</span>
                    </td>
                    <td class="font-mono amount text-right">
                      {{ row.debitBalance > 0 ? (row.debitBalance | currencyMinor) : '-' }}
                    </td>
                    <td class="font-mono amount text-right">
                      {{ row.creditBalance > 0 ? (row.creditBalance | currencyMinor) : '-' }}
                    </td>
                  </tr>
                }
              </tbody>
              <tfoot>
                <tr class="total-row">
                  <th colspan="3">Total General Ledger Balance:</th>
                  <th class="font-mono amount text-right text-debit">
                    {{ tb.totalDebit | currencyMinor }}
                  </th>
                  <th class="font-mono amount text-right text-credit">
                    {{ tb.totalCredit | currencyMinor }}
                  </th>
                </tr>
              </tfoot>
            </table>
          </div>
        </div>
      }

      <!-- Tab 2: Balance Sheet -->
      @if (activeTab() === 'BALANCE_SHEET') {
        @let bs = balanceSheet();
        <div class="report-content card">
          <header class="report-header">
            <div>
              <h2>Statutory Balance Sheet</h2>
              <p>Fundamental Equation: Assets = Liabilities + Equity + Retained Earnings</p>
            </div>
            <div class="status-indicator">
              @if (bs.isBalanced) {
                <span class="badge badge-success">✓ Equation Verified ($A = L + E + RE$)</span>
              } @else {
                <span class="badge badge-danger">✗ Equation Discrepancy</span>
              }
            </div>
          </header>

          <div class="balance-sheet-grid">
            <!-- Assets Section -->
            <div class="bs-section card">
              <h3>Assets</h3>
              <table class="data-table bs-table">
                <tbody>
                  @for (item of bs.assets.lineItems; track item.glCode) {
                    <tr>
                      <td>{{ item.glName }} ({{ item.glCode }})</td>
                      <td class="font-mono amount text-right">
                        {{ item.debitBalance | currencyMinor }}
                      </td>
                    </tr>
                  }
                </tbody>
                <tfoot>
                  <tr>
                    <th>Total Assets:</th>
                    <th class="font-mono amount text-right text-debit">
                      {{ bs.totalAssets | currencyMinor }}
                    </th>
                  </tr>
                </tfoot>
              </table>
            </div>

            <!-- Liabilities & Equity Section -->
            <div class="bs-section card">
              <h3>Liabilities & Equity</h3>
              <table class="data-table bs-table">
                <tbody>
                  <tr class="section-divider-row">
                    <td colspan="2"><strong>Liabilities</strong></td>
                  </tr>
                  @for (item of bs.liabilities.lineItems; track item.glCode) {
                    <tr>
                      <td>{{ item.glName }} ({{ item.glCode }})</td>
                      <td class="font-mono amount text-right">
                        {{ item.creditBalance | currencyMinor }}
                      </td>
                    </tr>
                  }
                  <tr class="subtotal-row">
                    <td>Total Liabilities:</td>
                    <td class="font-mono amount text-right">
                      {{ bs.totalLiabilities | currencyMinor }}
                    </td>
                  </tr>

                  <tr class="section-divider-row">
                    <td colspan="2"><strong>Equity & Retained Earnings</strong></td>
                  </tr>
                  @for (item of bs.equity.lineItems; track item.glCode) {
                    <tr>
                      <td>{{ item.glName }} ({{ item.glCode }})</td>
                      <td class="font-mono amount text-right">
                        {{ item.creditBalance | currencyMinor }}
                      </td>
                    </tr>
                  }
                  <tr>
                    <td>Retained Earnings (Current Year Operating Income)</td>
                    <td class="font-mono amount text-right">
                      {{ bs.retainedEarnings | currencyMinor }}
                    </td>
                  </tr>
                </tbody>
                <tfoot>
                  <tr>
                    <th>Total Liabilities & Equity:</th>
                    <th class="font-mono amount text-right text-credit">
                      {{
                        bs.totalLiabilities + bs.totalEquity + bs.retainedEarnings | currencyMinor
                      }}
                    </th>
                  </tr>
                </tfoot>
              </table>
            </div>
          </div>
        </div>
      }

      <!-- Tab 3: Profit & Loss -->
      @if (activeTab() === 'P_AND_L') {
        @let pl = profitAndLoss();
        <div class="report-content card">
          <header class="report-header">
            <div>
              <h2>Statement of Profit & Loss (Income Statement)</h2>
              <p>Period: {{ pl.fromDate }} to {{ pl.toDate }}</p>
            </div>
            <div class="net-income-box">
              <span class="label">Net Operating Income:</span>
              <span class="font-mono amount text-credit font-bold">{{
                pl.netIncome | currencyMinor
              }}</span>
            </div>
          </header>

          <div class="pl-breakdown">
            <!-- Revenue -->
            <div class="card pl-section">
              <h3>Operating Revenue (Income)</h3>
              <table class="data-table">
                <tbody>
                  @for (rev of pl.revenues; track rev.glCode) {
                    <tr>
                      <td>{{ rev.glName }} ({{ rev.glCode }})</td>
                      <td class="font-mono amount text-right text-credit">
                        {{ rev.creditBalance | currencyMinor }}
                      </td>
                    </tr>
                  }
                </tbody>
                <tfoot>
                  <tr>
                    <th>Total Operating Revenue:</th>
                    <th class="font-mono amount text-right text-credit">
                      {{ pl.totalRevenue | currencyMinor }}
                    </th>
                  </tr>
                </tfoot>
              </table>
            </div>

            <!-- Expenses -->
            <div class="card pl-section">
              <h3>Operating Expenses</h3>
              <table class="data-table">
                <tbody>
                  @for (exp of pl.expenses; track exp.glCode) {
                    <tr>
                      <td>{{ exp.glName }} ({{ exp.glCode }})</td>
                      <td class="font-mono amount text-right text-debit">
                        {{ exp.debitBalance | currencyMinor }}
                      </td>
                    </tr>
                  }
                </tbody>
                <tfoot>
                  <tr>
                    <th>Total Operating Expenses:</th>
                    <th class="font-mono amount text-right text-debit">
                      {{ pl.totalExpense | currencyMinor }}
                    </th>
                  </tr>
                </tfoot>
              </table>
            </div>
          </div>
        </div>
      }
    </div>
  `,
  styles: [
    `
      .financial-reports-container {
        max-width: 1050px;
      }

      .page-header {
        display: flex;
        justify-content: space-between;
        align-items: center;
        margin-bottom: 1.5rem;

        h1 {
          font-size: 1.5rem;
          font-weight: 700;
          color: var(--cbs-text-primary);
        }

        .subtitle {
          color: var(--cbs-text-secondary);
          font-size: 0.875rem;
        }
      }

      .report-date-badge {
        padding: 0.375rem 0.75rem;
        background-color: var(--cbs-surface-variant);
        border: 1px solid var(--cbs-border);
        border-radius: 0.375rem;
        font-size: 0.8125rem;
        font-weight: 600;
      }

      .report-tabs {
        display: flex;
        gap: 0.5rem;
        margin-bottom: 1.5rem;
      }

      .tab-btn {
        padding: 0.625rem 1rem;
        font-size: 0.875rem;
        font-weight: 600;
        border-radius: 0.375rem;
        border: 1px solid var(--cbs-border);
        background-color: var(--cbs-surface);
        color: var(--cbs-text-secondary);
        cursor: pointer;
        transition: all 0.15s ease;

        &:hover {
          background-color: var(--cbs-surface-variant);
        }

        &.active {
          background-color: var(--cbs-primary-100);
          color: var(--cbs-primary-500);
          border-color: var(--cbs-primary-500);
        }
      }

      .report-header {
        display: flex;
        justify-content: space-between;
        align-items: center;
        margin-bottom: 1.5rem;
        padding-bottom: 1rem;
        border-bottom: 1px solid var(--cbs-border);

        h2 {
          font-size: 1.25rem;
          font-weight: 700;
        }

        p {
          font-size: 0.8125rem;
          color: var(--cbs-text-secondary);
        }
      }

      .text-right {
        text-align: right;
      }

      .total-row th {
        padding-top: 1rem;
        padding-bottom: 1rem;
        font-size: 1rem;
        border-top: 2px solid var(--cbs-border);
      }

      .balance-sheet-grid {
        display: grid;
        grid-template-columns: 1fr 1fr;
        gap: 1.5rem;
      }

      .bs-section h3,
      .pl-section h3 {
        font-size: 1rem;
        font-weight: 700;
        margin-bottom: 0.75rem;
      }

      .section-divider-row td {
        background-color: var(--cbs-surface-variant);
        padding: 0.375rem 0.75rem;
        font-size: 0.8125rem;
      }

      .subtotal-row td {
        font-weight: 600;
        border-top: 1px dashed var(--cbs-border);
      }

      .pl-breakdown {
        display: flex;
        flex-direction: column;
        gap: 1.5rem;
      }

      .net-income-box {
        display: flex;
        flex-direction: column;
        align-items: flex-end;

        .label {
          font-size: 0.75rem;
          color: var(--cbs-text-secondary);
        }

        .font-bold {
          font-weight: 800;
          font-size: 1.25rem;
        }
      }
    `,
  ],
})
export class FinancialReportsComponent {
  readonly adminService = inject(AdminService);

  readonly activeTab = signal<ReportTab>('TRIAL_BALANCE');

  readonly trialBalance = signal(this.adminService.getTrialBalance());
  readonly balanceSheet = signal(this.adminService.getBalanceSheet());
  readonly profitAndLoss = signal(this.adminService.getProfitAndLoss());
}
