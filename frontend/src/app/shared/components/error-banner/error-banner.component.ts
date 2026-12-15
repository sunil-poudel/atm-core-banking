import { Component, input, output } from '@angular/core';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-error-banner',
  standalone: true,
  imports: [CommonModule],
  template: `
    @if (errorMessage()) {
      <div class="error-banner" role="alert" aria-live="assertive">
        <div class="error-icon">⚠️</div>
        <div class="error-content">
          @if (errorCode()) {
            <div class="error-code">RFC 9457 Error [{{ errorCode() }}]</div>
          }
          <div class="error-detail">{{ errorMessage() }}</div>
        </div>
        @if (canRetry()) {
          <button type="button" class="retry-btn" (click)="retry.emit()">Retry</button>
        }
      </div>
    }
  `,
  styles: [
    `
      .error-banner {
        display: flex;
        align-items: center;
        gap: 0.75rem;
        padding: 0.875rem 1rem;
        background-color: var(--cbs-danger-100);
        border: 1px solid var(--cbs-danger-500);
        border-radius: 0.5rem;
        color: var(--cbs-danger-500);
        margin-bottom: 1rem;
      }

      .error-icon {
        font-size: 1.25rem;
      }

      .error-content {
        flex: 1;
      }

      .error-code {
        font-size: 0.75rem;
        font-weight: 700;
        letter-spacing: 0.05em;
        text-transform: uppercase;
        font-family: var(--cbs-font-mono);
      }

      .error-detail {
        font-size: 0.875rem;
        font-weight: 500;
        margin-top: 0.125rem;
      }

      .retry-btn {
        padding: 0.375rem 0.75rem;
        font-size: 0.8125rem;
        font-weight: 600;
        background-color: var(--cbs-danger-500);
        color: #ffffff;
        border: none;
        border-radius: 0.375rem;
        cursor: pointer;

        &:hover {
          filter: brightness(0.9);
        }
      }
    `,
  ],
})
export class ErrorBannerComponent {
  readonly errorMessage = input<string | null>(null);
  readonly errorCode = input<string | null>(null);
  readonly canRetry = input<boolean>(false);
  readonly retry = output<void>();
}
