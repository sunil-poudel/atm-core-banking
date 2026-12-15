import { describe, it, expect } from 'vitest';
import { LuhnPipe, validateLuhn } from './luhn.pipe';

describe('LuhnPipe & validateLuhn', () => {
  const pipe = new LuhnPipe();

  it('validates a correct Luhn sequence', () => {
    // 79927398713 is the standard Luhn test number
    expect(validateLuhn('79927398713')).toBe(true);
    expect(pipe.transform('79927398713')).toBe(true);
  });

  it('rejects an invalid Luhn sequence', () => {
    expect(validateLuhn('79927398714')).toBe(false);
    expect(pipe.transform('79927398714')).toBe(false);
  });

  it('handles null/empty gracefully', () => {
    expect(pipe.transform(null)).toBe(false);
    expect(pipe.transform('')).toBe(false);
  });
});
