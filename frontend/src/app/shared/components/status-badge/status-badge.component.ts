import { Component, input, computed } from '@angular/core';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-status-badge',
  standalone: true,
  imports: [CommonModule],
  template: `
    <span class="badge" [ngClass]="badgeClass()" role="status">
      {{ statusText() }}
    </span>
  `,
})
export class StatusBadgeComponent {
  readonly status = input.required<string>();

  readonly statusText = computed(() => {
    return (this.status() || '').replace(/_/g, ' ');
  });

  readonly badgeClass = computed(() => {
    const s = (this.status() || '').toUpperCase();
    if (['ACTIVE', 'COMPLETED', 'BALANCED', 'VERIFIED', 'RESOLVED', 'OPEN'].includes(s)) {
      return 'badge-success';
    }
    if (['FAILED', 'REJECTED', 'CLOSED', 'FROZEN', 'VARIANCE_DETECTED'].includes(s)) {
      return 'badge-danger';
    }
    if (['PENDING', 'RUNNING', 'DRAFT', 'DORMANT', 'INVESTIGATING', 'PAUSED'].includes(s)) {
      return 'badge-warning';
    }
    return 'badge-primary';
  });
}
