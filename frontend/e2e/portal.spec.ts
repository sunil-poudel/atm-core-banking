import { test, expect } from '@playwright/test';

test.describe('Customer Internet Banking Application (/portal)', () => {
  test('dashboard displays customer accounts and relationship balance', async ({ page }) => {
    await page.goto('/portal/dashboard');

    await expect(page.locator('h1')).toContainText(/Welcome back/i);
    await expect(page.locator('.total-balance-card')).toBeVisible();
    await expect(page.locator('.account-card')).toHaveCount(2);
  });

  test('fund transfers triggers Step-Up OTP challenge', async ({ page }) => {
    await page.goto('/portal/transfers');

    await expect(page.locator('h1')).toContainText('Fund Transfers');

    // Click Continue to Verification
    const continueBtn = page.locator('button.submit-btn');
    await expect(continueBtn).toBeEnabled();
    await continueBtn.click();

    // Verify OTP challenge appears
    const otpCard = page.locator('.otp-challenge-card');
    await expect(otpCard).toBeVisible();
    await expect(otpCard).toContainText(/Step-Up Security Challenge Required/i);
  });

  test('term deposits projection updates reactively on principal and tenure changes', async ({
    page,
  }) => {
    await page.goto('/portal/deposits');

    const payoutValue = page.locator('.projection-box .proj-value');
    const subtext = page.locator('.projection-box .proj-subtext');

    await expect(payoutValue).toContainText('$1,065.00');

    await page.locator('#principal-input').fill('3000');
    await expect(payoutValue).toContainText('$3,195.00');
    await expect(subtext).toContainText('$195.00');

    await page.locator('#term-select').selectOption({ label: '6 Months (5.50% APR)' });
    await expect(payoutValue).toContainText('$3,082.50');
    await expect(subtext).toContainText('$82.50');

    await page.locator('#term-select').selectOption({ label: '36 Months (7.25% APR)' });
    await expect(payoutValue).toContainText('$3,652.50');
    await expect(subtext).toContainText('$652.50');
  });

  test('standing instructions lets customer choose source and recipient accounts', async ({
    page,
  }) => {
    await page.goto('/portal/standing-instructions');

    await expect(page.locator('#si-source-select')).toBeVisible();
    await page.locator('#si-dest-input').fill('ACC-51927398710');
    await page.locator('button[type="submit"]').click();

    await expect(page.locator('.si-card table')).toContainText('ACC-51927398710');
  });
});
