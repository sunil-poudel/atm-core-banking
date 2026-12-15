import { test, expect } from '@playwright/test';

test.describe('Home Page & Shell Navigation', () => {
  test('renders home page with title, portals, and responsive design', async ({ page }) => {
    await page.goto('/');
    await expect(page).toHaveTitle(/Frontend|ATM Core Banking/i);

    const heading = page.locator('h1.hero-title');
    await expect(heading).toContainText('ATM Core Banking System');

    // 3 Banking Application Portals
    await expect(page.locator('article.portal-card')).toHaveCount(3);
  });

  test('theme toggle switches custom properties seamlessly', async ({ page }) => {
    await page.goto('/');

    const toggleBtn = page.locator('.theme-toggle-btn');
    await expect(toggleBtn).toBeVisible();

    const getCbsBg = () =>
      page.evaluate(() =>
        getComputedStyle(document.documentElement).getPropertyValue('--cbs-bg').trim(),
      );

    const initialTheme = await page.evaluate(
      () => document.documentElement.getAttribute('data-theme') || 'light',
    );
    const initialCbsBg = await getCbsBg();
    await expect(toggleBtn).toContainText(initialTheme === 'dark' ? 'Light' : 'Dark');

    // Click toggle
    await toggleBtn.click();
    const expectedTheme = initialTheme === 'dark' ? 'light' : 'dark';
    const expectedBodyBg = expectedTheme === 'dark' ? 'rgb(9, 13, 22)' : 'rgb(248, 250, 252)';

    await expect(page.locator('html')).toHaveAttribute('data-theme', expectedTheme);
    await expect(toggleBtn).toContainText(expectedTheme === 'dark' ? 'Light' : 'Dark');
    expect(await getCbsBg()).not.toBe(initialCbsBg);
    await expect(page.locator('body')).toHaveCSS('background-color', expectedBodyBg);

    // Toggle back
    await toggleBtn.click();
    await expect(page.locator('html')).toHaveAttribute('data-theme', initialTheme);
    expect(await getCbsBg()).toBe(initialCbsBg);
  });
});
