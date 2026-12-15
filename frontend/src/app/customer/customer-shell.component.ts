import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterOutlet, RouterLink, RouterLinkActive } from '@angular/router';

@Component({
  selector: 'app-customer-shell',
  standalone: true,
  imports: [CommonModule, RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <div class="sub-portal-layout">
      <aside class="sidebar" role="navigation" aria-label="Customer Navigation">
        <div class="sidebar-header">
          <h2>Internet Banking</h2>
          <span class="badge badge-primary">Portal</span>
        </div>
        <nav class="sidebar-menu">
          <a routerLink="dashboard" routerLinkActive="active" class="menu-item">
            📊 Accounts Overview
          </a>
          <a routerLink="statements" routerLinkActive="active" class="menu-item">
            📜 Mini-Statement & History
          </a>
          <a routerLink="transfers" routerLinkActive="active" class="menu-item">
            💸 Fund Transfers
          </a>
          <a routerLink="deposits" routerLinkActive="active" class="menu-item">
            💰 Term Deposits
          </a>
          <a routerLink="standing-instructions" routerLinkActive="active" class="menu-item">
            🔄 Standing Instructions
          </a>
          <a routerLink="outbox" routerLinkActive="active" class="menu-item">
            📬 Dev Outbox & OTPs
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
export class CustomerShellComponent {}
