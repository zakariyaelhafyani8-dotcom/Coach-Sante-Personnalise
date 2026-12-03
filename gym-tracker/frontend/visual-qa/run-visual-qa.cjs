/* Browser visual + responsive QA for CoachSanté frontend.
 * Requires Playwright + axe-core available on NODE_PATH (see visual-qa/README.md).
 */
const fs = require('fs');
const path = require('path');
const { chromium } = require('playwright');
const axePath = require.resolve('axe-core/axe.min.js');

const BASE = process.env.QA_BASE || 'http://127.0.0.1:4200';
const OUT = process.env.QA_OUT || path.join(__dirname, '..', 'artifacts', 'visual-qa');
const AUTH = { email: 'alex@fitness.com', password: 'password123' };

const VIEWPORTS = [
  { label: 'mobile-s', width: 375, height: 812 },
  { label: 'mobile-l', width: 430, height: 932 },
  { label: 'tablet', width: 768, height: 1024 },
  { label: 'desktop', width: 1366, height: 768 },
  { label: 'desktop-hd', width: 1440, height: 900 },
  { label: 'large', width: 1920, height: 1080 },
];

const ROUTES = [
  { module: 'dashboard', path: '/dashboard', auth: true },
  { module: 'workout-dashboard', path: '/workout-dashboard', auth: true },
  { module: 'analytics', path: '/analytics', auth: true },
  { module: 'workouts', path: '/workouts', auth: true },
  { module: 'exercises', path: '/exercises', auth: true },
  { module: 'profile', path: '/profile', auth: true },
  { module: 'coach', path: '/coach', auth: true },
  { module: 'nutrition', path: '/nutrition', auth: true },
  { module: 'nutrition-foods', path: '/nutrition/foods', auth: true },
  { module: 'nutrition-tracking', path: '/nutrition/tracking', auth: true },
  { module: 'nutrition-journal', path: '/nutrition/tracking/journal', auth: true },
  { module: 'nutrition-history', path: '/nutrition/tracking/history', auth: true },
  { module: 'nutrition-goals', path: '/nutrition/tracking/goals', auth: true },
  { module: 'meal-details', path: '/nutrition/tracking/meals/999999', auth: true, expectMissing: true },
  { module: 'lifestyle', path: '/lifestyle', auth: true },
  { module: 'programs', path: '/programs', auth: true },
  { module: 'workout-plans', path: '/workout-plans', auth: true },
  { module: 'progress', path: '/progress', auth: true },
  { module: 'history', path: '/history', auth: true },
  { module: 'settings', path: '/settings', auth: true },
  { module: 'login', path: '/login', auth: false },
  { module: 'register', path: '/register', auth: false },
];

const results = { startedAt: new Date().toISOString(), base: BASE, routes: [], interactions: [], axe: [], issues: [] };

