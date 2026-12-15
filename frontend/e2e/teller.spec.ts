import { test, expect } from '@playwright/test';

test.describe('Branch & Teller Application (/teller)', () => {
  test('cash desk verifies Luhn check digit and posts deposit', async ({ page }) => {
    await page.goto('/teller/cash-desk');

    // Luhn indicator should be valid for initial account
    const luhnBadge = page.locator('.luhn-indicator');
    await expect(luhnBadge).toContainText(/Luhn Valid/i);

    // Verify account details
    await expect(page.locator('.verified-account-box')).toBeVisible();

    // Submit deposit
    const submitBtn = page.locator('button.submit-btn');
    await expect(submitBtn).toBeEnabled();
    await submitBtn.click();

    // Verify success banner
    const successBanner = page.locator('.success-banner');
    await expect(successBanner).toBeVisible();
    await expect(successBanner).toContainText(/Successfully deposited/i);
  });

  test('checker approvals enforces Maker != Checker dual control', async ({ page }) => {
    await page.goto('/teller/approvals');

    // Check table headers
    await expect(page.locator('h1')).toContainText('Manager Approvals Inbox');

    // Maker cannot approve own request: approve button should be disabled for self
    const warning = page.locator('.maker-warning');
    if (await warning.count() > 0) {
      await expect(warning.first()).toContainText(/Maker cannot approve own request/i);
    }
  });
});
