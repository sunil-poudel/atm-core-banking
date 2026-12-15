import { Component, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { TellerService } from '../teller.service';
import { AuthService } from '../../core/services/auth.service';

@Component({
  selector: 'app-account-wizard',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="account-wizard-container">
      <div class="page-header">
        <h1>Account Opening Wizard (Maker)</h1>
        <p class="subtitle">
          Initiate new customer account opening under dual-control maker-checker protocol.
        </p>
      </div>

      @if (submittedSuccess()) {
        <div class="card success-card" role="status">
          <h2>✅ Maker Request Submitted Successfully</h2>
          <p>
            Account opening request has been queued for Checker authorization. Per segregation of
            duties ($Maker \\ne Checker$), an independent manager must review and approve this
            request.
          </p>
          <button type="button" class="btn btn-primary" (click)="resetForm()">
            Open Another Account
          </button>
        </div>
      } @else {
        <div class="card wizard-card">
          <form (ngSubmit)="submitRequest()">
            <div class="form-group">
              <label for="cif-input">Customer CIF Number</label>
              <input
                id="cif-input"
                type="text"
                class="form-control font-mono"
                placeholder="e.g. CIF-1001"
                [(ngModel)]="cifNumber"
                name="cifNumber"
                required
              />
            </div>

            <div class="form-group">
              <label for="cust-name-input">Customer Full Legal Name</label>
              <input
                id="cust-name-input"
                type="text"
                class="form-control"
                placeholder="e.g. Alice Smith"
                [(ngModel)]="customerName"
                name="customerName"
                required
              />
            </div>

            <div class="form-group">
              <label for="product-select">Deposit Product Type</label>
              <select
                id="product-select"
                class="form-control"
                [(ngModel)]="productCode"
                name="productCode"
              >
                <option value="SAV-01">Regular Savings Account (4.00% APR)</option>
                <option value="CURR-01">Commercial Checking Account (Overdraft Enabled)</option>
                <option value="FD-01">Fixed Term Deposit (6.50% APR, 12 Months)</option>
              </select>
            </div>

            <div class="form-group">
              <label for="mode-select">Operating Mode</label>
              <select
                id="mode-select"
                class="form-control"
                [(ngModel)]="operatingMode"
                name="operatingMode"
              >
                <option value="SINGLE">Single Operating Mode</option>
                <option value="JOINT_EITHER">Joint - Either or Survivor</option>
                <option value="JOINT_BOTH">Joint - Jointly by Both</option>
              </select>
            </div>

            <div class="form-group">
              <label for="initial-dep-input">Initial Opening Deposit ($ USD)</label>
              <input
                id="initial-dep-input"
                type="number"
                min="25"
                step="1"
                class="form-control font-mono"
                [(ngModel)]="initialDeposit"
                name="initialDeposit"
                required
              />
            </div>

            <div class="actions">
              <button type="submit" class="btn btn-primary" [disabled]="!isValid()">
                Submit for Manager Approval (Checker) &rarr;
              </button>
            </div>
          </form>
        </div>
      }
    </div>
  `,
  styles: [
    `
      .account-wizard-container {
        max-width: 700px;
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

      .wizard-card,
      .success-card {
        padding: 1.75rem;
      }

      .success-card {
        display: flex;
        flex-direction: column;
        gap: 1rem;
        border-color: var(--cbs-success-500);

        h2 {
          color: var(--cbs-success-500);
          font-size: 1.25rem;
        }

        p {
          color: var(--cbs-text-secondary);
          font-size: 0.9375rem;
          line-height: 1.5;
        }
      }

      .form-group {
        display: flex;
        flex-direction: column;
        gap: 0.375rem;
        margin-bottom: 1.25rem;

        label {
          font-size: 0.875rem;
          font-weight: 600;
          color: var(--cbs-text-primary);
        }
      }

      .form-control {
        padding: 0.625rem 0.75rem;
        border: 1px solid var(--cbs-border);
        border-radius: 0.375rem;
        background-color: var(--cbs-surface-variant);
        color: var(--cbs-text-primary);
        font-size: 0.9375rem;
        outline: none;

        &:focus {
          border-color: var(--cbs-primary-500);
        }
      }

      .actions {
        margin-top: 1.5rem;
        display: flex;
        justify-content: flex-end;
      }
    `,
  ],
})
export class AccountWizardComponent {
  private readonly tellerService = inject(TellerService);
  private readonly authService = inject(AuthService);

  cifNumber = 'CIF-1001';
  customerName = 'Alice Smith';
  productCode = 'SAV-01';
  operatingMode = 'SINGLE';
  initialDeposit = 500;

  readonly submittedSuccess = signal<boolean>(false);

  isValid(): boolean {
    return (
      this.cifNumber.trim().length > 0 &&
      this.customerName.trim().length > 0 &&
      this.initialDeposit >= 25
    );
  }

  submitRequest(): void {
    if (!this.isValid()) return;

    this.tellerService.submitMakerRequest({
      requestType: 'ACCOUNT_OPENING',
      makerUsername: this.authService.currentUsername(),
      customerName: this.customerName,
      requestedAmount: this.initialDeposit * 100,
      details: `Open ${this.productCode} (${this.operatingMode}) with initial deposit of $${this.initialDeposit.toFixed(2)}`,
    });

    this.submittedSuccess.set(true);
  }

  resetForm(): void {
    this.submittedSuccess.set(false);
  }
}
