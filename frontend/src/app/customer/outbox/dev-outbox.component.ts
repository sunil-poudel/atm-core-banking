import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { CustomerService } from '../customer.service';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';

@Component({
  selector: 'app-dev-outbox',
  standalone: true,
  imports: [CommonModule, StatusBadgeComponent],
  template: `
    <div class="dev-outbox-container">
      <div class="page-header">
        <div>
          <h1>Transactional Outbox & Notifications Inspector</h1>
          <p class="subtitle">
            Live relay capture of SMS alerts, Step-Up OTPs, and asynchronous customer notifications.
          </p>
        </div>
        <div>
          <span class="badge badge-warning">DEVELOPER / TEST CONSOLE</span>
        </div>
      </div>

      <!-- Outbox Messages Table -->
      <div class="table-container card">
        <table class="data-table">
          <thead>
            <tr>
              <th>ID</th>
              <th>Channel</th>
              <th>Recipient</th>
              <th>Subject</th>
              <th>Message Content (With OTP)</th>
              <th>Status</th>
              <th>Dispatched At</th>
            </tr>
          </thead>
          <tbody>
            @for (msg of customerService.devOutbox(); track msg.id) {
              <tr>
                <td class="font-mono">#{{ msg.id }}</td>
                <td>
                  <span
                    class="badge"
                    [class.badge-primary]="msg.channel === 'SMS'"
                    [class.badge-secondary]="msg.channel === 'EMAIL'"
                  >
                    {{ msg.channel }}
                  </span>
                </td>
                <td class="font-mono">{{ msg.recipient }}</td>
                <td>
                  <strong>{{ msg.subject }}</strong>
                </td>
                <td class="msg-body font-mono">{{ msg.messageBody }}</td>
                <td><app-status-badge [status]="msg.status"></app-status-badge></td>
                <td class="text-muted">{{ msg.sentAt | date: 'mediumTime' }}</td>
              </tr>
            }
          </tbody>
        </table>
      </div>
    </div>
  `,
  styles: [
    `
      .dev-outbox-container {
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

      .msg-body {
        font-size: 0.8125rem;
        color: var(--cbs-text-primary);
        max-width: 380px;
        word-break: break-word;
      }
    `,
  ],
})
export class DevOutboxComponent {
  readonly customerService = inject(CustomerService);
}