function classify(url) {
  if (/\/api\/ai\//.test(url)) return 'environment:ml-offline';
  if (/^https?:\/\/(fonts\.|cdnjs\.|cdn\.)/.test(url)) return 'environment:external-cdn';
  return 'app';
}

async function loginUI(context) {
  const page = await context.newPage();
  await page.goto(`${BASE}/login`, { waitUntil: 'domcontentloaded' });
  await page.waitForSelector('#login-email', { timeout: 15000 });
  await page.fill('#login-email', AUTH.email);
  await page.fill('#login-password', AUTH.password);
  await Promise.all([
    page.waitForURL('**/dashboard', { timeout: 20000 }),
    page.click('button[type=submit]'),
  ]);
  await page.waitForTimeout(1500);
  const state = await context.storageState();
  await page.close();
  return state;
}

async function collectPage(page, route, viewport) {
  const errors = [];
  const onConsole = (msg) => {
    if (msg.type() === 'error') errors.push({ kind: 'console', text: msg.text() });
  };
  const onPageError = (err) => errors.push({ kind: 'pageerror', text: err.message });
  const onResponse = (res) => {
    if (res.status() >= 400) errors.push({ kind: 'http', status: res.status(), url: res.url(), category: classify(res.url()) });
  };
  const onFailed = (req) => errors.push({ kind: 'requestfailed', url: req.url(), error: req.failure()?.errorText || '', category: classify(req.url()) });
  page.on('console', onConsole);
  page.on('pageerror', onPageError);
  page.on('response', onResponse);
  page.on('requestfailed', onFailed);

  const started = Date.now();
  let navError = null;
  try {
    await page.goto(`${BASE}${route.path}`, { waitUntil: 'domcontentloaded', timeout: 30000 });
    await page.waitForTimeout(500);
    await page.waitForLoadState('networkidle', { timeout: 5000 }).catch(() => {});
    await page.waitForTimeout(1200);
  } catch (e) {
    navError = e.message;
  }

  const meta = await page.evaluate(() => ({
    url: location.pathname,
    title: document.title,
    h1: Array.from(document.querySelectorAll('h1')).map((n) => n.textContent.trim()).filter(Boolean),
    bodyTextLength: (document.body.innerText || '').length,
  })).catch(() => ({ url: '', title: '', h1: [], bodyTextLength: 0 }));

  const overflow = await page.evaluate(() => {
    const vw = window.innerWidth;
    const doc = document.documentElement;
    const body = document.body;
    const scrollWidth = Math.max(doc.scrollWidth, body.scrollWidth);
    const offenders = [];
    if (scrollWidth > vw + 1) {
      for (const el of document.querySelectorAll('body *')) {
        const r = el.getBoundingClientRect();
        if (r.width < 2 || r.height < 2) continue;
        if (r.right <= vw + 1 && r.left >= -1) continue;
        const style = getComputedStyle(el);
        if (style.position === 'fixed') continue;
        if (el.closest('[aria-hidden="true"]')) continue;
        let p = el.parentElement, clipped = false;
        while (p && p !== document.body) {
          const ps = getComputedStyle(p);
          if (['hidden', 'clip', 'auto', 'scroll'].includes(ps.overflowX)) { clipped = true; break; }
          p = p.parentElement;
        }
        if (clipped) continue;
        offenders.push({
          tag: el.tagName.toLowerCase(),
          cls: String(el.className || '').slice(0, 100),
          left: Math.round(r.left), right: Math.round(r.right), width: Math.round(r.width),
        });
        if (offenders.length >= 8) break;
      }
    }
    return { viewport: vw, scrollWidth, hasOverflow: scrollWidth > vw + 1, offenders };
  }).catch(() => ({ viewport: viewport.width, scrollWidth: 0, hasOverflow: false, offenders: [] }));

  const dir = path.join(OUT, route.module);
  fs.mkdirSync(dir, { recursive: true });
  const shot = path.join(dir, `${viewport.width}.png`);
  try {
    await page.screenshot({ path: shot, fullPage: true, animations: 'disabled' });
  } catch (e) {
    errors.push({ kind: 'screenshot', text: e.message });
  }

  page.off('console', onConsole);
  page.off('pageerror', onPageError);
  page.off('response', onResponse);
  page.off('requestfailed', onFailed);

  return {
    route: route.path,
    module: route.module,
    viewport: viewport.label,
    width: viewport.width,
    height: viewport.height,
    durationMs: Date.now() - started,
    navError,
    meta,
    overflow,
    screenshot: path.relative(path.join(__dirname, '..'), shot),
    errors,
  };
}

async function runAxe(page) {
  try {
    await page.addScriptTag({ path: axePath });
    return await page.evaluate(async () => {
      const r = await window.axe.run(document, { runOnly: { type: 'tag', values: ['wcag2a', 'wcag2aa'] } });
      return r.violations.map((v) => ({
        id: v.id, impact: v.impact, help: v.help,
        nodes: v.nodes.slice(0, 5).map((n) => ({ target: n.target, summary: n.failureSummary })),
        count: v.nodes.length,
      }));
    });
  } catch (e) {
    return [{ id: 'axe-error', impact: 'unknown', help: e.message, nodes: [], count: 0 }];
  }
}

async function interactions(browser) {
  const context = await browser.newContext({ viewport: { width: 1440, height: 900 } });
  const page = await context.newPage();
  const out = [];
  const record = (name, ok, detail) => out.push({ name, ok, detail });

  try {
    // login validation (empty)
    await page.goto(`${BASE}/login`, { waitUntil: 'domcontentloaded' });
    await page.waitForSelector('#login-email');
    await page.click('button[type=submit]');
    await page.waitForTimeout(400);
    const emptyError = await page.locator('.alert-error').textContent().catch(() => '');
    record('login-empty-validation', /renseigner/i.test(emptyError || ''), emptyError?.trim());

    // wrong credentials
    await page.fill('#login-email', 'alex@fitness.com');
    await page.fill('#login-password', 'wrong-password');
    await page.click('button[type=submit]');
    await page.waitForTimeout(1500);
    const badError = await page.locator('.alert-error').textContent().catch(() => '');
    record('login-invalid-credentials', !!badError && !/renseigner/i.test(badError), badError?.trim());

    // demo login
    await page.click('.demo-btn');
    await page.waitForURL('**/dashboard', { timeout: 20000 });
    await page.waitForTimeout(1200);
    record('login-demo', page.url().endsWith('/dashboard'), page.url());

    // sidebar collapse
    const before = await page.locator('.sidebar').evaluate((el) => el.getBoundingClientRect().width);
    await page.click('.collapse-btn');
    await page.waitForTimeout(500);
    const after = await page.locator('.sidebar').evaluate((el) => el.getBoundingClientRect().width);
    const stored = await page.evaluate(() => localStorage.getItem('coach_sante_sidebar_collapsed'));
    record('sidebar-collapse', after < before - 50 && stored === 'true', { before, after, stored });
    await page.click('.collapse-btn');
    await page.waitForTimeout(400);

    // notifications popover
    await page.click('button[aria-label^="Notifications"]');
    await page.waitForTimeout(300);
    const notifOpen = await page.locator('.panel-notifications').isVisible().catch(() => false);
    await page.keyboard.press('Escape').catch(() => {});
    record('notifications-open', notifOpen, notifOpen);

    // user menu + profile navigation
    await page.click('.user-trigger');
    await page.waitForTimeout(300);
    const userOpen = await page.locator('.panel-user').isVisible().catch(() => false);
    record('user-menu-open', userOpen, userOpen);
    await page.click('.panel-user a[routerLink="/profile"], .panel-user .menu-link >> text=Mon profil');
    await page.waitForURL('**/profile', { timeout: 10000 }).catch(() => {});
    record('user-menu-profile-nav', page.url().endsWith('/profile'), page.url());

    // sidebar navigation
    await page.goto(`${BASE}/dashboard`, { waitUntil: 'domcontentloaded' });
    await page.waitForTimeout(800);
    await page.click('.nav-link[href="/nutrition"]');
    await page.waitForURL('**/nutrition', { timeout: 10000 }).catch(() => {});
    record('sidebar-nav-nutrition', page.url().endsWith('/nutrition'), page.url());
    const active = await page.locator('.nav-link.active').allTextContents();
    record('sidebar-active-state', active.some((t) => /Nutrition/.test(t)), active);

    // logout
    await page.click('.user-trigger');
    await page.waitForTimeout(250);
    await page.click('.panel-user .menu-link.danger');
    await page.waitForURL('**/login', { timeout: 10000 }).catch(() => {});
    const tokenGone = await page.evaluate(() => localStorage.getItem('gym_auth_token'));
    record('logout', page.url().endsWith('/login') && !tokenGone, { url: page.url(), tokenGone: !tokenGone });

    // register required fields
    await page.goto(`${BASE}/register`, { waitUntil: 'domcontentloaded' });
    await page.waitForTimeout(800);
    const registerInfo = await page.evaluate(() => {
      const inputs = Array.from(document.querySelectorAll('form input, form select'));
      return {
        fields: inputs.length,
        required: inputs.filter((i) => i.required).length,
        labels: Array.from(document.querySelectorAll('form label')).map((l) => l.textContent.trim()).filter(Boolean).length,
        passwordType: document.querySelector('input[name="password"]')?.getAttribute('type'),
      };
    });
    record('register-form', registerInfo.fields >= 6 && registerInfo.labels >= 6 && registerInfo.passwordType === 'password', registerInfo);
  } catch (e) {
    record('interaction-runner', false, e.message);
  }

  // mobile drawer
  try {
    const state = await loginUI(context);
    const mobile = await browser.newContext({ viewport: { width: 375, height: 812 }, storageState: state });
    const mp = await mobile.newPage();
    await mp.goto(`${BASE}/dashboard`, { waitUntil: 'domcontentloaded' });
    await mp.waitForTimeout(1200);
    const menuVisible = await mp.locator('.menu-btn').isVisible();
    await mp.click('.menu-btn');
    await mp.waitForTimeout(500);
    const open = await mp.locator('.sidebar.mobile-open').count();
    const scrim = await mp.locator('.sidebar-scrim').isVisible().catch(() => false);
    await mp.locator('.sidebar-scrim').click({ position: { x: 360, y: 400 } }).catch(() => {});
    await mp.waitForTimeout(500);
    const closed = await mp.locator('.sidebar.mobile-open').count();
    record('mobile-drawer', menuVisible && open === 1 && scrim && closed === 0, { menuVisible, open, scrim, closed });
    await mobile.close();
  } catch (e) {
    record('mobile-drawer', false, e.message);
  }

  await context.close();
  return out;
}

(async () => {
  fs.mkdirSync(OUT, { recursive: true });
  const browser = await chromium.launch();

  // Authenticate once via the real UI.
  const authContext = await browser.newContext({ viewport: { width: 1440, height: 900 } });
  const storageState = await loginUI(authContext);
  await authContext.close();

  const authState = storageState;

  for (const viewport of VIEWPORTS) {
    const context = await browser.newContext({ viewport: { width: viewport.width, height: viewport.height }, storageState: authState });
    const anonContext = await browser.newContext({ viewport: { width: viewport.width, height: viewport.height } });
    for (const route of ROUTES) {
      const page = await (route.auth ? context : anonContext).newPage();
      const r = await collectPage(page, route, viewport);
      results.routes.push(r);
      const appErrors = r.errors.filter((e) => e.category === 'app' && !(route.expectMissing && e.status === 404));
      if (r.overflow.hasOverflow) {
        results.issues.push({ priority: 'P1', type: 'horizontal-overflow', module: route.module, viewport: viewport.label, detail: r.overflow });
      }
      if (appErrors.length) {
        results.issues.push({ priority: 'P1', type: 'app-errors', module: route.module, viewport: viewport.label, detail: appErrors });
      }
      const violations = await runAxe(page);
      results.axe.push({ module: route.module, viewport: viewport.label, violations });
      await page.close();
    }
    await context.close();
    await anonContext.close();
    console.log(`viewport ${viewport.label} (${viewport.width}) done`);
  }

  results.interactions = await interactions(browser);
  await browser.close();

  results.finishedAt = new Date().toISOString();
  results.summary = {
    routes: new Set(results.routes.map((r) => r.route)).size,
    routeRuns: results.routes.length,
    screenshots: results.routes.filter((r) => fs.existsSync(path.join(__dirname, '..', r.screenshot))).length,
    viewports: VIEWPORTS.length,
    horizontalOverflow: results.issues.filter((i) => i.type === 'horizontal-overflow').length,
    appErrorGroups: results.issues.filter((i) => i.type === 'app-errors').length,
    interactionsPassed: results.interactions.filter((i) => i.ok).length,
    interactionsFailed: results.interactions.filter((i) => !i.ok).length,
    axeViolations: results.axe.reduce((n, a) => n + a.violations.filter((v) => ['serious', 'critical'].includes(v.impact)).length, 0),
  };

  fs.writeFileSync(path.join(OUT, 'report.json'), JSON.stringify(results, null, 2));
  console.log(JSON.stringify(results.summary, null, 2));
  console.log(`Report: ${path.join(OUT, 'report.json')}`);
})().catch((e) => { console.error(e); process.exit(1); });
