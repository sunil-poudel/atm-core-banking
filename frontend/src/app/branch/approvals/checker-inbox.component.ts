import { Component, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { TellerService, PendingApprovalRequest } from '../teller.service';
import { AuthService } from '../../core/services/auth.service';
import { CurrencyMinorPipe } from '../../shared/pipes/currency-minor.pipe';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';

@Component({
  selector: 'app-checker-inbox',
  standalone: true,
  imports: [CommonModule, CurrencyMinorPipe, StatusBadgeComponent],
  template: `
    <div class="checker-inbox-container">
      <div class="page-header">
        <div>
          <h1>Manager Approvals Inbox (Checker)</h1>
          <p class="subtitle">
            Dual-control Maker-Checker review queue enforcing mathematical segregation of duties
            ($Maker \\ne Checker$).
          </p>
        </div>
        <div class="current-user-info">
          <span class="label">Acting Checker:</span>
          <span class="username font-mono">{{ authService.currentUsername() }}</span>
        </div>
      </div>

      @if (actionFeedback()) {
        <div class="feedback-banner" role="status">
          {{ actionFeedback() }}
        </div>
      }

      <div class="table-container">
        <table class="data-table">
          <thead>
            <tr>
              <th>ID</th>
              <th>Operation Type</th>
              <th>Maker User</th>
              <th>Customer / Account</th>
              <th>Amount</th>
              <th>Details</th>
              <th>Status</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            @for (req of requests(); track req.id) {
              <tr>
                <td class="font-mono">#{{ req.id }}</td>
                <td>
                  <span class="badge badge-primary">{{ req.requestType }}</span>
                </td>
                <td class="font-mono">
                  {{ req.makerUsername }}
                  @if (isMaker(req)) {
                    <span class="self-tag">(You)</span>
                  }
                </td>
                <td>{{ req.customerName || req.accountNumber }}</td>
                <td class="font-mono amount">
                  {{ req.requestedAmount ? (req.requestedAmount | currencyMinor) : 'N/A' }}
                </td>
                <td>{{ req.details }}</td>
                <td><app-status-badge [status]="req.status"></app-status-badge></td>
                <td>
                  @if (req.status === 'PENDING') {
                    <div class="actions-cell">
                      <button
                        type="button"
                        class="btn btn-primary btn-sm"
                        [disabled]="isMaker(req)"
                        [title]="
                          isMaker(req)
                            ? 'Dual Control Violation: Maker cannot approve their own request (Maker != Checker)'
                            : 'Approve Request'
                        "
                        (click)="approve(req.id)"
                      >
                        ✓ Approve
                      </button>
                      <button
                        type="button"
                        class="btn btn-danger btn-sm"
                        [disabled]="isMaker(req)"
                        (click)="reject(req.id)"
                      >
                        ✗ Reject
                      </button>
                    </div>
                    @if (isMaker(req)) {
                      <div class="maker-warning">⚠️ Maker cannot approve own request</div>
                    }
                  } @else {
                    <span class="settled-text">Resolved</span>
                  }
                </td>
              </tr>
            } @empty {
              <tr>
                <td colspan="8" class="empty-cell">Inbox zero: No pending approvals in queue.</td>
              </tr>
            }
          </tbody>
        </table>
      </div>
    </div>
  `,
  styles: [
    `
      .checker-inbox-container {
        max-width: 1100px;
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

      .current-user-info {
        display: flex;
        align-items: center;
        gap: 0.5rem;
        font-size: 0.875rem;

        .label {
          color: var(--cbs-text-secondary);
        }

        .username {
          font-weight: 700;
          color: var(--cbs-primary-500);
        }
      }

      .feedback-banner {
        padding: 0.75rem 1rem;
        background-color: var(--cbs-primary-100);
        color: var(--cbs-primary-500);
        border-radius: 0.375rem;
        font-weight: 600;
        margin-bottom: 1rem;
      }

      .self-tag {
        font-size: 0.6875rem;
        color: var(--cbs-warning-500);
        font-weight: 700;
        margin-left: 0.25rem;
      }

      .actions-cell {
        display: flex;
        gap: 0.375rem;
      }

      .btn-sm {
        padding: 0.25rem 0.5rem;
        font-size: 0.75rem;
      }

      .maker-warning {
        font-size: 0.6875rem;
        color: var(--cbs-danger-500);
        font-weight: 600;
        margin-top: 0.25rem;
      }

      .settled-text {
        color: var(--cbs-text-muted);
        font-size: 0.8125rem;
      }

      .empty-cell {
        text-align: center;
        padding: 2rem;
        color: var(--cbs-text-muted);
      }
    `,
  ],
})
export class CheckerInboxComponent {
  private readonly tellerService = inject(TellerService);
  readonly authService = inject(AuthService);

  readonly requests = this.tellerService.pendingApprovals;
  readonly actionFeedback = signal<string | null>(null);

  isMaker(req: PendingApprovalRequest): boolean {
    return req.makerUsername === this.authService.currentUsername();
  }

  approve(requestId: number): void {
    try {
      this.tellerService.approveRequest(requestId, this.authService.currentUsername());
      this.actionFeedback.set(`Request #${requestId} approved successfully.`);
    } catch (err: any) {
      this.actionFeedback.set(`Error: ${err.message}`);
    }
  }

  reject(requestId: number): void {
    try {
      this.tellerService.rejectRequest(
        requestId,
        this.authService.currentUsername(),
        'Rejected by checker',
      );
      this.actionFeedback.set(`Request #${requestId} rejected.`);
    } catch (err: any) {
      this.actionFeedback.set(`Error: ${err.message}`);
    }
  }
}
