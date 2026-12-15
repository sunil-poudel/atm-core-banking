import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { AdminService } from '../admin.service';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';

@Component({
  selector: 'app-eod-monitor',
  standalone: true,
  imports: [CommonModule, StatusBadgeComponent],
  template: `
    <div class="eod-monitor-container">
      <div class="page-header">
        <div>
          <h1>End-of-Day (EOD) 12-Stage Batch Pipeline</h1>
          <p class="subtitle">
            Mission-critical batch processing pipeline for business date
            {{ adminService.businessDate() }}.
          </p>
        </div>
        <div class="header-actions">
          <button type="button" class="btn btn-secondary" (click)="adminService.triggerEod()">
            ▶ Run Complete EOD Batch
          </button>
          <button type="button" class="btn btn-primary" (click)="adminService.dayRoll()">
            🌅 Day Roll (Advance Date)
          </button>
        </div>
      </div>

      <!-- Pipeline Status Summary Card -->
      <div class="card status-overview-card">
        <div class="overview-item">
          <span class="label">Business Date (T):</span>
          <span class="value font-mono">{{ adminService.businessDate() }}</span>
        </div>
        <div class="overview-item">
          <span class="label">Batch Run ID:</span>
          <span class="value font-mono">#{{ adminService.eodStatus().batchRunId }}</span>
        </div>
        <div class="overview-item">
          <span class="label">Pipeline Status:</span>
          <app-status-badge [status]="adminService.eodStatus().status"></app-status-badge>
        </div>
        <div class="overview-item">
          <span class="label">Started At:</span>
          <span class="value">{{ adminService.eodStatus().startedAt | date: 'mediumTime' }}</span>
        </div>
      </div>

      <!-- 12-Stage Pipeline Stepper List -->
      <div class="stages-list">
        @for (step of adminService.eodStatus().steps; track step.stepSequence) {
          <article
            class="card stage-card"
            [class.stage-running]="step.status === 'RUNNING'"
            [class.stage-completed]="step.status === 'COMPLETED'"
          >
            <div class="step-seq-circle">
              {{ step.stepSequence }}
            </div>
            <div class="step-info">
              <div class="step-title-row">
                <h3>{{ step.stepName.replace(/_/g, ' ') }}</h3>
                <app-status-badge [status]="step.status"></app-status-badge>
              </div>
              <p class="step-desc">{{ step.description }}</p>
              <div class="step-meta">
                <span class="meta-item">
                  Records Processed:
                  <strong class="font-mono">{{ step.recordsProcessed ?? 0 }}</strong>
                </span>
                @if (step.errorMessage) {
                  <span class="meta-item error-text"> Error: {{ step.errorMessage }} </span>
                }
              </div>
            </div>
            <div class="step-actions">
              @if (step.status === 'FAILED') {
                <button
                  type="button"
                  class="btn btn-secondary btn-sm"
                  (click)="adminService.retryStep(step.stepSequence)"
                >
                  🔄 Retry Step
                </button>
              }
            </div>
          </article>
        }
      </div>
    </div>
  `,
  styles: [
    `
      .eod-monitor-container {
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

      .header-actions {
        display: flex;
        gap: 0.75rem;
      }

      .status-overview-card {
        display: grid;
        grid-template-columns: repeat(4, 1fr);
        gap: 1rem;
        margin-bottom: 1.5rem;
        padding: 1.25rem;

        .overview-item {
          display: flex;
          flex-direction: column;
          gap: 0.25rem;

          .label {
            font-size: 0.75rem;
            color: var(--cbs-text-secondary);
          }

          .value {
            font-weight: 700;
            font-size: 1.125rem;
          }
        }
      }

      .stages-list {
        display: flex;
        flex-direction: column;
        gap: 0.75rem;
      }

      .stage-card {
        display: flex;
        align-items: center;
        gap: 1.25rem;
        padding: 1rem 1.25rem;
        transition: all 0.15s ease;

        &.stage-completed {
          border-left: 4px solid var(--cbs-success-500);
        }

        &.stage-running {
          border-left: 4px solid var(--cbs-warning-500);
          background-color: var(--cbs-surface-variant);
        }
      }

      .step-seq-circle {
        width: 2.25rem;
        height: 2.25rem;
        border-radius: 50%;
        background-color: var(--cbs-primary-100);
        color: var(--cbs-primary-500);
        font-weight: 700;
        display: flex;
        align-items: center;
        justify-content: center;
        font-family: var(--cbs-font-mono);
        font-size: 0.9375rem;
      }

      .step-info {
        flex: 1;

        .step-title-row {
          display: flex;
          align-items: center;
          gap: 0.75rem;
          margin-bottom: 0.25rem;

          h3 {
            font-size: 0.9375rem;
            font-weight: 600;
          }
        }

        .step-desc {
          font-size: 0.8125rem;
          color: var(--cbs-text-secondary);
          margin-bottom: 0.25rem;
        }

        .step-meta {
          display: flex;
          gap: 1rem;
          font-size: 0.75rem;
          color: var(--cbs-text-muted);

          .error-text {
            color: var(--cbs-danger-500);
            font-weight: 600;
          }
        }
      }

      .btn-sm {
        padding: 0.25rem 0.625rem;
        font-size: 0.75rem;
      }
    `,
  ],
})
export class EodMonitorComponent {
  readonly adminService = inject(AdminService);
}
