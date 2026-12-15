import { describe, it, expect, beforeEach } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { CustomerService } from './customer.service';

describe('CustomerService & Internet Banking Invariants', () => {
  let service: CustomerService;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(CustomerService);
  });

  it('generates a Step-Up OTP and captures it in the outbox', () => {
    const phone = '+1-555-0101';
    const otp = service.generateStepUpOtp(phone);

    expect(otp).toMatch(/^\d{6}$/);
    expect(service.currentOtpCode()).toBe(otp);

    const latestMsg = service.devOutbox()[0];
    expect(latestMsg.messageBody).toContain(otp);
    expect(latestMsg.recipient).toBe(phone);
  });

  it('rejects fund transfers with invalid OTP codes', () => {
    const src = 'ACC-79927398713';
    const dest = 'ACC-49927398716';

    expect(() => {
      service.executeTransfer(src, dest, 5000, '000000', 'Test');
    }).toThrow(/Invalid or expired OTP/);
  });

  it('executes fund transfer with valid OTP and updates ledger balances and statements', () => {
    const src = 'ACC-79927398713';
    const dest = 'ACC-49927398716';

    const initialSrcBal = service.accounts().find((a) => a.accountNumber === src)!.ledgerBalance;
    const initialDestBal = service.accounts().find((a) => a.accountNumber === dest)!.ledgerBalance;

    const amount = 20000; // $200.00
    const otp = service.currentOtpCode();

    service.executeTransfer(src, dest, amount, otp, 'Transfer rent');

    const updatedSrc = service.accounts().find((a) => a.accountNumber === src)!;
    const updatedDest = service.accounts().find((a) => a.accountNumber === dest)!;

    expect(updatedSrc.ledgerBalance).toBe(initialSrcBal - amount);
    expect(updatedDest.ledgerBalance).toBe(initialDestBal + amount);

    const latestTx = service.transactions()[0];
    expect(latestTx.amount).toBe(amount);
    expect(latestTx.direction).toBe('DEBIT');
  });

  it('books a term deposit deducting principal and projecting maturity interest', () => {
    const src = 'ACC-79927398713';
    const initialBal = service.accounts().find((a) => a.accountNumber === src)!.ledgerBalance;

    const principal = 100000; // $1,000.00
    const fd = service.bookTermDeposit(src, principal, 12);

    expect(fd).toBeDefined();
    expect(fd.principalAmount).toBe(principal);
    expect(fd.projectedMaturityAmount).toBeGreaterThan(principal);

    const updatedSrc = service.accounts().find((a) => a.accountNumber === src)!;
    expect(updatedSrc.ledgerBalance).toBe(initialBal - principal);
  });

  it('applies tenure-specific APR rates when booking term deposits', () => {
    const src = 'ACC-79927398713';
    const fd6 = service.bookTermDeposit(src, 100000, 6);
    expect(fd6.interestRatePercentage).toBe(5.5);
    expect(fd6.projectedMaturityAmount).toBe(102750);

    const fd24 = service.bookTermDeposit(src, 100000, 24);
    expect(fd24.interestRatePercentage).toBe(7.0);
    expect(fd24.projectedMaturityAmount).toBe(114000);
  });

  it('creates standing instruction with explicit source and destination accounts', () => {
    const si = service.createStandingInstruction(
      102,
      101,
      50000,
      'MONTHLY',
      '2026-12-01',
      'ACC-51927398710',
    );
    expect(si.sourceAccountNumber).toBe('ACC-49927398716');
    expect(si.destinationAccountNumber).toBe('ACC-51927398710');

    expect(() =>
      service.createStandingInstruction(
        102,
        102,
        50000,
        'MONTHLY',
        '2026-12-01',
        'ACC-49927398716',
      ),
    ).toThrow(/cannot be the same/);
  });
});
