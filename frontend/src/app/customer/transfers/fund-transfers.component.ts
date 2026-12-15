import { Component, inject, signal, computed } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { CustomerService } from '../customer.service';
import { CurrencyMinorPipe } from '../../shared/pipes/currency-minor.pipe';
import { ErrorBannerComponent } from '../../shared/components/error-banner/error-banner.component';

@Component({
  selector: 'app-fund-transfers',
  standalone: true,
  imports: [CommonModule, FormsModule, CurrencyMinorPipe, ErrorBannerComponent],
  template: `
    <div class="fund-transfers-container">
      <div class="page-header">
        <div>
          <h1>Fund Transfers & Remittances</h1>
          <p class="subtitle">
            Internal bank transfers and inter-bank ACH clearance with Step-Up OTP MFA protection.
          </p>
        </div>
      </div>

      <app-error-banner [errorMessage]="errorMessage()"></app-error-banner>

      @if (successMessage()) {
        <div class="success-banner card" role="status">
          <h2>✅ Transfer Executed Successfully</h2>
          <p>{{ successMessage() }}</p>
          <button type="button" class="btn btn-primary" (click)="resetForm()">
            Send Another Transfer
          </button>
        </div>
      } @else {
        <div class="transfer-card card">
          <form (ngSubmit)="initiateTransfer()">
            <div class="form-group">
              <label for="src-select">Source Debit Account</label>
              <select
                id="src-select"
                class="form-control"
                [(ngModel)]="sourceAccountNum"
                name="sourceAccountNum"
                [disabled]="isOtpPromptActive()"
              >
                @for (acc of customerService.accounts(); track acc.accountNumber) {
                  <option [value]="acc.accountNumber">
                    {{ acc.accountNumber }} - {{ acc.productName }} (Available:
                    {{ acc.ledgerBalance | currencyMinor }})
                  </option>
                }
              </select>
            </div>

            <div class="form-group">
              <label for="dest-input">Destination Beneficiary Account Number</label>
              <input
                id="dest-input"
                type="text"
                class="form-control font-mono"
                placeholder="e.g. ACC-49927398716 or external account"
                [(ngModel)]="destAccountNum"
                name="destAccountNum"
                required
                [disabled]="isOtpPromptActive()"
              />
            </div>

            <div class="form-group">
              <label for="amount-input">Transfer Amount ($ USD)</label>
              <input
                id="amount-input"
                type="number"
                min="1"
                step="0.01"
                class="form-control font-mono amount-input"
                placeholder="0.00"
                [(ngModel)]="amountDollars"
                name="amountDollars"
                required
                [disabled]="isOtpPromptActive()"
              />
            </div>

            <div class="form-group">
              <label for="narrative-input">Payment Narrative / Reference</label>
              <input
                id="narrative-input"
                type="text"
                class="form-control"
                placeholder="e.g. Rent payment or invoice #482"
                [(ngModel)]="narrative"
                name="narrative"
                [disabled]="isOtpPromptActive()"
              />
            </div>

            <!-- Step-Up OTP Verification Section -->
            @if (isOtpPromptActive()) {
              <div class="otp-challenge-card card">
                <div class="otp-header">
                  <span class="lock-icon">🔐</span>
                  <div>
                    <h3>Step-Up Security Challenge Required</h3>
                    <p class="otp-desc">
                      A 6-digit one-time passcode was dispatched to
                      {{ customerService.customerInfo().phoneNumber }} (Inspect code in
                      <a routerLink="../outbox" target="_blank">Dev Outbox</a>:
                      <strong class="font-mono text-credit">{{
                        customerService.currentOtpCode()
                      }}</strong
                      >).
                    </p>
                  </div>
                </div>

                <div class="form-group">
                  <label for="otp-input">Enter 6-Digit Passcode</label>
                  <input
                    id="otp-input"
                    type="text"
                    maxlength="6"
                    class="form-control font-mono otp-input"
                    placeholder="••••••"
                    [(ngModel)]="enteredOtp"
                    name="enteredOtp"
                    required
                  />
                </div>

                <div class="otp-actions">
                  <button
                    type="button"
                    class="btn btn-primary"
                    [disabled]="enteredOtp.length < 6"
                    (click)="confirmWithOtp()"
                  >
                    Confirm & Execute Transfer
                  </button>
                  <button type="button" class="btn btn-secondary" (click)="cancelOtp()">
                    Cancel
                  </button>
                </div>
              </div>
            } @else {
              <div class="actions">
                <button
                  type="submit"
                  class="btn btn-primary submit-btn"
                  [disabled]="!isValidTransfer()"
                >
                  Continue to Verification &rarr;
                </button>
              </div>
            }
          </form>
        </div>
      }
    </div>
  `,
  styles: [
    `
      .fund-transfers-container {
        max-width: 650px;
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

      .form-group {
        display: flex;
        flex-direction: column;
        gap: 0.375rem;
        margin-bottom: 1.25rem;

        label {
          font-size: 0.875rem;
          font-weight: 600;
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

      .amount-input {
        font-size: 1.25rem;
        font-weight: 700;
      }

      .otp-challenge-card {
        margin-top: 1.5rem;
        background-color: var(--cbs-surface-variant);
        border: 2px dashed var(--cbs-primary-500);
        padding: 1.25rem;
      }

      .otp-header {
        display: flex;
        gap: 0.75rem;
        margin-bottom: 1rem;

        .lock-icon {
          font-size: 1.5rem;
        }

        h3 {
          font-size: 1rem;
          font-weight: 700;
        }

        .otp-desc {
          font-size: 0.8125rem;
          color: var(--cbs-text-secondary);
        }
      }

      .otp-input {
        letter-spacing: 0.5em;
        text-align: center;
        font-size: 1.25rem;
        font-weight: 700;
      }

      .otp-actions {
        display: flex;
        gap: 0.75rem;
      }

      .success-banner {
        display: flex;
        flex-direction: column;
        gap: 1rem;
        border-color: var(--cbs-success-500);

        h2 {
          color: var(--cbs-success-500);
          font-size: 1.25rem;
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
export class FundTransfersComponent {
  readonly customerService = inject(CustomerService);

  sourceAccountNum = 'ACC-79927398713';
  destAccountNum = 'ACC-49927398716';
  amountDollars = 150;
  narrative = 'Monthly savings transfer';

  readonly isOtpPromptActive = signal<boolean>(false);
  readonly enteredOtp = '';
  readonly errorMessage = signal<string | null>(null);
  readonly successMessage = signal<string | null>(null);

  isValidTransfer(): boolean {
    return (
      this.sourceAccountNum.length > 0 && this.destAccountNum.length > 0 && this.amountDollars > 0
    );
  }

  initiateTransfer(): void {
    if (!this.isValidTransfer()) return;
    this.errorMessage.set(null);

    // Trigger step-up OTP challenge
    const recipient = this.customerService.customerInfo().phoneNumber;
    this.customerService.generateStepUpOtp(recipient);
    this.isOtpPromptActive.set(true);
  }

  confirmWithOtp(): void {
    this.errorMessage.set(null);
    const minorUnits = Math.round(this.amountDollars * 100);

    try {
      this.customerService.executeTransfer(
        this.sourceAccountNum,
        this.destAccountNum,
        minorUnits,
        this.enteredOtp,
        this.narrative,
      );

      this.successMessage.set(
        `Successfully transferred $${this.amountDollars.toFixed(2)} from ${this.sourceAccountNum} to ${this.destAccountNum}.`,
      );
      this.isOtpPromptActive.set(false);
    } catch (err: any) {
      this.errorMessage.set(err.message || 'Transfer failed');
    }
  }

  cancelOtp(): void {
    this.isOtpPromptActive.set(false);
  }

  resetForm(): void {
    this.successMessage.set(null);
    this.errorMessage.set(null);
    this.isOtpPromptActive.set(false);
  }
}
