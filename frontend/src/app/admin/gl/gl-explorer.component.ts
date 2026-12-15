import { Component, inject, signal, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { AdminService } from '../admin.service';
import { GlAccountDetails } from '../../core/models/banking.models';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';

@Component({
  selector: 'app-gl-explorer',
  standalone: true,
  imports: [CommonModule, FormsModule, StatusBadgeComponent],
  template: `
    <div class="gl-explorer-container">
      <div class="page-header">
        <div>
          <h1>Chart of Accounts & General Ledger Explorer</h1>
          <p class="subtitle">
            Hierarchical General Ledger Chart of Accounts with dual-entry control accounts.
          </p>
        </div>
      </div>

      <!-- Filter Bar -->
      <div class="card filters-card">
        <div class="filter-group">
          <label for="category-filter">Filter by Category:</label>
          <select
            id="category-filter"
            class="form-control"
            [ngModel]="selectedCategory()"
            (ngModelChange)="selectedCategory.set($event)"
          >
            <option value="ALL">All Categories (100000 - 500000)</option>
            <option value="ASSET">Assets (100000)</option>
            <option value="LIABILITY">Liabilities (200000)</option>
            <option value="EQUITY">Equity (300000)</option>
            <option value="REVENUE">Revenue (400000)</option>
            <option value="EXPENSE">Expense (500000)</option>
          </select>
        </div>

        <div class="filter-group">
          <label for="search-filter">Search Account Code / Name:</label>
          <input
            id="search-filter"
            type="text"
            class="form-control"
            placeholder="Search code or description..."
            [ngModel]="searchQuery()"
            (ngModelChange)="searchQuery.set($event)"
          />
        </div>
      </div>

      <!-- GL Accounts Table -->
      <div class="table-container">
        <table class="data-table">
          <thead>
            <tr>
              <th>GL Code</th>
              <th>Account Description</th>
              <th>Category</th>
              <th>Normal Balance</th>
              <th>Parent Code</th>
              <th>Subledger Control</th>
              <th>Status</th>
            </tr>
          </thead>
          <tbody>
            @for (acc of filteredAccounts(); track acc.glCode) {
              <tr>
                <td class="font-mono">{{ acc.glCode }}</td>
                <td class="account-name-cell">
                  <strong>{{ acc.accountName }}</strong>
                </td>
                <td>
                  <span class="category-badge" [ngClass]="acc.category.toLowerCase()">
                    {{ acc.category }}
                  </span>
                </td>
                <td class="font-mono">
                  <span
                    [class.text-credit]="acc.normalBalance === 'CREDIT'"
                    [class.text-debit]="acc.normalBalance === 'DEBIT'"
                  >
                    {{ acc.normalBalance }}
                  </span>
                </td>
                <td class="font-mono text-muted">{{ acc.parentGlCode || '-' }}</td>
                <td>
                  @if (acc.controlAccount) {
                    <span class="badge badge-primary">Control GL</span>
                  } @else {
                    <span class="badge badge-secondary">Detail</span>
                  }
                </td>
                <td>
                  <app-status-badge [status]="acc.active ? 'ACTIVE' : 'CLOSED'"></app-status-badge>
                </td>
              </tr>
            }
          </tbody>
        </table>
      </div>
    </div>
  `,
  styles: [
    `
      .gl-explorer-container {
        max-width: 1050px;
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

      .filters-card {
        display: flex;
        gap: 1.5rem;
        margin-bottom: 1.5rem;
        padding: 1rem 1.25rem;
      }

      .filter-group {
        display: flex;
        flex-direction: column;
        gap: 0.375rem;
        flex: 1;

        label {
          font-size: 0.75rem;
          font-weight: 600;
          color: var(--cbs-text-secondary);
        }
      }

      .form-control {
        padding: 0.5rem 0.75rem;
        border: 1px solid var(--cbs-border);
        border-radius: 0.375rem;
        background-color: var(--cbs-surface-variant);
        color: var(--cbs-text-primary);
        font-size: 0.875rem;
        outline: none;
      }

      .category-badge {
        display: inline-block;
        padding: 0.2rem 0.5rem;
        border-radius: 0.25rem;
        font-size: 0.6875rem;
        font-weight: 700;
        letter-spacing: 0.05em;

        &.asset {
          background-color: var(--cbs-primary-100);
          color: var(--cbs-primary-500);
        }
        &.liability {
          background-color: var(--cbs-warning-100);
          color: var(--cbs-warning-500);
        }
        &.equity {
          background-color: var(--cbs-surface-variant);
          color: var(--cbs-text-primary);
        }
        &.revenue {
          background-color: var(--cbs-success-100);
          color: var(--cbs-success-500);
        }
        &.expense {
          background-color: var(--cbs-danger-100);
          color: var(--cbs-danger-500);
        }
      }

      .account-name-cell strong {
        font-weight: 600;
        color: var(--cbs-text-primary);
      }
    `,
  ],
})
export class GlExplorerComponent {
  private readonly adminService = inject(AdminService);

  readonly selectedCategory = signal<string>('ALL');
  readonly searchQuery = signal<string>('');

  readonly filteredAccounts = computed(() => {
    let list = this.adminService.glAccounts();
    const cat = this.selectedCategory();
    const query = this.searchQuery().toLowerCase().trim();

    if (cat !== 'ALL') {
      list = list.filter((a) => a.category === cat);
    }

    if (query) {
      list = list.filter(
        (a) => a.glCode.includes(query) || a.accountName.toLowerCase().includes(query),
      );
    }

    return list;
  });
}
