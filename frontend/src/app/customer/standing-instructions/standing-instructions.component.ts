import { Component, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { CustomerService } from '../customer.service';
import { CurrencyMinorPipe } from '../../shared/pipes/currency-minor.pipe';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';
import { ErrorBannerComponent } from '../../shared/components/error-banner/error-banner.component';

@Component({
  selector: 'app-standing-instructions',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    CurrencyMinorPipe,
    StatusBadgeComponent,
    ErrorBannerComponent,
  ],
  template: `
    <div class="standing-instructions-container">
      <div class="page-header">
        <div>
          <h1>Standing Instructions (Recurring Transfers)</h1>
          <p class="subtitle">
            Automated scheduled sweep, recurring bill payments, and inter-account transfers executed
            by EOD Step 2.
          </p>
        </div>
      </div>

      <!-- Active Recurring Transfers Table -->
      <section class="card si-card">
        <h2>Active Standing Orders</h2>
        <div class="table-container">
          <table class="data-table">
            <thead>
              <tr>
                <th>Instruction Ref</th>
                <th>From &rarr; To Account</th>
                <th>Frequency</th>
                <th>Amount</th>
                <th>Next Execution Date</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              @for (si of customerService.standingInstructions(); track si.id) {
                <tr>
                  <td class="font-mono">{{ si.instructionReference }}</td>
                  <td class="font-mono">
                    {{ si.sourceAccountNumber || 'ACC-' + si.sourceAccountId }} &rarr;
                    {{ si.destinationAccountNumber || 'ACC-' + si.destinationAccountId }}
                  </td>
                  <td>
                    <span class="badge badge-primary">{{ si.frequency }}</span>
                  </td>
                  <td class="font-mono amount text-credit">{{ si.amount | currencyMinor }}</td>
                  <td class="font-mono">{{ si.nextRunDate }}</td>
                  <td><app-status-badge [status]="si.status"></app-status-badge></td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      </section>

      <!-- Create New Standing Instruction -->
      <section class="card create-si-card">
        <h2>Schedule New Recurring Transfer</h2>

        <app-error-banner [errorMessage]="errorMessage()"></app-error-banner>

        @if (createdSuccess()) {
          <div class="success-alert" role="status">
            ✅ Standing Instruction {{ createdSuccess() }} activated. Next run scheduled for
            {{ nextRunDate }}.
          </div>
        }

        <form (ngSubmit)="createSi()">
          <div class="form-row">
            <div class="form-group flex-1">
              <label for="si-source-select">From Account (Source Debit)</label>
              <select
                id="si-source-select"
                class="form-control"
                [(ngModel)]="sourceAccountId"
                name="sourceAccountId"
              >
                @for (acc of customerService.accounts(); track acc.id) {
                  <option [ngValue]="acc.id">
                    {{ acc.accountNumber }} - {{ acc.productName }} ({{
                      acc.ledgerBalance | currencyMinor
                    }})
                  </option>
                }
              </select>
            </div>

            <div class="form-group flex-1">
              <label for="si-dest-input">To Account (Recipient / Beneficiary)</label>
              <input
                id="si-dest-input"
                type="text"
                class="form-control font-mono"
                placeholder="e.g. ACC-79927398713 or ACC-51927398710"
                [(ngModel)]="destAccountNumber"
                name="destAccountNumber"
                required
              />
            </div>
          </div>

          <div class="form-row">
            <div class="form-group flex-1">
              <label for="freq-select">Frequency</label>
              <select
                id="freq-select"
                class="form-control"
                [(ngModel)]="frequency"
                name="frequency"
              >
                <option value="DAILY">Daily</option>
                <option value="WEEKLY">Weekly</option>
                <option value="MONTHLY">Monthly</option>
              </select>
            </div>

            <div class="form-group flex-1">
              <label for="amount-input">Transfer Amount ($ USD)</label>
              <input
                id="amount-input"
                type="number"
                min="5"
                step="5"
                class="form-control font-mono"
                [(ngModel)]="amountDollars"
                name="amountDollars"
                required
              />
            </div>
          </div>

          <div class="form-group">
            <label for="date-input">First Execution Date</label>
            <input
              id="date-input"
              type="date"
              class="form-control font-mono"
              [(ngModel)]="nextRunDate"
              name="nextRunDate"
              required
            />
          </div>

          <div class="actions">
            <button
              type="submit"
              class="btn btn-primary"
              [disabled]="amountDollars < 5 || !destAccountNumber.trim()"
            >
              Activate Standing Order &rarr;
            </button>
          </div>
        </form>
      </section>
    </div>
  `,
  styles: [
    `
      .standing-instructions-container {
        max-width: 900px;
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

      .si-card,
      .create-si-card {
        margin-bottom: 2rem;
        padding: 1.5rem;

        h2 {
          font-size: 1.125rem;
          font-weight: 700;
          margin-bottom: 1rem;
        }
      }

      .form-row {
        display: flex;
        gap: 1rem;
      }

      .flex-1 {
        flex: 1;
      }

      .form-group {
        display: flex;
        flex-direction: column;
        gap: 0.375rem;
        margin-bottom: 1.25rem;

        label {
          font-size: 0.875rem;
          font-weight: 600;
        }
      }

      .form-control {
        padding: 0.625rem 0.75rem;
        border: 1px solid var(--cbs-border);
        border-radius: 0.375rem;
        background-color: var(--cbs-surface-variant);
        color: var(--cbs-text-primary);
        font-size: 0.9375rem;
        outline: none;
      }

      .success-alert {
        padding: 0.75rem 1rem;
        background-color: var(--cbs-success-100);
        color: var(--cbs-success-500);
        border-radius: 0.375rem;
        font-weight: 600;
        margin-bottom: 1rem;
      }

      .actions {
        display: flex;
        justify-content: flex-end;
      }
    `,
  ],
})
export class StandingInstructionsComponent {
  readonly customerService = inject(CustomerService);

  sourceAccountId = 102;
  destAccountNumber = 'ACC-79927398713';
  frequency: 'DAILY' | 'WEEKLY' | 'MONTHLY' = 'MONTHLY';
  amountDollars = 100;
  nextRunDate = '2026-11-01';

  readonly createdSuccess = signal<string | null>(null);
  readonly errorMessage = signal<string | null>(null);

  createSi(): void {
    this.errorMessage.set(null);
    this.createdSuccess.set(null);
    try {
      const minorUnits = Math.round(this.amountDollars * 100);
      const si = this.customerService.createStandingInstruction(
        Number(this.sourceAccountId),
        101,
        minorUnits,
        this.frequency,
        this.nextRunDate,
        this.destAccountNumber,
      );
      this.createdSuccess.set(si.instructionReference);
    } catch (e: unknown) {
      this.errorMessage.set(
        e instanceof Error ? e.message : 'Failed to activate standing instruction.',
      );
    }
  }
}
