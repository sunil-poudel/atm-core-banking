import { Injectable, signal } from '@angular/core';
import { CustomerDetails, AccountDetails, TillDetails } from '../core/models/banking.models';

export interface PendingApprovalRequest {
  id: number;
  requestType: 'ACCOUNT_OPENING' | 'OVERDRAFT_LIMIT' | 'FEE_WAIVER' | 'ACCOUNT_FREEZE';
  makerUsername: string;
  accountNumber?: string;
  customerName?: string;
  requestedAmount?: number;
  details: string;
  status: 'PENDING' | 'APPROVED' | 'REJECTED';
  createdAt: string;
}

export interface DenominationRow {
  denomination: number;
  count: number;
}

@Injectable({
  providedIn: 'root',
})
export class TellerService {
  // Reactive Till State
  readonly till = signal<TillDetails>({
    id: 1,
    branchId: 1,
    tillCode: 'TILL-BR001-01',
    glAccountNumber: '101002',
    currentBalance: 500000, // $5,000.00
    currency: 'USD',
    assignedUserId: 1,
    open: true,
    openedAt: '2026-10-24T08:30:00Z',
  });

  // Mock In-Memory Customer & Account Subledger
  private readonly mockCustomers: CustomerDetails[] = [
    {
      id: 1,
      cifNumber: 'CIF-1001',
      customerType: 'INDIVIDUAL',
      firstName: 'Alice',
      lastName: 'Smith',
      kycStatus: 'VERIFIED',
      email: 'alice.smith@example.com',
      phoneNumber: '+1-555-0101',
      addressLine1: '742 Evergreen Terrace',
      accounts: [
        {
          id: 101,
          accountNumber: 'ACC-79927398713', // Valid Luhn
          customerId: 1,
          productCode: 'SAV-01',
          productName: 'Regular Savings Account',
          currency: 'USD',
          accountStatus: 'ACTIVE',
          ledgerBalance: 345000, // $3,450.00
          availableBalance: 345000,
          overdraftLimit: 0,
          lastTransactionDate: '2026-10-24',
        },
        {
          id: 102,
          accountNumber: 'ACC-49927398716', // Valid Luhn
          customerId: 1,
          productCode: 'CURR-01',
          productName: 'Commercial Checking Account',
          currency: 'USD',
          accountStatus: 'ACTIVE',
          ledgerBalance: 1250000, // $12,500.00
          availableBalance: 1450000,
          overdraftLimit: 200000, // $2,000.00
          lastTransactionDate: '2026-10-24',
        },
      ],
    },
    {
      id: 2,
      cifNumber: 'CIF-1002',
      customerType: 'CORPORATE',
      businessLegalName: 'Acme Corp International',
      kycStatus: 'VERIFIED',
      email: 'finance@acmecorp.local',
      phoneNumber: '+1-555-0202',
      addressLine1: '100 Enterprise Way',
      accounts: [
        {
          id: 103,
          accountNumber: 'ACC-51927398710',
          customerId: 2,
          productCode: 'CURR-01',
          productName: 'Commercial Checking Account',
          currency: 'USD',
          accountStatus: 'ACTIVE',
          ledgerBalance: 8750000, // $87,500.00
          availableBalance: 9750000,
          overdraftLimit: 1000000,
          lastTransactionDate: '2026-10-23',
        },
      ],
    },
  ];

  // In-Memory Pending Approvals for Dual Control (Maker-Checker)
  readonly pendingApprovals = signal<PendingApprovalRequest[]>([
    {
      id: 1,
      requestType: 'ACCOUNT_OPENING',
      makerUsername: 'teller.john',
      customerName: 'Robert Vance',
      requestedAmount: 100000, // $1,000 initial deposit
      details: 'Open High-Yield Savings Account for Robert Vance',
      status: 'PENDING',
      createdAt: '2026-10-24T09:15:00Z',
    },
    {
      id: 2,
      requestType: 'OVERDRAFT_LIMIT',
      makerUsername: 'ops.admin',
      accountNumber: 'ACC-79927398713',
      customerName: 'Alice Smith',
      requestedAmount: 50000, // $500 OD limit
      details: 'Increase Overdraft Limit from $0.00 to $500.00',
      status: 'PENDING',
      createdAt: '2026-10-24T10:00:00Z',
    },
  ]);

  searchCustomers(query: string): CustomerDetails[] {
    const q = (query || '').toLowerCase().trim();
    if (!q) return this.mockCustomers;

    return this.mockCustomers.filter(
      (c) =>
        c.cifNumber.toLowerCase().includes(q) ||
        (c.firstName && c.firstName.toLowerCase().includes(q)) ||
        (c.lastName && c.lastName.toLowerCase().includes(q)) ||
        (c.businessLegalName && c.businessLegalName.toLowerCase().includes(q)) ||
        c.phoneNumber.includes(q),
    );
  }

