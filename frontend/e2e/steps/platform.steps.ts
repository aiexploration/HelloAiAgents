import { expect } from '@playwright/test';
import { createBdd } from 'playwright-bdd';

// Steps for features/platform/prepwise-is-up.feature
const { When, Then } = createBdd();

When('a visitor opens Prepwise', async ({ page }) => {
  await page.goto('/');
});

Then('they see the Prepwise name', async ({ page }) => {
  await expect(page.getByRole('heading', { level: 1, name: 'Prepwise' })).toBeVisible();
});
