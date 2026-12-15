import { Component, inject, signal, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { TellerService, DenominationRow } from '../teller.service';
import { CurrencyMinorPipe } from '../../shared/pipes/currency-minor.pipe';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';

@Component({
  selector: 'app-shift-desk',
  standalone: true,
  imports: [CommonModule, FormsModule, CurrencyMinorPipe, StatusBadgeComponent],
  template: `
    <div class="shift-desk-container">
      <div class="page-header">
        <div>
          <h1>Teller Shift & Drawer Desk</h1>
          <p class="subtitle">
            Assign and reconcile physical drawer cash against General Ledger 101002.
          </p>
        </div>
        <div class="till-status-badge">
          <span class="label">Till Drawer:</span>
          <app-status-badge [status]="till().open ? 'OPEN' : 'CLOSED'"></app-status-badge>
        </div>
      </div>

      <div class="cards-grid">
        <!-- Drawer Info Card -->
        <div class="card info-card">
          <h2>Till Information</h2>
          <div class="info-row">
            <span class="info-label">Drawer Code:</span>
            <span class="info-value font-mono">{{ till().tillCode }}</span>
          </div>
          <div class="info-row">
            <span class="info-label">Controlling GL:</span>
            <span class="info-value font-mono"
              >{{ till().glAccountNumber }} (Cash in Hand Tills)</span
            >
          </div>
          <div class="info-row">
            <span class="info-label">Current Ledger Balance:</span>
            <span class="info-value font-mono amount text-credit">
              {{ till().currentBalance | currencyMinor }}
            </span>
          </div>
          <div class="info-row">
            <span class="info-label">Opened At:</span>
            <span class="info-value">{{
              till().openedAt ? (till().openedAt | date: 'medium') : 'N/A'
            }}</span>
          </div>
        </div>

        <!-- Denomination Counter Card -->
        <div class="card denominations-card">
          <h2>Cash Denominations Counter</h2>
          <p class="section-desc">
            Count physical banknotes in drawer for shift opening / closing count.
          </p>

          <table class="data-table denominations-table">
            <thead>
              <tr>
                <th>Denomination</th>
                <th>Banknotes Count</th>
                <th>Subtotal</th>
              </tr>
            </thead>
            <tbody>
              @for (row of denominations(); track row.denomination; let idx = $index) {
                <tr>
                  <td class="font-mono">\${{ row.denomination }}</td>
                  <td>
                    <input
                      type="number"
                      min="0"
                      class="count-input"
                      [ngModel]="row.count"
                      (ngModelChange)="updateCount(idx, $event)"
                    />
                  </td>
                  <td class="font-mono amount">
                    {{ row.denomination * row.count * 100 | currencyMinor }}
                  </td>
                </tr>
              }
            </tbody>
            <tfoot>
              <tr>
                <th colspan="2">Total Physical Count:</th>
                <th class="font-mono amount text-credit">
                  {{ totalCountMinorUnits() | currencyMinor }}
                </th>
              </tr>
            </tfoot>
          </table>

          <div class="actions-row">
            @if (till().open) {
              <button type="button" class="btn btn-danger" (click)="closeTill()">
                🔒 Close Shift & Return Cash to Vault
              </button>
            } @else {
              <button type="button" class="btn btn-primary" (click)="openTill()">
                🔓 Open Drawer with Count ({{ totalCountMinorUnits() | currencyMinor }})
              </button>
            }
          </div>
        </div>
      </div>
    </div>
  `,
  styles: [
    `
      .shift-desk-container {
        max-width: 1000px;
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

      .cards-grid {
        display: grid;
        grid-template-columns: 1fr 1.5fr;
        gap: 1.5rem;
      }

      .info-card h2,
      .denominations-card h2 {
        font-size: 1.125rem;
        font-weight: 600;
        margin-bottom: 1rem;
        color: var(--cbs-text-primary);
      }

      .info-row {
        display: flex;
        justify-content: space-between;
        padding: 0.625rem 0;
        border-bottom: 1px solid var(--cbs-border);
        font-size: 0.875rem;

        &:last-child {
          border-bottom: none;
        }

        .info-label {
          color: var(--cbs-text-secondary);
        }

        .info-value {
          font-weight: 600;
        }
      }

      .section-desc {
        font-size: 0.8125rem;
        color: var(--cbs-text-secondary);
        margin-bottom: 1rem;
      }

      .count-input {
        width: 80px;
        padding: 0.25rem 0.5rem;
        border: 1px solid var(--cbs-border);
        border-radius: 0.25rem;
        background: var(--cbs-surface-variant);
        color: var(--cbs-text-primary);
        font-family: var(--cbs-font-mono);
        text-align: right;
      }

      .actions-row {
        margin-top: 1.25rem;
        display: flex;
        justify-content: flex-end;
      }
    `,
  ],
})
export class ShiftDeskComponent {
  private readonly tellerService = inject(TellerService);

  readonly till = this.tellerService.till;

  readonly denominations = signal<DenominationRow[]>([
    { denomination: 100, count: 30 },
    { denomination: 50, count: 20 },
    { denomination: 20, count: 40 },
    { denomination: 10, count: 15 },
    { denomination: 5, count: 8 },
    { denomination: 1, count: 10 },
  ]);

  readonly totalCountMinorUnits = computed(() => {
    return this.denominations().reduce((sum, row) => sum + row.denomination * row.count * 100, 0);
  });

  updateCount(index: number, newCount: number): void {
    const list = [...this.denominations()];
    list[index] = { ...list[index], count: Math.max(0, Number(newCount) || 0) };
    this.denominations.set(list);
  }

  openTill(): void {
    this.tellerService.openTill(1, this.totalCountMinorUnits());
  }

  closeTill(): void {
    this.tellerService.closeTill('Closed with physical cash verification');
  }
}