  getAccountByNumber(accountNumber: string): AccountDetails | null {
    const clean = (accountNumber || '').trim();
    for (const cust of this.mockCustomers) {
      if (cust.accounts) {
        const found = cust.accounts.find((a) => a.accountNumber === clean);
        if (found) return found;
      }
    }
    return null;
  }

  postDeposit(accountNumber: string, amountMinorUnits: number): AccountDetails {
    const acc = this.getAccountByNumber(accountNumber);
    if (!acc) throw new Error('Account not found: ' + accountNumber);
    if (acc.accountStatus !== 'ACTIVE')
      throw new Error('Account is not active: ' + acc.accountStatus);
    if (amountMinorUnits <= 0) throw new Error('Deposit amount must be strictly positive');

    acc.ledgerBalance += amountMinorUnits;
    if (acc.availableBalance !== undefined) {
      acc.availableBalance += amountMinorUnits;
    }
    acc.lastTransactionDate = new Date().toISOString().split('T')[0];

    // Update till physical balance
    this.till.update((t) => ({
      ...t,
      currentBalance: t.currentBalance + amountMinorUnits,
    }));

    return { ...acc };
  }

  postWithdrawal(accountNumber: string, amountMinorUnits: number): AccountDetails {
    const acc = this.getAccountByNumber(accountNumber);
    if (!acc) throw new Error('Account not found: ' + accountNumber);
    if (acc.accountStatus !== 'ACTIVE')
      throw new Error('Account is not active: ' + acc.accountStatus);
    if (amountMinorUnits <= 0) throw new Error('Withdrawal amount must be strictly positive');

    const available = acc.ledgerBalance + acc.overdraftLimit;
    if (amountMinorUnits > available) {
      throw new Error(
        `Insufficient funds: Requested $${(amountMinorUnits / 100).toFixed(2)}, Available $${(available / 100).toFixed(2)}`,
      );
    }

    if (this.till().currentBalance < amountMinorUnits) {
      throw new Error(
        `Till drawer cash insufficient: Available in drawer $${(this.till().currentBalance / 100).toFixed(2)}`,
      );
    }

    acc.ledgerBalance -= amountMinorUnits;
    if (acc.availableBalance !== undefined) {
      acc.availableBalance -= amountMinorUnits;
    }
    acc.lastTransactionDate = new Date().toISOString().split('T')[0];

    this.till.update((t) => ({
      ...t,
      currentBalance: t.currentBalance - amountMinorUnits,
    }));

    return { ...acc };
  }

  openTill(userId: number, startingCashMinorUnits: number): void {
    this.till.set({
      id: 1,
      branchId: 1,
      tillCode: 'TILL-BR001-01',
      glAccountNumber: '101002',
      currentBalance: startingCashMinorUnits,
      currency: 'USD',
      assignedUserId: userId,
      open: true,
      openedAt: new Date().toISOString(),
    });
  }

  closeTill(notes: string): void {
    this.till.update((t) => ({
      ...t,
      open: false,
    }));
  }

  submitMakerRequest(request: Omit<PendingApprovalRequest, 'id' | 'status' | 'createdAt'>): void {
    const newReq: PendingApprovalRequest = {
      ...request,
      id: this.pendingApprovals().length + 1,
      status: 'PENDING',
      createdAt: new Date().toISOString(),
    };
    this.pendingApprovals.update((list) => [newReq, ...list]);
  }

  approveRequest(requestId: number, checkerUsername: string): void {
    const req = this.pendingApprovals().find((r) => r.id === requestId);
    if (!req) throw new Error('Request not found: ' + requestId);
    if (req.makerUsername === checkerUsername) {
      throw new Error(
        `Maker-Checker violation: Maker (${req.makerUsername}) cannot approve their own request!`,
      );
    }

    this.pendingApprovals.update((list) =>
      list.map((r) => (r.id === requestId ? { ...r, status: 'APPROVED' } : r)),
    );
  }

  rejectRequest(requestId: number, checkerUsername: string, reason: string): void {
    const req = this.pendingApprovals().find((r) => r.id === requestId);
    if (!req) throw new Error('Request not found: ' + requestId);
    if (req.makerUsername === checkerUsername) {
      throw new Error(`Maker-Checker violation: Maker cannot reject their own request!`);
    }

    this.pendingApprovals.update((list) =>
      list.map((r) => (r.id === requestId ? { ...r, status: 'REJECTED' } : r)),
    );
  }
}
