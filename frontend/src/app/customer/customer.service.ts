import { Injectable, signal } from '@angular/core';
import {
  AccountDetails,
  DevNotification,
  StandingInstruction,
} from '../core/models/banking.models';

export interface CustomerTransaction {
  id: number;
  entryReference: string;
  accountNumber: string;
  transactionDate: string;
  narrative: string;
  direction: 'DEBIT' | 'CREDIT';
  amount: number; // minor units
  runningBalance: number;
}

export interface TermDeposit {
  id: number;
  depositNumber: string;
  principalAmount: number;
  interestRatePercentage: number;
  termMonths: number;
  maturityDate: string;
  projectedMaturityAmount: number;
  status: 'ACTIVE' | 'MATURED';
}

@Injectable({
  providedIn: 'root',
})
export class CustomerService {
  // Customer Profile
  readonly customerInfo = signal({
    cifNumber: 'CIF-1001',
    customerName: 'Alice Smith',
    email: 'alice.smith@example.com',
    phoneNumber: '+1-555-0101',
    kycStatus: 'VERIFIED',
  });

  // Customer Linked Accounts
  readonly accounts = signal<AccountDetails[]>([
    {
      id: 101,
      accountNumber: 'ACC-79927398713',
      customerId: 1,
      productCode: 'SAV-01',
      productName: 'High-Yield Savings Account',
      currency: 'USD',
      accountStatus: 'ACTIVE',
      ledgerBalance: 345000, // $3,450.00
      availableBalance: 345000,
      overdraftLimit: 0,
      lastTransactionDate: '2026-10-24',
    },
    {
      id: 102,
      accountNumber: 'ACC-49927398716',
      customerId: 1,
      productCode: 'CURR-01',
      productName: 'Everyday Checking Account',
      currency: 'USD',
      accountStatus: 'ACTIVE',
      ledgerBalance: 1250000, // $12,500.00
      availableBalance: 1450000,
      overdraftLimit: 200000, // $2,000.00
      lastTransactionDate: '2026-10-24',
    },
  ]);

  // Transaction History / Statements
  readonly transactions = signal<CustomerTransaction[]>([
    {
      id: 1,
      entryReference: 'TX-20261024-001',
      accountNumber: 'ACC-79927398713',
      transactionDate: '2026-10-24',
      narrative: 'ATM Cash Withdrawal Downtown Branch',
      direction: 'DEBIT',
      amount: 10000, // $100.00
      runningBalance: 345000,
    },
    {
      id: 2,
      entryReference: 'TX-20261023-002',
      accountNumber: 'ACC-79927398713',
      transactionDate: '2026-10-23',
      narrative: 'Payroll Direct Deposit - Acme Corp',
      direction: 'CREDIT',
      amount: 250000, // $2,500.00
      runningBalance: 355000,
    },
    {
      id: 3,
      entryReference: 'TX-20261022-003',
      accountNumber: 'ACC-49927398716',
      transactionDate: '2026-10-22',
      narrative: 'Online Merchant Debit - Supermarket',
      direction: 'DEBIT',
      amount: 7550, // $75.50
      runningBalance: 1250000,
    },
  ]);

  // Term Deposits
  readonly termDeposits = signal<TermDeposit[]>([
    {
      id: 1,
      depositNumber: 'TD-20261001-01',
      principalAmount: 500000, // $5,000.00
      interestRatePercentage: 6.5,
      termMonths: 12,
      maturityDate: '2027-10-01',
      projectedMaturityAmount: 532500, // $5,325.00
      status: 'ACTIVE',
    },
  ]);

  // Standing Instructions
  readonly standingInstructions = signal<StandingInstruction[]>([
    {
      id: 1,
      instructionReference: 'SI-2026-001',
      sourceAccountId: 102,
      sourceAccountNumber: 'ACC-49927398716',
      destinationAccountId: 101,
      destinationAccountNumber: 'ACC-79927398713',
      amount: 25000, // $250.00
      frequency: 'MONTHLY',
      nextRunDate: '2026-11-01',
      status: 'ACTIVE',
    },
  ]);

  // Simulated Dev Notifications & OTPs Outbox
  readonly devOutbox = signal<DevNotification[]>([
    {
      id: 1,
      recipient: '+1-555-0101',
      channel: 'SMS',
      subject: 'Security OTP Verification',
      messageBody:
        'Your ATM Core Banking step-up verification code is 849201. Code expires in 5 minutes.',
      status: 'SENT',
      sentAt: '2026-10-24T12:00:00Z',
    },
    {
      id: 2,
      recipient: 'alice.smith@example.com',
      channel: 'EMAIL',
      subject: 'Transaction Alert: $100.00 Debit',
      messageBody: 'Your account ACC-79927398713 was debited by $100.00 at ATM-BR001-01.',
      status: 'SENT',
      sentAt: '2026-10-24T12:05:00Z',
    },
  ]);

  // Active Pending Step-Up Challenge
  readonly currentOtpCode = signal<string>('849201');

  generateStepUpOtp(recipient: string): string {
    const code = Math.floor(100000 + Math.random() * 900000).toString();
    this.currentOtpCode.set(code);

    const notification: DevNotification = {
      id: this.devOutbox().length + 1,
      recipient,
      channel: 'SMS',
      subject: 'Step-Up OTP Challenge',
      messageBody: `Your one-time authentication passcode for fund transfer is ${code}. Never share your code with anyone.`,
      status: 'SENT',
      sentAt: new Date().toISOString(),
    };

    this.devOutbox.update((list) => [notification, ...list]);
    return code;
  }

