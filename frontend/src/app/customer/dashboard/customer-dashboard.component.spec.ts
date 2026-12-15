import { describe, it, expect, beforeEach } from 'vitest';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { CustomerDashboardComponent } from './customer-dashboard.component';
import { CustomerService } from '../customer.service';

describe('CustomerDashboardComponent', () => {
  let component: CustomerDashboardComponent;
  let service: CustomerService;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CustomerDashboardComponent],
      providers: [CustomerService, provideRouter([])],
    }).compileComponents();

    service = TestBed.inject(CustomerService);
    const fixture = TestBed.createComponent(CustomerDashboardComponent);
    component = fixture.componentInstance;
  });

  it('aggregates total relationship balance across all active deposit accounts', () => {
    const expectedTotal = service.accounts().reduce((s, a) => s + a.ledgerBalance, 0);
    expect(component.totalRelationshipBalance()).toBe(expectedTotal);
    expect(expectedTotal).toBeGreaterThan(0);
  });
});
