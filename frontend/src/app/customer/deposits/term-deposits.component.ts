import { Component, inject, signal, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { CustomerService } from '../customer.service';
import { CurrencyMinorPipe } from '../../shared/pipes/currency-minor.pipe';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';
import { ErrorBannerComponent } from '../../shared/components/error-banner/error-banner.component';

@Component({
  selector: 'app-term-deposits',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    CurrencyMinorPipe,
    StatusBadgeComponent,
    ErrorBannerComponent,
  ],
  template: `
    <div class="term-deposits-container">
      <div class="page-header">
        <div>
          <h1>Fixed Term Deposits</h1>
          <p class="subtitle">
            Guaranteed high-yield returns with compounding interest and penalty-free auto-rollover.
          </p>
        </div>
      </div>

      <!-- Active Term Deposits Table -->
      <section class="card deposits-card">
        <h2>Your Active Term Deposits</h2>
        <div class="table-container">
          <table class="data-table">
            <thead>
              <tr>
                <th>Certificate #</th>
                <th>Principal Amount</th>
                <th>APR Rate</th>
                <th>Tenure</th>
                <th>Maturity Date</th>
                <th>Projected Maturity Payout</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              @for (fd of customerService.termDeposits(); track fd.depositNumber) {
                <tr>
                  <td class="font-mono">{{ fd.depositNumber }}</td>
                  <td class="font-mono amount text-credit">
                    {{ fd.principalAmount | currencyMinor }}
                  </td>
                  <td class="font-mono">{{ fd.interestRatePercentage }}%</td>
                  <td>{{ fd.termMonths }} Months</td>
                  <td>{{ fd.maturityDate }}</td>
                  <td class="font-mono amount text-credit font-bold">
                    {{ fd.projectedMaturityAmount | currencyMinor }}
                  </td>
                  <td><app-status-badge [status]="fd.status"></app-status-badge></td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      </section>

      <!-- Book New Term Deposit Card -->
      <section class="card booking-card">
        <h2>Book a New Term Deposit</h2>

        <app-error-banner [errorMessage]="errorMessage()"></app-error-banner>

        @if (bookingSuccess()) {
          <div class="success-alert" role="status">
            ✅ Certificate {{ bookingSuccess() }} booked successfully! Principal deducted from
            savings ledger.
          </div>
        }

        <form (ngSubmit)="bookDeposit()">
          <div class="form-group">
            <label for="source-select">Debit Source Account</label>
            <select
              id="source-select"
              class="form-control"
              [ngModel]="sourceAccountNum()"
              (ngModelChange)="sourceAccountNum.set($event)"
              name="sourceAccountNum"
            >
              @for (acc of customerService.accounts(); track acc.accountNumber) {
                <option [value]="acc.accountNumber">
                  {{ acc.accountNumber }} (Available: {{ acc.ledgerBalance | currencyMinor }})
                </option>
              }
            </select>
          </div>

          <div class="form-row">
            <div class="form-group flex-1">
              <label for="principal-input">Deposit Principal ($ USD)</label>
              <input
                id="principal-input"
                type="number"
                min="500"
                step="100"
                class="form-control font-mono"
                [ngModel]="principalDollars()"
                (ngModelChange)="onPrincipalChange($event)"
                name="principalDollars"
                required
              />
            </div>

            <div class="form-group flex-1">
              <label for="term-select">Tenure / Term</label>
              <select
                id="term-select"
                class="form-control"
                [ngModel]="termMonths()"
                (ngModelChange)="onTermChange($event)"
                name="termMonths"
              >
                <option [ngValue]="6">6 Months (5.50% APR)</option>
                <option [ngValue]="12">12 Months (6.50% APR)</option>
                <option [ngValue]="24">24 Months (7.00% APR)</option>
                <option [ngValue]="36">36 Months (7.25% APR)</option>
              </select>
            </div>
          </div>

          <!-- Live Interest Projection Box -->
          <div class="projection-box">
            <span class="proj-label"
              >Projected Payout at Maturity ({{ selectedApr().toFixed(2) }}% APR):</span
            >
            <span class="proj-value font-mono amount text-credit">
              {{ projectedPayout() | currencyMinor }}
            </span>
            <span class="proj-subtext"
              >Includes guaranteed gross interest of
              {{ projectedInterest() | currencyMinor }}.</span
            >
          </div>

          <div class="actions">
            <button type="submit" class="btn btn-primary" [disabled]="principalDollars() < 500">
              Confirm & Book Term Deposit &rarr;
            </button>
          </div>
        </form>
      </section>
    </div>
  `,
  styles: [
    `
      .term-deposits-container {
        max-width: 950px;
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

      .deposits-card,
      .booking-card {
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

      .projection-box {
        background-color: var(--cbs-surface-variant);
        border-radius: 0.375rem;
        padding: 1rem;
        margin-bottom: 1.25rem;
        display: flex;
        flex-direction: column;
        gap: 0.25rem;

        .proj-label {
          font-size: 0.75rem;
          color: var(--cbs-text-secondary);
        }

        .proj-value {
          font-size: 1.5rem;
          font-weight: 800;
        }

        .proj-subtext {
          font-size: 0.75rem;
          color: var(--cbs-text-muted);
        }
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
export class TermDepositsComponent {
  readonly customerService = inject(CustomerService);

  readonly sourceAccountNum = signal<string>('ACC-79927398713');
  readonly principalDollars = signal<number>(1000);
  readonly termMonths = signal<number>(12);

  readonly bookingSuccess = signal<string | null>(null);
  readonly errorMessage = signal<string | null>(null);

  readonly selectedApr = computed(() => {
    return this.customerService.getTermDepositApr(this.termMonths());
  });

  readonly projectedInterest = computed(() => {
    const p = (this.principalDollars() || 0) * 100;
    const rate = this.selectedApr();
    return Math.round(p * (rate / 100) * (this.termMonths() / 12));
  });

  readonly projectedPayout = computed(() => {
    return (this.principalDollars() || 0) * 100 + this.projectedInterest();
  });

  onPrincipalChange(value: number | string): void {
    const numeric = Number(value);
    this.principalDollars.set(Number.isFinite(numeric) && numeric >= 0 ? numeric : 0);
  }

  onTermChange(value: number | string): void {
    const numeric = Number(value);
    this.termMonths.set(Number.isFinite(numeric) && numeric > 0 ? numeric : 12);
  }

  bookDeposit(): void {
    this.errorMessage.set(null);
    this.bookingSuccess.set(null);
    try {
      const minorUnits = Math.round(this.principalDollars() * 100);
      const fd = this.customerService.bookTermDeposit(
        this.sourceAccountNum(),
        minorUnits,
        this.termMonths(),
      );
      this.bookingSuccess.set(fd.depositNumber);
    } catch (e: unknown) {
      this.errorMessage.set(e instanceof Error ? e.message : 'Failed to book term deposit.');
    }
  }
}
