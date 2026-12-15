import { Component, inject, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { CustomerService } from '../customer.service';
import { CurrencyMinorPipe } from '../../shared/pipes/currency-minor.pipe';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';

@Component({
  selector: 'app-customer-dashboard',
  standalone: true,
  imports: [CommonModule, RouterLink, CurrencyMinorPipe, StatusBadgeComponent],
  template: `
    <div class="customer-dashboard-container">
      <div class="page-header">
        <div>
          <h1>Welcome back, {{ customer.customerName }}</h1>
          <p class="subtitle">
            Internet Banking Portal & Relationship Overview (CIF: {{ customer.cifNumber }})
          </p>
        </div>
        <div>
          <app-status-badge [status]="customer.kycStatus"></app-status-badge>
        </div>
      </div>

      <!-- Total Relationship Balance Banner Card -->
      <div class="card total-balance-card">
        <div class="balance-details">
          <span class="label">Total Relationship Assets:</span>
          <span class="value font-mono amount text-credit">
            {{ totalRelationshipBalance() | currencyMinor }}
          </span>
          <span class="subtext"
            >Aggregated across all deposit facilities and checking balances.</span
          >
        </div>
        <div class="quick-actions">
          <a routerLink="../transfers" class="btn btn-primary"> 💸 Send Money </a>
          <a routerLink="../deposits" class="btn btn-secondary"> 💰 Book Term Deposit </a>
        </div>
      </div>

      <!-- Accounts Grid -->
      <section class="accounts-section">
        <h2>Your Accounts ({{ customerService.accounts().length }})</h2>
        <div class="accounts-grid">
          @for (acc of customerService.accounts(); track acc.accountNumber) {
            <article class="card account-card">
              <header class="card-header">
                <span class="product-badge">{{ acc.productName }}</span>
                <app-status-badge [status]="acc.accountStatus"></app-status-badge>
              </header>

              <div class="account-body">
                <span class="font-mono account-num">{{ acc.accountNumber }}</span>
                <div class="balance-box">
                  <span class="bal-label">Ledger Balance:</span>
                  <span class="bal-value font-mono amount text-credit">
                    {{ acc.ledgerBalance | currencyMinor: acc.currency }}
                  </span>
                </div>
                @if (acc.overdraftLimit > 0) {
                  <div class="overdraft-info">
                    Approved Overdraft Limit:
                    <strong class="font-mono">{{
                      acc.overdraftLimit | currencyMinor: acc.currency
                    }}</strong>
                  </div>
                }
              </div>

              <footer class="card-footer">
                <a routerLink="../statements" class="card-link"> View Statement &rarr; </a>
              </footer>
            </article>
          }
        </div>
      </section>
    </div>
  `,
  styles: [
    `
      .customer-dashboard-container {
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

      .total-balance-card {
        display: flex;
        justify-content: space-between;
        align-items: center;
        padding: 1.75rem;
        margin-bottom: 2rem;
        background: linear-gradient(135deg, var(--cbs-surface), var(--cbs-primary-50));
        border-left: 4px solid var(--cbs-primary-500);

        .balance-details {
          display: flex;
          flex-direction: column;
          gap: 0.25rem;

          .label {
            font-size: 0.8125rem;
            color: var(--cbs-text-secondary);
            font-weight: 600;
          }

          .value {
            font-size: 2rem;
            font-weight: 800;
          }

          .subtext {
            font-size: 0.75rem;
            color: var(--cbs-text-muted);
          }
        }

        .quick-actions {
          display: flex;
          gap: 0.75rem;
        }
      }

      .accounts-section h2 {
        font-size: 1.125rem;
        font-weight: 700;
        margin-bottom: 1rem;
      }

      .accounts-grid {
        display: grid;
        grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
        gap: 1.25rem;
      }

      .account-card {
        display: flex;
        flex-direction: column;
        gap: 1rem;
        padding: 1.25rem;
      }

      .card-header {
        display: flex;
        justify-content: space-between;
        align-items: center;

        .product-badge {
          font-size: 0.8125rem;
          font-weight: 600;
          color: var(--cbs-text-secondary);
        }
      }

      .account-body {
        display: flex;
        flex-direction: column;
        gap: 0.5rem;

        .account-num {
          font-size: 1rem;
          font-weight: 700;
          letter-spacing: 0.05em;
        }

        .balance-box {
          margin-top: 0.5rem;

          .bal-label {
            display: block;
            font-size: 0.75rem;
            color: var(--cbs-text-secondary);
          }

          .bal-value {
            font-size: 1.5rem;
            font-weight: 800;
          }
        }

        .overdraft-info {
          font-size: 0.75rem;
          color: var(--cbs-warning-500);
        }
      }

      .card-footer {
        border-top: 1px solid var(--cbs-border);
        padding-top: 0.75rem;

        .card-link {
          font-size: 0.8125rem;
          font-weight: 600;
          color: var(--cbs-primary-500);
          text-decoration: none;
        }
      }
    `,
  ],
})
export class CustomerDashboardComponent {
  readonly customerService = inject(CustomerService);
  readonly customer = this.customerService.customerInfo();

  readonly totalRelationshipBalance = computed(() => {
    return this.customerService.accounts().reduce((sum, acc) => sum + acc.ledgerBalance, 0);
  });
}
