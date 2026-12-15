import { Pipe, PipeTransform } from '@angular/core';

@Pipe({
  name: 'currencyMinor',
  standalone: true,
})
export class CurrencyMinorPipe implements PipeTransform {
  transform(amountMinorUnits: number | null | undefined, currency: string = 'USD'): string {
    if (amountMinorUnits === null || amountMinorUnits === undefined || isNaN(amountMinorUnits)) {
      return '$0.00';
    }

    const dollars = amountMinorUnits / 100;
    return new Intl.NumberFormat('en-US', {
      style: 'currency',
      currency: currency,
      minimumFractionDigits: 2,
      maximumFractionDigits: 2,
    }).format(dollars);
  }
}
