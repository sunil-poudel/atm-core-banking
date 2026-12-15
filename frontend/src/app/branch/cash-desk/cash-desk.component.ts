import { Component, inject, signal, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { TellerService } from '../teller.service';
import { AccountDetails } from '../../core/models/banking.models';
import { CurrencyMinorPipe } from '../../shared/pipes/currency-minor.pipe';
import { validateLuhn } from '../../shared/pipes/luhn.pipe';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';
import { ErrorBannerComponent } from '../../shared/components/error-banner/error-banner.component';

type OperationType = 'DEPOSIT' | 'WITHDRAWAL';

@Component({
  selector: 'app-cash-desk',
  standalone: true,
  imports: [
    CommonModule,
    FormsModule,
    CurrencyMinorPipe,
    StatusBadgeComponent,
    ErrorBannerComponent,
  ],
  template: `
    <div class="cash-desk-container">
      <div class="page-header">
        <h1>Cash Desk (Deposit & Withdrawal)</h1>
        <p class="subtitle">
          Process real-time cash desk counter transactions with Luhn verification and instant ledger
          posting.
        </p>
      </div>

      <app-error-banner
        [errorMessage]="errorMessage()"
        [errorCode]="errorCode()"
      ></app-error-banner>

      @if (successMessage()) {
        <div class="success-banner" role="status">✅ {{ successMessage() }}</div>
      }

      <div class="cash-desk-grid">
        <!-- Account Lookup & Verification Form -->
        <div class="card lookup-card">
          <h2>1. Account Lookup & Verification</h2>

          <div class="form-group">
            <label for="acc-num-input">Account Number</label>
            <div class="input-with-validation">
              <input
                id="acc-num-input"
                type="text"
                class="form-control font-mono"
                placeholder="e.g. ACC-79927398713"
                [ngModel]="accountNumberInput()"
                (ngModelChange)="onAccountNumberChange($event)"
              />
              @if (accountNumberInput()) {
                <span
                  class="luhn-indicator"
                  [class.valid]="isLuhnValid()"
                  [class.invalid]="!isLuhnValid()"
                  [title]="isLuhnValid() ? 'Luhn Check Digit Valid' : 'Invalid Luhn Check Digit'"
                >
                  {{ isLuhnValid() ? '✓ Luhn Valid' : '✗ Luhn Check Failed' }}
                </span>
              }
            </div>
            <p class="hint">Try sample: ACC-79927398713 or ACC-49927398716</p>
          </div>

          @if (account()) {
            <div class="verified-account-box">
              <div class="acc-row">
                <span class="label">Product:</span>
                <span class="value">{{ account()!.productName }}</span>
              </div>
              <div class="acc-row">
                <span class="label">Status:</span>
                <app-status-badge [status]="account()!.accountStatus"></app-status-badge>
              </div>
              <div class="acc-row">
                <span class="label">Current Ledger Balance:</span>
                <span class="value font-mono amount text-credit">
                  {{ account()!.ledgerBalance | currencyMinor: account()!.currency }}
                </span>
              </div>
              @if (account()!.overdraftLimit > 0) {
                <div class="acc-row">
                  <span class="label">Overdraft Facility:</span>
                  <span class="value font-mono amount">
                    {{ account()!.overdraftLimit | currencyMinor: account()!.currency }}
                  </span>
                </div>
              }
            </div>
          }
        </div>

        <!-- Cash Posting Operation Form -->
        <div class="card operation-card">
          <h2>2. Post Cash Transaction</h2>

          <!-- Tab Toggle: Deposit / Withdrawal -->
          <div class="operation-tabs">
            <button
              type="button"
              class="tab-btn"
              [class.active]="opType() === 'DEPOSIT'"
              (click)="setOpType('DEPOSIT')"
            >
              📥 Cash Deposit
            </button>
            <button
              type="button"
              class="tab-btn"
              [class.active]="opType() === 'WITHDRAWAL'"
              (click)="setOpType('WITHDRAWAL')"
            >
              📤 Cash Withdrawal
            </button>
          </div>

          <div class="form-group">
            <label for="amount-input">Amount ($ USD)</label>
            <input
              id="amount-input"
              type="number"
              min="0.01"
              step="0.01"
              class="form-control font-mono amount-input"
              placeholder="0.00"
              [ngModel]="amountDollars()"
              (ngModelChange)="onAmountChange($event)"
              [disabled]="!account()"
            />
          </div>

          <!-- Anticipated New Balance Display -->
          @if (account()) {
            <div class="anticipated-balance-box">
              <span class="ant-label">Anticipated Balance After Transaction:</span>
              <span
                class="ant-value font-mono amount"
                [class.text-credit]="anticipatedBalance() >= 0"
                [class.text-debit]="anticipatedBalance() < 0"
              >
                {{ anticipatedBalance() | currencyMinor: account()!.currency }}
              </span>

              @if (isOverdrawing()) {
                <p class="overdraft-warning">
                  ⚠️ This withdrawal utilizes approved overdraft credit facility.
                </p>
              }
            </div>
          }

          <div class="actions">
            <button
              type="button"
              class="btn btn-primary submit-btn"
              [disabled]="!canSubmit()"
              (click)="executeTransaction()"
            >
              {{ opType() === 'DEPOSIT' ? 'Post Deposit to Ledger' : 'Authorize Withdrawal' }}
            </button>
          </div>
        </div>
      </div>
    </div>
  `,
  styles: [
    `
      .cash-desk-container {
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

      .success-banner {
        padding: 0.875rem 1rem;
        background-color: var(--cbs-success-100);
        border: 1px solid var(--cbs-success-500);
        color: var(--cbs-success-500);
        border-radius: 0.5rem;
        font-weight: 600;
        margin-bottom: 1.25rem;
      }

      .cash-desk-grid {
        display: grid;
        grid-template-columns: 1fr 1fr;
        gap: 1.5rem;
      }

      .lookup-card h2,
      .operation-card h2 {
        font-size: 1.125rem;
        font-weight: 600;
        margin-bottom: 1.25rem;
        color: var(--cbs-text-primary);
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

        .hint {
          font-size: 0.75rem;
          color: var(--cbs-text-muted);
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

      .input-with-validation {
        position: relative;
        display: flex;
        align-items: center;

        input {
          width: 100%;
          padding-right: 7.5rem;
        }

        .luhn-indicator {
          position: absolute;
          right: 0.5rem;
          font-size: 0.6875rem;
          font-weight: 700;
          padding: 0.2rem 0.4rem;
          border-radius: 0.25rem;

          &.valid {
            background-color: var(--cbs-success-100);
            color: var(--cbs-success-500);
          }

          &.invalid {
            background-color: var(--cbs-danger-100);
            color: var(--cbs-danger-500);
          }
        }
      }

      .verified-account-box {
        margin-top: 1rem;
        padding: 1rem;
        background-color: var(--cbs-surface-variant);
        border-radius: 0.375rem;
        border: 1px solid var(--cbs-border);
        display: flex;
        flex-direction: column;
        gap: 0.5rem;

        .acc-row {
          display: flex;
          justify-content: space-between;
          font-size: 0.875rem;

          .label {
            color: var(--cbs-text-secondary);
          }

          .value {
            font-weight: 600;
          }
        }
      }

      .operation-tabs {
        display: flex;
        gap: 0.5rem;
        margin-bottom: 1.25rem;

        .tab-btn {
          flex: 1;
          padding: 0.625rem;
          border: 1px solid var(--cbs-border);
          border-radius: 0.375rem;
          background-color: var(--cbs-surface-variant);
          color: var(--cbs-text-secondary);
          font-weight: 600;
          cursor: pointer;
          transition: all 0.15s ease;

          &.active {
            background-color: var(--cbs-primary-100);
            color: var(--cbs-primary-500);
            border-color: var(--cbs-primary-500);
          }
        }
      }

      .amount-input {
        font-size: 1.25rem;
        font-weight: 700;
      }

      .anticipated-balance-box {
        padding: 0.875rem;
        background-color: var(--cbs-surface-variant);
        border-radius: 0.375rem;
        margin-bottom: 1.25rem;
        display: flex;
        flex-direction: column;
        gap: 0.375rem;

        .ant-label {
          font-size: 0.75rem;
          color: var(--cbs-text-secondary);
        }

        .ant-value {
          font-size: 1.25rem;
          font-weight: 700;
        }

        .overdraft-warning {
          font-size: 0.75rem;
          color: var(--cbs-warning-500);
          font-weight: 600;
        }
      }

      .submit-btn {
        width: 100%;
        padding: 0.75rem;
        font-size: 1rem;
      }
    `,
  ],
})
export class CashDeskComponent {
  private readonly tellerService = inject(TellerService);

  readonly accountNumberInput = signal<string>('ACC-79927398713');
  readonly account = signal<AccountDetails | null>(null);
  readonly opType = signal<OperationType>('DEPOSIT');
  readonly amountDollars = signal<number>(100);
  readonly errorMessage = signal<string | null>(null);
  readonly errorCode = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);

  readonly isLuhnValid = computed(() => {
    return validateLuhn(this.accountNumberInput());
  });

  readonly amountMinorUnits = computed(() => {
    const d = this.amountDollars();
    return Math.round((Number(d) || 0) * 100);
  });

  readonly anticipatedBalance = computed(() => {
    const acc = this.account();
    if (!acc) return 0;
    const delta = this.opType() === 'DEPOSIT' ? this.amountMinorUnits() : -this.amountMinorUnits();
    return acc.ledgerBalance + delta;
  });

  readonly isOverdrawing = computed(() => {
    return this.opType() === 'WITHDRAWAL' && this.anticipatedBalance() < 0;
  });

  readonly canSubmit = computed(() => {
    return this.account() !== null && this.amountMinorUnits() > 0 && this.isLuhnValid();
  });

  constructor() {
    this.lookupAccount(this.accountNumberInput());
  }

  onAccountNumberChange(num: string): void {
    this.accountNumberInput.set(num);
    this.lookupAccount(num);
  }

  onAmountChange(val: number): void {
    this.amountDollars.set(val);
  }

  setOpType(type: OperationType): void {
    this.opType.set(type);
    this.errorMessage.set(null);
    this.successMessage.set(null);
  }

  lookupAccount(num: string): void {
    this.errorMessage.set(null);
    this.successMessage.set(null);
    const acc = this.tellerService.getAccountByNumber(num);
    this.account.set(acc);
  }

  executeTransaction(): void {
    if (!this.canSubmit()) return;

    this.errorMessage.set(null);
    this.successMessage.set(null);

    const accNum = this.account()!.accountNumber;
    const amount = this.amountMinorUnits();

    try {
      let updated: AccountDetails;
      if (this.opType() === 'DEPOSIT') {
        updated = this.tellerService.postDeposit(accNum, amount);
        this.successMessage.set(
          `Successfully deposited $${(amount / 100).toFixed(2)} to ${accNum}. New balance: $${(updated.ledgerBalance / 100).toFixed(2)}`,
        );
      } else {
        updated = this.tellerService.postWithdrawal(accNum, amount);
        this.successMessage.set(
          `Successfully withdrew $${(amount / 100).toFixed(2)} from ${accNum}. New balance: $${(updated.ledgerBalance / 100).toFixed(2)}`,
        );
      }
      this.account.set(updated);
    } catch (err: any) {
      this.errorMessage.set(err.message || 'Transaction failed');
      this.errorCode.set('INSUFFICIENT_FUNDS_OR_INVALID_OP');
    }
  }
}
