import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterOutlet, RouterLink, RouterLinkActive } from '@angular/router';

@Component({
  selector: 'app-teller-shell',
  standalone: true,
  imports: [CommonModule, RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <div class="sub-portal-layout">
      <aside class="sidebar" role="navigation" aria-label="Branch Navigation">
        <div class="sidebar-header">
          <h2>Branch Desk</h2>
          <span class="badge badge-success">Branch #BR001</span>
        </div>
        <nav class="sidebar-menu">
          <a routerLink="shift" routerLinkActive="active" class="menu-item">
            💵 Shift & Till Desk
          </a>
          <a routerLink="customers" routerLinkActive="active" class="menu-item">
            🔍 Customer 360
          </a>
          <a routerLink="cash-desk" routerLinkActive="active" class="menu-item">
            📥 Cash Desk (Deposit/Withdrawal)
          </a>
          <a routerLink="accounts/open" routerLinkActive="active" class="menu-item">
            📝 Open Account (Maker)
          </a>
          <a routerLink="approvals" routerLinkActive="active" class="menu-item">
            ✅ Manager Inbox (Checker)
          </a>
        </nav>
      </aside>

      <main class="content-pane" role="main">
        <router-outlet></router-outlet>
      </main>
    </div>
  `,
  styles: [
    `
      .sub-portal-layout {
        display: flex;
        min-height: calc(100vh - 65px);
      }

      .sidebar {
        width: 260px;
        background-color: var(--cbs-surface);
        border-right: 1px solid var(--cbs-border);
        padding: 1.25rem 1rem;
        display: flex;
        flex-direction: column;
        gap: 1.25rem;
      }

      .sidebar-header {
        display: flex;
        align-items: center;
        justify-content: space-between;

        h2 {
          font-size: 1rem;
          font-weight: 700;
          color: var(--cbs-text-primary);
        }
      }

      .sidebar-menu {
        display: flex;
        flex-direction: column;
        gap: 0.375rem;
      }

      .menu-item {
        display: flex;
        align-items: center;
        gap: 0.625rem;
        padding: 0.625rem 0.75rem;
        border-radius: 0.375rem;
        text-decoration: none;
        font-size: 0.875rem;
        font-weight: 500;
        color: var(--cbs-text-secondary);
        transition: all 0.15s ease;

        &:hover {
          background-color: var(--cbs-surface-variant);
          color: var(--cbs-text-primary);
        }

        &.active {
          background-color: var(--cbs-primary-100);
          color: var(--cbs-primary-500);
          font-weight: 600;
        }
      }

      .content-pane {
        flex: 1;
        padding: 1.5rem 2rem;
        overflow-y: auto;
      }
    `,
  ],
})
export class TellerShellComponent {}
