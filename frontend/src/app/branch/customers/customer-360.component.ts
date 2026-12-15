import { Component, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { TellerService } from '../teller.service';
import { CustomerDetails } from '../../core/models/banking.models';
import { CurrencyMinorPipe } from '../../shared/pipes/currency-minor.pipe';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';

@Component({
  selector: 'app-customer-360',
  standalone: true,
  imports: [CommonModule, FormsModule, CurrencyMinorPipe, StatusBadgeComponent],
  template: `
    <div class="customer-360-container">
      <div class="page-header">
        <h1>Customer 360 View</h1>
        <p class="subtitle">
          Search relationship profile, KYC status, and linked subledger accounts.
        </p>
      </div>

      <!-- Search Bar -->
      <div class="search-card card">
        <label for="cust-search" class="sr-only">Search Customers</label>
        <div class="search-input-wrapper">
          <span class="search-icon">🔍</span>
          <input
            id="cust-search"
            type="text"
            class="search-input"
            placeholder="Search by CIF Number, Name, or Phone..."
            [ngModel]="searchQuery()"
            (ngModelChange)="onSearch($event)"
          />
        </div>
      </div>

      <!-- Customer Results Grid -->
      <div class="results-list">
        @for (customer of customers(); track customer.id) {
          <article class="card customer-card">
            <header class="customer-header">
              <div class="cust-info">
                <span class="avatar">
                  {{ customer.customerType === 'INDIVIDUAL' ? '👤' : '🏢' }}
                </span>
                <div>
                  <h2 class="cust-name">
                    {{
                      customer.customerType === 'INDIVIDUAL'
                        ? customer.firstName + ' ' + customer.lastName
                        : customer.businessLegalName
                    }}
                  </h2>
                  <span class="font-mono cif-badge">{{ customer.cifNumber }}</span>
                </div>
              </div>
              <div class="header-badges">
                <app-status-badge [status]="customer.kycStatus"></app-status-badge>
                <span class="badge badge-primary">{{ customer.customerType }}</span>
              </div>
            </header>

            <div class="cust-details-grid">
              <div>
                <span class="detail-label">Email:</span>
                <span class="detail-value">{{ customer.email }}</span>
              </div>
              <div>
                <span class="detail-label">Phone:</span>
                <span class="detail-value">{{ customer.phoneNumber }}</span>
              </div>
              <div>
                <span class="detail-label">Address:</span>
                <span class="detail-value">{{ customer.addressLine1 }}</span>
              </div>
            </div>

            <!-- Linked Accounts Subledger Table -->
            <div class="accounts-section">
              <h3>Linked Accounts ({{ customer.accounts?.length || 0 }})</h3>
              <div class="table-container">
                <table class="data-table">
                  <thead>
                    <tr>
                      <th>Account Number</th>
                      <th>Product</th>
                      <th>Status</th>
                      <th>Ledger Balance</th>
                      <th>Available Funds</th>
                    </tr>
                  </thead>
                  <tbody>
                    @for (acc of customer.accounts; track acc.accountNumber) {
                      <tr>
                        <td class="font-mono account-num">{{ acc.accountNumber }}</td>
                        <td>{{ acc.productName }}</td>
                        <td><app-status-badge [status]="acc.accountStatus"></app-status-badge></td>
                        <td class="font-mono amount text-credit">
                          {{ acc.ledgerBalance | currencyMinor: acc.currency }}
                        </td>
                        <td class="font-mono amount">
                          {{
                            acc.availableBalance ?? acc.ledgerBalance | currencyMinor: acc.currency
                          }}
                        </td>
                      </tr>
                    }
                  </tbody>
                </table>
              </div>
            </div>
          </article>
        } @empty {
          <div class="card empty-state">
            <p>No customers found matching "{{ searchQuery() }}"</p>
          </div>
        }
      </div>
    </div>
  `,
  styles: [
    `
      .customer-360-container {
        max-width: 1000px;
      }

      .page-header {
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

      .search-card {
        margin-bottom: 1.5rem;
        padding: 0.75rem 1rem;
      }

      .search-input-wrapper {
        display: flex;
        align-items: center;
        gap: 0.75rem;
      }

      .search-icon {
        font-size: 1.25rem;
      }

      .search-input {
        flex: 1;
        border: none;
        background: transparent;
        font-size: 1rem;
        color: var(--cbs-text-primary);
        outline: none;
      }

      .results-list {
        display: flex;
        flex-direction: column;
        gap: 1.5rem;
      }

      .customer-card {
        display: flex;
        flex-direction: column;
        gap: 1.25rem;
      }

      .customer-header {
        display: flex;
        justify-content: space-between;
        align-items: center;
        border-bottom: 1px solid var(--cbs-border);
        padding-bottom: 1rem;
      }

      .cust-info {
        display: flex;
        align-items: center;
        gap: 0.75rem;

        .avatar {
          font-size: 2rem;
        }

        .cust-name {
          font-size: 1.25rem;
          font-weight: 700;
          color: var(--cbs-text-primary);
        }

        .cif-badge {
          font-size: 0.75rem;
          color: var(--cbs-text-muted);
        }
      }

      .header-badges {
        display: flex;
        gap: 0.5rem;
      }

      .cust-details-grid {
        display: grid;
        grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
        gap: 1rem;
        font-size: 0.875rem;

        .detail-label {
          display: block;
          color: var(--cbs-text-secondary);
          font-size: 0.75rem;
        }

        .detail-value {
          font-weight: 500;
        }
      }

      .accounts-section h3 {
        font-size: 1rem;
        font-weight: 600;
        margin-bottom: 0.75rem;
      }

      .empty-state {
        text-align: center;
        padding: 3rem;
        color: var(--cbs-text-secondary);
      }

      .sr-only {
        position: absolute;
        width: 1px;
        height: 1px;
        padding: 0;
        margin: -1px;
        overflow: hidden;
        clip: rect(0, 0, 0, 0);
        border: 0;
      }
    `,
  ],
})
export class Customer360Component {
  private readonly tellerService = inject(TellerService);

  readonly searchQuery = signal<string>('');
  readonly customers = signal<CustomerDetails[]>(this.tellerService.searchCustomers(''));

  onSearch(query: string): void {
    this.searchQuery.set(query);
    this.customers.set(this.tellerService.searchCustomers(query));
  }
}
