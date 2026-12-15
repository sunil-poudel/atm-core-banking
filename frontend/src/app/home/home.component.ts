import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [CommonModule, RouterLink],
  template: `
    <main class="home-container">
      <section class="hero-section">
        <h1 class="hero-title">ATM Core Banking System</h1>
        <p class="hero-subtitle">
          Mission-Critical High-Throughput Core Banking Platform with Append-Only General Ledger,
          Automated Subledger Reconciliation & Dual-Control Maker-Checker Workflows.
        </p>
      </section>

      <section class="portal-grid" aria-label="Banking Application Portals">
        <!-- Branch / Teller Card -->
        <article class="portal-card">
          <div class="portal-icon">🏛️</div>
          <h2>Branch / Teller Desk</h2>
          <p>
            Perform till drawer open/close, vault transfers, cash deposits and withdrawals, Customer
            360 lookup, and Maker-Checker account opening.
          </p>
          <div class="portal-tags">
            <span class="badge badge-primary">Teller Shift</span>
            <span class="badge badge-primary">Cash Desk</span>
            <span class="badge badge-primary">Maker-Checker</span>
          </div>
          <a routerLink="/teller" class="btn btn-primary portal-cta"> Enter Branch Desk &rarr; </a>
        </article>

        <!-- Back-Office / Admin Card -->
        <article class="portal-card">
          <div class="portal-icon">⚙️</div>
          <h2>Back-Office & Operations</h2>
          <p>
            Monitor real-time 12-stage EOD batch pipeline, explore Chart of Accounts, view Trial
            Balance and Balance Sheet, audit reconciliations, and manage AML alerts.
          </p>
          <div class="portal-tags">
            <span class="badge badge-primary">12-Step EOD</span>
            <span class="badge badge-primary">GL Explorer</span>
            <span class="badge badge-primary">Reconciliation</span>
          </div>
          <a routerLink="/admin" class="btn btn-primary portal-cta">
            Enter Operations Desk &rarr;
          </a>
        </article>

        <!-- Customer Portal Card -->
        <article class="portal-card">
          <div class="portal-icon">👤</div>
          <h2>Customer Internet Banking</h2>
          <p>
            Self-service banking portal for checking account balances, initiating internal and ACH
            transfers, booking term deposits, and inspecting developer notifications.
          </p>
          <div class="portal-tags">
            <span class="badge badge-primary">Transfers</span>
            <span class="badge badge-primary">Term Deposits</span>
            <span class="badge badge-primary">Dev Outbox</span>
          </div>
          <a routerLink="/portal" class="btn btn-primary portal-cta">
            Enter Customer Portal &rarr;
          </a>
        </article>
      </section>
    </main>
  `,
  styles: [
    `
      .home-container {
        max-width: 1200px;
        margin: 0 auto;
        padding: 2.5rem 1.5rem;
      }

      .hero-section {
        text-align: center;
        margin-bottom: 3rem;
      }

      .hero-title {
        font-size: 2.25rem;
        font-weight: 800;
        color: var(--cbs-primary-500);
        margin-bottom: 0.75rem;
      }

      .hero-subtitle {
        font-size: 1.125rem;
        color: var(--cbs-text-secondary);
        max-width: 800px;
        margin: 0 auto;
      }

      .portal-grid {
        display: grid;
        grid-template-columns: repeat(auto-fit, minmax(320px, 1fr));
        gap: 1.5rem;
      }

      .portal-card {
        background-color: var(--cbs-surface);
        border: 1px solid var(--cbs-border);
        border-radius: 0.75rem;
        padding: 1.75rem;
        box-shadow: var(--cbs-shadow);
        display: flex;
        flex-direction: column;
        transition:
          transform 0.15s ease,
          box-shadow 0.15s ease;

        &:hover {
          transform: translateY(-2px);
          box-shadow: var(--cbs-shadow-md);
        }

        .portal-icon {
          font-size: 2.5rem;
          margin-bottom: 1rem;
        }

        h2 {
          font-size: 1.25rem;
          font-weight: 700;
          color: var(--cbs-text-primary);
          margin-bottom: 0.5rem;
        }

        p {
          font-size: 0.9375rem;
          color: var(--cbs-text-secondary);
          flex: 1;
          margin-bottom: 1.25rem;
          line-height: 1.5;
        }

        .portal-tags {
          display: flex;
          flex-wrap: wrap;
          gap: 0.375rem;
          margin-bottom: 1.5rem;
        }

        .portal-cta {
          width: 100%;
          text-decoration: none;
        }
      }
    `,
  ],
})
export class HomeComponent {}
