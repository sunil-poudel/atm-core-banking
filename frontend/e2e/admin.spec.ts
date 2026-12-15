import { test, expect } from '@playwright/test';

test.describe('Back-Office Operations Application (/admin)', () => {
  test('EOD batch pipeline displays 12 sequential stages', async ({ page }) => {
    await page.goto('/admin/eod');

    await expect(page.locator('h1')).toContainText(/End-of-Day/i);
    const stages = page.locator('.stage-card');
    await expect(stages).toHaveCount(12);
  });

  test('financial reports displays balanced Trial Balance and Balance Sheet', async ({ page }) => {
    await page.goto('/admin/reports');

    // Trial balance tab is default
    const tbBadge = page.locator('.badge-success');
    await expect(tbBadge).toContainText(/BALANCED/i);

    // Switch to Balance Sheet
    const bsTab = page.locator('button.tab-btn:has-text("Statutory Balance Sheet")');
    await bsTab.click();

    await expect(page.locator('h2:has-text("Statutory Balance Sheet")')).toBeVisible();
    await expect(page.locator('.badge-success')).toContainText(/Equation Verified/i);
  });
});
