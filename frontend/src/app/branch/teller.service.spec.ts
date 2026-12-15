import { describe, it, expect, beforeEach } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { TellerService } from './teller.service';

describe('TellerService & Financial Invariants', () => {
  let service: TellerService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(TellerService);
  });

  it('postDeposit increases customer account balance and till cash', () => {
    const accNum = 'ACC-79927398713';
    const initialAcc = service.getAccountByNumber(accNum)!;
    const initialBalance = initialAcc.ledgerBalance;
    const initialTill = service.till().currentBalance;

    const depositAmount = 25000; // $250.00
    const updated = service.postDeposit(accNum, depositAmount);

    expect(updated.ledgerBalance).toBe(initialBalance + depositAmount);
    expect(service.till().currentBalance).toBe(initialTill + depositAmount);
  });

  it('postWithdrawal rejects requests exceeding available balance + overdraft limit', () => {
    const accNum = 'ACC-79927398713'; // Zero overdraft, initial 345000 minor units
    expect(() => {
      service.postWithdrawal(accNum, 99999999);
    }).toThrow(/Insufficient funds/);
  });

  it('enforces Maker != Checker dual control strictly', () => {
    service.submitMakerRequest({
      requestType: 'ACCOUNT_OPENING',
      makerUsername: 'teller.john',
      customerName: 'Bob Vance',
      requestedAmount: 50000,
      details: 'Open savings account',
    });

    const pending = service.pendingApprovals()[0];

    // Attempting to self-approve as maker MUST throw
    expect(() => {
      service.approveRequest(pending.id, 'teller.john');
    }).toThrow(/Maker-Checker violation/);

    // Independent checker approval must succeed
    service.approveRequest(pending.id, 'checker.mary');
    const approved = service.pendingApprovals().find((r) => r.id === pending.id);
    expect(approved?.status).toBe('APPROVED');
  });
});
