import { Component, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { AdminService } from '../admin.service';
import { CurrencyMinorPipe } from '../../shared/pipes/currency-minor.pipe';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';

@Component({
  selector: 'app-recon-workbench',
  standalone: true,
  imports: [CommonModule, CurrencyMinorPipe, StatusBadgeComponent],
  template: `
    <div class="recon-workbench-container">
      <div class="page-header">
        <div>
          <h1>Reconciliation Workbench</h1>
          <p class="subtitle">
            Automated matching of Customer Subledgers vs GL Control Accounts & Cash Tills vs Vault.
          </p>
        </div>
        <div class="header-actions">
          <button type="button" class="btn btn-primary" (click)="triggerRecon('SUBLEDGER_TO_GL')">
            ⚖️ Run Subledger-to-GL Recon
          </button>
          <button type="button" class="btn btn-secondary" (click)="triggerRecon('CASH_TILL_TO_GL')">
            💵 Run Till-to-GL Recon
          </button>
        </div>
      </div>

      @if (actionFeedback()) {
        <div class="feedback-banner" role="status">
          {{ actionFeedback() }}
        </div>
      }

      <!-- Historical Reconciliation Runs Table -->
      <section class="runs-section card">
        <h2>Reconciliation Execution History</h2>
        <div class="table-container">
          <table class="data-table">
            <thead>
              <tr>
                <th>Reference</th>
                <th>Type</th>
                <th>Business Date</th>
                <th>Subledger Total</th>
                <th>GL Control Balance</th>
                <th>Variance</th>
                <th>Status</th>
                <th>Reconciled At</th>
              </tr>
            </thead>
            <tbody>
              @for (run of adminService.reconciliationRuns(); track run.id) {
                <tr>
                  <td class="font-mono">{{ run.runReference }}</td>
                  <td>
                    <span class="badge badge-primary">{{ run.reconType }}</span>
                  </td>
                  <td class="font-mono">{{ run.businessDate }}</td>
                  <td class="font-mono amount text-credit">
                    {{ run.subledgerTotal | currencyMinor }}
                  </td>
                  <td class="font-mono amount text-credit">
                    {{ run.glBalanceTotal | currencyMinor }}
                  </td>
                  <td class="font-mono amount" [class.text-debit]="run.discrepancyAmount > 0">
                    {{ run.discrepancyAmount | currencyMinor }}
                  </td>
                  <td><app-status-badge [status]="run.status"></app-status-badge></td>
                  <td class="text-muted">{{ run.reconciledAt | date: 'short' }}</td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      </section>

      <!-- Discrepancy Queue & Settlement -->
      <section class="discrepancies-section card">
        <h2>Discrepancies & Resolution Queue</h2>
        <div class="table-container">
          <table class="data-table">
            <thead>
              <tr>
                <th>Account # / Identifier</th>
                <th>GL Code</th>
                <th>Variance Amount</th>
                <th>Notes / Investigation Reason</th>
                <th>Resolution Status</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              @for (disc of adminService.discrepancies(); track disc.id) {
                <tr>
                  <td class="font-mono">{{ disc.accountNumber }}</td>
                  <td class="font-mono">{{ disc.glCode }}</td>
                  <td class="font-mono amount text-debit">
                    {{ disc.varianceAmount | currencyMinor }}
                  </td>
                  <td>{{ disc.notes }}</td>
                  <td>
                    <app-status-badge
                      [status]="disc.resolved ? 'RESOLVED' : 'VARIANCE_DETECTED'"
                    ></app-status-badge>
                  </td>
                  <td>
                    @if (!disc.resolved) {
                      <button
                        type="button"
                        class="btn btn-primary btn-sm"
                        (click)="resolve(disc.id)"
                      >
                        ✓ Settle Variance
                      </button>
                    } @else {
                      <span class="text-muted">Settled</span>
                    }
                  </td>
                </tr>
              } @empty {
                <tr>
                  <td colspan="6" class="empty-cell">
                    ✓ Clean ledger: Zero outstanding reconciliation discrepancies.
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      </section>
    </div>
  `,
  styles: [
    `
      .recon-workbench-container {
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

      .header-actions {
        display: flex;
        gap: 0.75rem;
      }

      .feedback-banner {
        padding: 0.75rem 1rem;
        background-color: var(--cbs-primary-100);
        color: var(--cbs-primary-500);
        border-radius: 0.375rem;
        font-weight: 600;
        margin-bottom: 1.5rem;
      }

      .runs-section,
      .discrepancies-section {
        margin-bottom: 1.5rem;

        h2 {
          font-size: 1.125rem;
          font-weight: 600;
          margin-bottom: 1rem;
        }
      }

      .btn-sm {
        padding: 0.25rem 0.625rem;
        font-size: 0.75rem;
      }

      .empty-cell {
        text-align: center;
        padding: 2rem;
        color: var(--cbs-success-500);
        font-weight: 600;
      }
    `,
  ],
})
export class ReconWorkbenchComponent {
  readonly adminService = inject(AdminService);
  readonly actionFeedback = signal<string | null>(null);

  triggerRecon(type: 'SUBLEDGER_TO_GL' | 'CASH_TILL_TO_GL'): void {
    const run = this.adminService.runReconciliation(type);
    this.actionFeedback.set(
      `Reconciliation run ${run.runReference} completed with status: ${run.status}.`,
    );
  }

  resolve(id: number): void {
    this.adminService.resolveDiscrepancy(id);
    this.actionFeedback.set(`Discrepancy #${id} marked as resolved.`);
  }
}
