import { describe, it, expect } from 'vitest';
import { CurrencyMinorPipe } from './currency-minor.pipe';

describe('CurrencyMinorPipe', () => {
  const pipe = new CurrencyMinorPipe();

  it('transforms 10000 minor units to $100.00', () => {
    expect(pipe.transform(10000)).toBe('$100.00');
  });

  it('transforms 50 minor units to $0.50', () => {
    expect(pipe.transform(50)).toBe('$0.50');
  });

  it('handles 0 minor units properly', () => {
    expect(pipe.transform(0)).toBe('$0.00');
  });

  it('handles null/undefined gracefully', () => {
    expect(pipe.transform(null)).toBe('$0.00');
    expect(pipe.transform(undefined)).toBe('$0.00');
  });
});
