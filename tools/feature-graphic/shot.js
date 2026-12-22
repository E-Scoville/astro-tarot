// Renders index.html to docs/store-assets/feature-graphic-1024x500.png.
// Needs Playwright: npm install playwright && npx playwright install chromium
const path = require('path');
const { pathToFileURL } = require('url');
const { chromium } = require('playwright');
(async () => {
  const browser = await chromium.launch();
  const page = await browser.newPage({ viewport: { width: 1024, height: 500 } });
  page.on('pageerror', e => console.error(e.message));
  await page.goto(pathToFileURL(path.join(__dirname, 'index.html')).href);
  await page.evaluate(() => document.fonts.ready);
  await page.waitForTimeout(300);
  await page.screenshot({ path: path.join(__dirname, '../../docs/store-assets/feature-graphic-1024x500.png') });
  await browser.close();
})();
