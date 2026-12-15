import { Component, input } from '@angular/core';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-skeleton-loader',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="skeleton-wrapper" [style.height]="height()" [style.width]="width()">
      <div class="skeleton-shimmer"></div>
    </div>
  `,
  styles: [
    `
      .skeleton-wrapper {
        background-color: var(--cbs-surface-variant);
        border-radius: 0.375rem;
        overflow: hidden;
        position: relative;
      }

      .skeleton-shimmer {
        width: 100%;
        height: 100%;
        background: linear-gradient(
          90deg,
          transparent 0%,
          rgba(255, 255, 255, 0.2) 50%,
          transparent 100%
        );
        animation: shimmer 1.5s infinite;
      }

      @keyframes shimmer {
        0% {
          transform: translateX(-100%);
        }
        100% {
          transform: translateX(100%);
        }
      }
    `,
  ],
})
export class SkeletonLoaderComponent {
  readonly height = input<string>('1.5rem');
  readonly width = input<string>('100%');
}
