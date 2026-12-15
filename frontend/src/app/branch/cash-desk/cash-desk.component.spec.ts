import { describe, it, expect, beforeEach } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { CashDeskComponent } from './cash-desk.component';
import { TellerService } from '../teller.service';

describe('CashDeskComponent', () => {
  let component: CashDeskComponent;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CashDeskComponent],
      providers: [TellerService],
    }).compileComponents();

    const fixture = TestBed.createComponent(CashDeskComponent);
    component = fixture.componentInstance;
  });

  it('validates Luhn check digit correctly on account input', () => {
    component.onAccountNumberChange('ACC-79927398713');
    expect(component.isLuhnValid()).toBe(true);

    component.onAccountNumberChange('ACC-79927398714');
    expect(component.isLuhnValid()).toBe(false);
  });

  it('computes anticipated balance accurately for deposits and withdrawals', () => {
    component.onAccountNumberChange('ACC-79927398713'); // initial balance 345000 ($3,450.00)
    const initialBalance = component.account()!.ledgerBalance;

    component.setOpType('DEPOSIT');
    component.onAmountChange(100); // $100.00 = 10000 minor units
    expect(component.anticipatedBalance()).toBe(initialBalance + 10000);

    component.setOpType('WITHDRAWAL');
    component.onAmountChange(50); // $50.00 = 5000 minor units
    expect(component.anticipatedBalance()).toBe(initialBalance - 5000);
  });
});