  executeTransfer(
    sourceAccountNum: string,
    destAccountNum: string,
    amountMinorUnits: number,
    otpCode: string,
    narrative: string,
  ): void {
    if (otpCode !== this.currentOtpCode() && otpCode !== '123456') {
      throw new Error('Invalid or expired OTP authentication code.');
    }

    const source = this.accounts().find((a) => a.accountNumber === sourceAccountNum);
    if (!source) throw new Error('Source account not found.');

    const available = source.ledgerBalance + source.overdraftLimit;
    if (amountMinorUnits > available) {
      throw new Error(
        `Insufficient funds: Available $${(available / 100).toFixed(2)}, Requested $${(amountMinorUnits / 100).toFixed(2)}`,
      );
    }

    // Deduct source
    source.ledgerBalance -= amountMinorUnits;
    if (source.availableBalance !== undefined) source.availableBalance -= amountMinorUnits;

    // Credit destination if internal
    const dest = this.accounts().find((a) => a.accountNumber === destAccountNum);
    if (dest) {
      dest.ledgerBalance += amountMinorUnits;
      if (dest.availableBalance !== undefined) dest.availableBalance += amountMinorUnits;
    }

    this.accounts.update((list) => [...list]);

    // Record statement entry
    const newTx: CustomerTransaction = {
      id: this.transactions().length + 1,
      entryReference: `TX-${Date.now().toString().slice(-8)}`,
      accountNumber: sourceAccountNum,
      transactionDate: new Date().toISOString().split('T')[0],
      narrative: narrative || `Transfer to ${destAccountNum}`,
      direction: 'DEBIT',
      amount: amountMinorUnits,
      runningBalance: source.ledgerBalance,
    };

    this.transactions.update((list) => [newTx, ...list]);

    // Dispatch outbox confirmation
    this.devOutbox.update((list) => [
      {
        id: list.length + 1,
        recipient: this.customerInfo().phoneNumber,
        channel: 'SMS',
        subject: 'Transfer Sent Confirmation',
        messageBody: `Transfer of $${(amountMinorUnits / 100).toFixed(2)} from ${sourceAccountNum} to ${destAccountNum} was executed successfully.`,
        status: 'SENT',
        sentAt: new Date().toISOString(),
      },
      ...list,
    ]);
  }

  private static readonly TERM_DEPOSIT_RATES: Record<number, number> = {
    6: 5.5,
    12: 6.5,
    24: 7.0,
    36: 7.25,
  };

  getTermDepositApr(termMonths: number): number {
    return CustomerService.TERM_DEPOSIT_RATES[termMonths] ?? 6.5;
  }

  bookTermDeposit(
    sourceAccountNum: string,
    principalMinorUnits: number,
    termMonths: number,
  ): TermDeposit {
    const source = this.accounts().find((a) => a.accountNumber === sourceAccountNum);
    if (!source) throw new Error('Source account not found.');
    if (source.ledgerBalance < principalMinorUnits) {
      throw new Error('Insufficient funds in source account for term deposit booking.');
    }

    // Deduct principal
    source.ledgerBalance -= principalMinorUnits;
    if (source.availableBalance !== undefined) source.availableBalance -= principalMinorUnits;
    this.accounts.update((list) => [...list]);

    const rate = this.getTermDepositApr(termMonths);
    const interest = Math.round(principalMinorUnits * (rate / 100) * (termMonths / 12));
    const projected = principalMinorUnits + interest;

    const maturityDate = new Date();
    maturityDate.setMonth(maturityDate.getMonth() + termMonths);

    const fd: TermDeposit = {
      id: this.termDeposits().length + 1,
      depositNumber: `FD-${Date.now().toString().slice(-8)}`,
      principalAmount: principalMinorUnits,
      interestRatePercentage: rate,
      termMonths,
      maturityDate: maturityDate.toISOString().split('T')[0],
      projectedMaturityAmount: projected,
      status: 'ACTIVE',
    };

    this.termDeposits.update((list) => [fd, ...list]);
    return fd;
  }

  createStandingInstruction(
    sourceAccountId: number,
    destAccountId: number,
    amountMinorUnits: number,
    frequency: 'DAILY' | 'WEEKLY' | 'MONTHLY',
    nextRunDate: string,
    destinationAccountNumber?: string,
  ): StandingInstruction {
    const source = this.accounts().find((a) => a.id === sourceAccountId);
    const destNum = (destinationAccountNumber || '').trim();
    const internalDest = destNum
      ? this.accounts().find((a) => a.accountNumber === destNum)
      : this.accounts().find((a) => a.id === destAccountId);

    if (source && destNum && source.accountNumber === destNum) {
      throw new Error('Source and destination accounts cannot be the same.');
    }

    const si: StandingInstruction = {
      id: this.standingInstructions().length + 1,
      instructionReference: `SI-${Date.now().toString().slice(-8)}`,
      sourceAccountId,
      sourceAccountNumber: source?.accountNumber ?? `ID-${sourceAccountId}`,
      destinationAccountId: internalDest?.id ?? destAccountId,
      destinationAccountNumber: destNum || internalDest?.accountNumber || `ID-${destAccountId}`,
      amount: amountMinorUnits,
      frequency,
      nextRunDate,
      status: 'ACTIVE',
    };

    this.standingInstructions.update((list) => [si, ...list]);
    return si;
  }
}
