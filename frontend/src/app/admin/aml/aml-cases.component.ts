import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { AdminService } from '../admin.service';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';

@Component({
  selector: 'app-aml-cases',
  standalone: true,
  imports: [CommonModule, StatusBadgeComponent],
  template: `
    <div class="aml-cases-container">
      <div class="page-header">
        <div>
          <h1>AML Compliance & Case Manager</h1>
          <p class="subtitle">
            Bank Secrecy Act (BSA) Currency Transaction Reports (CTR), 72h structuring detection &
            sanctions screening.
          </p>
        </div>
        <div>
          <span class="badge badge-warning">FinCEN & OFAC Audited</span>
        </div>
      </div>

      <!-- Compliance Alerts List -->
      <div class="alerts-grid">
        @for (alert of adminService.amlAlerts(); track alert.id) {
          <article class="card alert-card">
            <header class="alert-header">
              <div class="alert-title-row">
                <span class="font-mono alert-ref">{{ alert.alertReference }}</span>
                <span class="badge" [ngClass]="severityClass(alert.severity)">
                  {{ alert.severity }} SEVERITY
                </span>
                <span class="badge badge-primary">{{ alert.alertType }}</span>
              </div>
              <app-status-badge [status]="alert.status"></app-status-badge>
            </header>

            <p class="alert-desc">{{ alert.description }}</p>

            <footer class="alert-footer">
              <span class="alert-date text-muted">
                Detected: {{ alert.detectedAt | date: 'medium' }}
              </span>

              <div class="alert-actions">
                @if (alert.status !== 'ESCALATED' && alert.status !== 'CLOSED_FALSE_POSITIVE') {
                  <button
                    type="button"
                    class="btn btn-danger btn-sm"
                    (click)="adminService.escalateAlert(alert.id)"
                  >
                    🚨 Escalate to SAR
                  </button>
                  <button
                    type="button"
                    class="btn btn-secondary btn-sm"
                    (click)="adminService.dismissAlert(alert.id)"
                  >
                    Dismiss (False Positive)
                  </button>
                } @else {
                  <span class="text-muted status-settled">
                    Case
                    {{ alert.status === 'ESCALATED' ? 'Escalated to FinCEN SAR' : 'Dismissed' }}
                  </span>
                }
              </div>
            </footer>
          </article>
        }
      </div>
    </div>
  `,
  styles: [
    `
      .aml-cases-container {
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

      .alerts-grid {
        display: flex;
        flex-direction: column;
        gap: 1rem;
      }

      .alert-card {
        display: flex;
        flex-direction: column;
        gap: 0.875rem;
        padding: 1.25rem;
      }

      .alert-header {
        display: flex;
        justify-content: space-between;
        align-items: center;
      }

      .alert-title-row {
        display: flex;
        align-items: center;
        gap: 0.5rem;

        .alert-ref {
          font-size: 0.8125rem;
          font-weight: 700;
        }
      }

      .alert-desc {
        font-size: 0.9375rem;
        color: var(--cbs-text-primary);
        line-height: 1.5;
      }

      .alert-footer {
        display: flex;
        justify-content: space-between;
        align-items: center;
        padding-top: 0.75rem;
        border-top: 1px solid var(--cbs-border);
        font-size: 0.75rem;
      }

      .alert-actions {
        display: flex;
        gap: 0.5rem;
      }

      .btn-sm {
        padding: 0.25rem 0.625rem;
        font-size: 0.75rem;
      }

      .status-settled {
        font-weight: 600;
      }

      .badge-critical {
        background-color: var(--cbs-danger-100);
        color: var(--cbs-danger-500);
        font-weight: 700;
      }

      .badge-high {
        background-color: var(--cbs-warning-100);
        color: var(--cbs-warning-500);
        font-weight: 700;
      }
    `,
  ],
})
export class AmlCasesComponent {
  readonly adminService = inject(AdminService);

  severityClass(sev: string): string {
    if (sev === 'CRITICAL') return 'badge-critical';
    if (sev === 'HIGH') return 'badge-high';
    return 'badge-primary';
  }
}
