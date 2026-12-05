import { defineConfig, devices } from '@playwright/test';
import { defineBddConfig } from 'playwright-bdd';

// BDD_WIP=true runs the @wip @ui scenarios so CI can report them without failing the build.
const wip = process.env.BDD_WIP === 'true';
const run = wip ? 'wip' : 'main';

const testDir = defineBddConfig({
  features: '../features/**/*.feature',
  featuresRoot: '../features',
  steps: 'e2e/steps/**/*.ts',
  tags: wip ? '@ui and @wip' : '@ui and not @wip',
  missingSteps: wip ? 'skip-scenario' : 'fail-on-gen',
  outputDir: `.features-gen/${run}`,
});

export default defineConfig({
  testDir,
  forbidOnly: !!process.env.CI,
  retries: process.env.CI && !wip ? 1 : 0,
  reporter: [['list'], ['html', { outputFolder: `playwright-report/${run}`, open: 'never' }]],
  use: {
    baseURL: 'http://localhost:4173',
    trace: 'on-first-retry',
  },
  projects: [
    { name: 'mobile', use: { ...devices['Pixel 7'] } },
    { name: 'desktop', use: { ...devices['Desktop Chrome'], viewport: { width: 1440, height: 900 } } },
  ],
  webServer: {
    command: 'npm run build && npm run preview -- --port 4173 --strictPort',
    url: 'http://localhost:4173',
    reuseExistingServer: !process.env.CI,
  },
});
