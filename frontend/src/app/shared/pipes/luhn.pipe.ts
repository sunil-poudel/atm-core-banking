import { Pipe, PipeTransform } from '@angular/core';

export function validateLuhn(val: string): boolean {
  const sanitized = (val || '').replace(/\D/g, '');
  if (!sanitized || sanitized.length < 2) return false;

  let sum = 0;
  let alternate = false;

  for (let i = sanitized.length - 1; i >= 0; i--) {
    let n = parseInt(sanitized.charAt(i), 10);
    if (alternate) {
      n *= 2;
      if (n > 9) {
        n = (n % 10) + 1;
      }
    }
    sum += n;
    alternate = !alternate;
  }

  return sum % 10 === 0;
}

@Pipe({
  name: 'luhnValid',
  standalone: true,
})
export class LuhnPipe implements PipeTransform {
  transform(value: string | null | undefined): boolean {
    if (!value) return false;
    return validateLuhn(value);
  }
}
