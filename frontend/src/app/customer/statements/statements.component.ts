import { Component, inject, signal, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { CustomerService } from '../customer.service';
import { CurrencyMinorPipe } from '../../shared/pipes/currency-minor.pipe';

@Component({
  selector: 'app-statements',
  standalone: true,
  imports: [CommonModule, FormsModule, CurrencyMinorPipe],
  template: `
    <div class="statements-container">
      <div class="page-header">
        <div>
          <h1>Mini-Statement & Transaction History</h1>
          <p class="subtitle">
            Complete audit trail of all debits, credits, and interest postings.
          </p>
        </div>
      </div>

      <!-- Account Filter Bar -->
      <div class="card filter-card">
        <label for="acc-select">Select Account:</label>
        <select
          id="acc-select"
          class="form-control"
          [ngModel]="selectedAccountNum()"
          (ngModelChange)="selectedAccountNum.set($event)"
        >
          <option value="ALL">All Linked Accounts</option>
          @for (acc of customerService.accounts(); track acc.accountNumber) {
            <option [value]="acc.accountNumber">
              {{ acc.accountNumber }} - {{ acc.productName }} ({{
                acc.ledgerBalance | currencyMinor
              }})
            </option>
          }
        </select>
      </div>

      <!-- Statements Table -->
      <div class="table-container">
        <table class="data-table">
          <thead>
            <tr>
              <th>Date</th>
              <th>Reference</th>
              <th>Account Number</th>
              <th>Narrative</th>
              <th>Type</th>
              <th class="text-right">Amount</th>
              <th class="text-right">Running Balance</th>
            </tr>
          </thead>
          <tbody>
            @for (tx of filteredTransactions(); track tx.id) {
              <tr>
                <td>{{ tx.transactionDate }}</td>
                <td class="font-mono text-muted">{{ tx.entryReference }}</td>
                <td class="font-mono">{{ tx.accountNumber }}</td>
                <td>{{ tx.narrative }}</td>
                <td>
                  <span
                    class="badge"
                    [class.badge-success]="tx.direction === 'CREDIT'"
                    [class.badge-danger]="tx.direction === 'DEBIT'"
                  >
                    {{ tx.direction }}
                  </span>
                </td>
                <td
                  class="font-mono amount text-right"
                  [class.text-credit]="tx.direction === 'CREDIT'"
                  [class.text-debit]="tx.direction === 'DEBIT'"
                >
                  {{ tx.direction === 'CREDIT' ? '+' : '-' }}{{ tx.amount | currencyMinor }}
                </td>
                <td class="font-mono amount text-right">
                  {{ tx.runningBalance | currencyMinor }}
                </td>
              </tr>
            } @empty {
              <tr>
                <td colspan="7" class="empty-cell">
                  No transactions found for the selected account filter.
                </td>
              </tr>
            }
          </tbody>
        </table>
      </div>
    </div>
  `,
  styles: [
    `
      .statements-container {
        max-width: 1050px;
      }

      .page-header {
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

      .filter-card {
        display: flex;
        align-items: center;
        gap: 1rem;
        padding: 1rem 1.25rem;
        margin-bottom: 1.5rem;

        label {
          font-size: 0.875rem;
          font-weight: 600;
          white-space: nowrap;
        }
      }

      .form-control {
        padding: 0.5rem 0.75rem;
        border: 1px solid var(--cbs-border);
        border-radius: 0.375rem;
        background-color: var(--cbs-surface-variant);
        color: var(--cbs-text-primary);
        font-size: 0.875rem;
        outline: none;
        width: 100%;
        max-width: 500px;
      }

      .text-right {
        text-align: right;
      }

      .empty-cell {
        text-align: center;
        padding: 2.5rem;
        color: var(--cbs-text-muted);
      }
    `,
  ],
})
export class StatementsComponent {
  readonly customerService = inject(CustomerService);

  readonly selectedAccountNum = signal<string>('ALL');

  readonly filteredTransactions = computed(() => {
    const num = this.selectedAccountNum();
    const list = this.customerService.transactions();
    if (num === 'ALL') return list;
    return list.filter((t) => t.accountNumber === num);
  });
}
