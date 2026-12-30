'use strict';

const assert = require('node:assert/strict');
const fs = require('node:fs/promises');
const path = require('node:path');
const { chromium } = require('playwright-core');
const [, , mode, origin, output] = process.argv;

assert.equal(mode, 'jar');
assert.match(origin, /^http:\/\/127\.0\.0\.1:\d+$/);
const base = origin + (process.env.NOWJS_TEST_CONTEXT_PATH ?? '');
const url = base + '/adm/hr-dept-user?nowJsApp=true';
const rootSelector = '#nowjs-department-users';
const steps = [];
function step(name) {
    steps.push(name);
    console.log(name);
}

async function login(page, user = process.env.A2UI_TEST_LOGIN, password = process.env.A2UI_TEST_PASSWORD) {
    await page.goto(base + '/adm');
    const form = page.locator('#signin-form');
    await form.locator('input[type=text]').fill(user);
    await form.locator('input[type=password]').fill(password);
    await form.locator('[type=submit]').first().click();
    await page.waitForURL((target) => target.pathname.replace(/\/$/, '') === new URL(base + '/adm').pathname);
    await page.waitForLoadState('networkidle');
}

async function open(page) {
    await page.goto(url);
    const root = page.locator(rootSelector);
    const research = root.locator('select[name=department] option', { hasText: '연구소' });
    await research.waitFor({ state: 'attached' });
    assert.equal(await root.count(), 1);
    assert.equal(await page.locator('now-tree').count(), 0);
    return { root, oid: await research.getAttribute('value') };
}

async function select(page, root, oid) {
    await page.bringToFront();
    await root.locator('select[name=department]').selectOption(oid);
    await root.getByText('조회 결과 6명', { exact: true }).waitFor();
    assert.equal(await root.locator('tbody tr[data-oid]').count(), 6);
}

async function companyFlow(browser) {
    const context = await browser.newContext();
    const first = await context.newPage();
    await login(first);
    const a = await open(first);
    await select(first, a.root, a.oid);
    await a.root.locator('[data-m4-page-size]').selectOption('10');
    await first.evaluate(async () => {
        await window.i18next.changeLanguage('en');
        document.documentElement.setAttribute('data-bs-theme', 'dark');
    });
    await first.waitForFunction(async () => {
        const entries = await new Promise((resolve) => {
            const request = indexedDB.open('nowjs-preferences', 1);
            request.onsuccess = () => {
                const db = request.result;
                const all = db.transaction('preferences').objectStore('preferences').getAll();
                all.onsuccess = () => { resolve(all.result); db.close(); };
            };
        });
        return entries.includes('en') && entries.includes('dark') && entries.includes(10);
    });
    step('company A preference persisted');
    const second = await context.newPage();
    const same = await open(second);
    assert.equal(await same.root.locator('[data-m4-page-size]').inputValue(), '10');
    assert.equal(await second.locator('html').getAttribute('lang'), 'en');
    assert.equal(await second.locator('html').getAttribute('data-bs-theme'), 'dark');

    await second.bringToFront();
    await second.locator('a[href$="/adm/logout"]').first().click();
    await second.locator('#signin-form').waitFor();
    await login(second);
    const returned = await open(second);
    assert.equal(await returned.root.locator('[data-m4-page-size]').inputValue(), '10');
    assert.equal(await second.locator('html').getAttribute('lang'), 'en');
    assert.equal(await second.locator('html').getAttribute('data-bs-theme'), 'dark');
    step('same company user preferences restored after reauthentication');

    await returned.root.locator('[data-member-add]').waitFor();
    let release;
    const delayed = new Promise((resolve) => { release = resolve; });
    let reached;
    const requested = new Promise((resolve) => { reached = resolve; });
    const intercept = async (route) => {
        if (!route.request().postDataJSON()?.query?.startsWith('query NowJsDepartmentUsers(')) return route.continue();
        const response = await route.fetch();
        reached();
        await delayed;
        try { await route.fulfill({ response }); } catch { /* old company */ }
    };
    await second.route('**/graphql', intercept);
    await returned.root.locator('select[name=department]').selectOption(returned.oid);
    await requested;

    const switching = await context.newPage();
    await switching.goto(base + '/adm/logout');
    await switching.locator('#signin-form').waitFor();
    const deniedForm = switching.locator('#signin-form');
    await deniedForm.locator('input[type=text]').fill(process.env.A2UI_TEST_DENIED_LOGIN);
    await deniedForm.locator('input[type=password]').fill(process.env.A2UI_TEST_DENIED_PASSWORD);
    await Promise.all([
        switching.waitForResponse((response) => response.request().method() === 'POST' &&
            new URL(response.url()).pathname.endsWith('/mng/login/process')),
        deniedForm.locator('[type=submit]').first().click(),
    ]);
    const denied = await switching.goto(url);
    assert.equal(await switching.locator(rootSelector).count(), 0);
    assert.ok(denied.status() === 403 || denied.status() === 500 || await switching.locator('#signin-form').count());
    step('company B denied no data');

    await switching.goto(base + '/adm/logout');
    await switching.locator('#signin-form').waitFor();
    await login(switching, process.env.M7_OTHER_LOGIN, process.env.M7_OTHER_PASSWORD);
    const b = await open(switching);
    assert.equal(await b.root.locator('[data-m4-page-size]').inputValue(), '20');
    assert.equal(await switching.locator('html').getAttribute('lang'), 'ko');
    assert.equal(await switching.locator('html').getAttribute('data-bs-theme'), 'light');
    await b.root.locator('select[name=department]').selectOption(b.oid);
    await b.root.getByText('조회 결과 1명', { exact: true }).waitFor();
    assert.equal(await b.root.locator('tbody tr[data-oid]').count(), 1);
    assert.match(await b.root.locator('tbody').innerText(), /회사 B 관리자/);
    assert.doesNotMatch(await b.root.locator('tbody').innerText(), /연구원/);
    release();
    await second.unroute('**/graphql', intercept);
    await second.bringToFront();
    await second.waitForFunction((selector) => document.querySelector(selector)?.dataset.nowjsSession === 'session', rootSelector);
    assert.equal(await returned.root.locator('tbody tr[data-oid]').count(), 0);
    step('company B fresh preferences and data, old A response discarded');

    await fs.writeFile(path.join(output, 'm7-company.json'), JSON.stringify({
        result: 'PASS', steps, previousCompanyRows: 0, companyA: 6, companyB: 1,
    }, null, 2));
}

async function routeFlow(browser) {
    const context = await browser.newContext();
    const page = await context.newPage();
    await login(page);
    const first = await open(page);
    await select(page, first.root, first.oid);
    const job = first.root.locator('input[name=job]');
    await job.fill('joboid05');
    await first.root.locator('button[type=submit][data-message="common.button.search"]').click();
    await first.root.getByText('조회 결과 1명', { exact: true }).waitFor();
    await job.fill('unsaved-filter');
    const studio = first.root.locator('[data-nowjs-studio]');
    await studio.locator('summary').click();
    await studio.locator('input[name=studio-slug]').fill('m7-route-probe');
    await studio.locator('[data-studio-action=new]').click();
    const draft = studio.locator('textarea');
    const draftText = (await draft.inputValue()) + '\n ';
    await draft.fill(draftText);
    let reads = 0;
    page.on('request', (request) => {
        if (request.url().endsWith('/graphql') &&
            request.postDataJSON()?.query?.startsWith('query NowJsDepartmentUsers(')) reads++;
    });
    await page.goto(base + '/adm');
    await page.goBack();
    const root = page.locator(rootSelector);
    await root.getByText('조회 결과 1명', { exact: true }).waitFor();
    await root.locator('[data-nowjs-studio] textarea').waitFor();
    assert.equal(await root.locator('input[name=job]').inputValue(), 'unsaved-filter');
    assert.equal(await root.locator('[data-nowjs-studio] textarea').inputValue(), draftText);
    assert.equal(reads, 1);
    const historyReads = reads;
    step('history restores input and draft once');

    const fresh = await context.newPage();
    const newView = await open(fresh);
    assert.equal(await newView.root.locator('select[name=department]').inputValue(), '');
    assert.equal(await newView.root.locator('[data-nowjs-studio] textarea').inputValue(), '');
    step('new direct route starts fresh');

    await page.route('**/adm/api/a2ui/manage', (route) => route.fulfill({ status: 403, body: '' }));
    await page.reload();
    await page.locator(rootSelector + ' [data-nowjs-studio]').waitFor({state:'attached'});
    await page.waitForFunction(() => document.querySelector('[data-studio-status]')?.textContent.includes('FORBIDDEN'));
    assert.equal(await page.locator('[data-nowjs-studio] textarea').inputValue(), '');
    await page.unroute('**/adm/api/a2ui/manage');
    step('draft permission denied before display');

    await fresh.route('**/dist/app/assets/app-*.js', (route) => route.abort());
    await fresh.goto(url);
    const recovery = fresh.locator('[data-nowjs-recovery]');
    await recovery.waitFor({state:'visible'});
    assert.equal(await fresh.locator('[data-nowjs-studio]').count(), 0);
    await recovery.click();
    await fresh.waitForURL((target) => !target.searchParams.has('nowJsApp'));
    assert.equal(await fresh.locator(rootSelector).count(), 0);
    step('asset failure explicit legacy recovery');
    await fresh.unroute('**/dist/app/assets/app-*.js');
    await fresh.route('**/dist/app/assets/app-*.js', (route) => route.fulfill({status:403, body:''}));
    await fresh.goto(url);
    await fresh.waitForFunction(() => document.querySelector('#nowjs-department-users')?.dataset.nowjsBridge === 'denied');
    assert.equal(await fresh.locator('[data-nowjs-recovery]').isVisible(), false);
    step('asset access denied never recovers');
    await fresh.unroute('**/dist/app/assets/app-*.js');
    await fresh.route('**/dist/app/page-bridge.js', (route) => route.fulfill({status:403, body:''}));
    await fresh.goto(url);
    assert.equal(await fresh.locator('[data-nowjs-recovery]').isVisible(), false);
    assert.equal(await fresh.locator('[data-nowjs-studio]').count(), 0);
    await fresh.unroute('**/dist/app/page-bridge.js');
    step('denied bridge itself stays closed');
    await fresh.unroute('**/dist/app/assets/app-*.js');
    await fresh.route('**/dist/app/assets/app-*.js', (route) => route.abort());
    await fresh.route('**/dist/app/assets/app-*.css', (route) => route.fulfill({status:403, body:''}));
    await fresh.goto(url);
    await fresh.waitForFunction(() => document.querySelector('#nowjs-department-users')?.dataset.nowjsBridge === 'denied');
    assert.equal(await fresh.locator('[data-nowjs-recovery]').isVisible(), false);
    await fresh.unroute('**/dist/app/assets/app-*.js');
    await fresh.unroute('**/dist/app/assets/app-*.css');
    step('concurrent asset failures prioritize denial');

    await fresh.goto(base + '/adm');
    const ajax = fresh.waitForResponse(response => response.request().method() === 'POST' &&
        new URL(response.url()).pathname.endsWith('/adm/hr-dept-user'));
    await fresh.evaluate((target) => window.nowJS.web.push(target, null, 'HR'), '/adm/hr-dept-user?nowJsApp=true');
    assert.equal((await ajax).status(), 200);
    await fresh.waitForURL((target) => target.searchParams.has('nowJsApp'));
    const ajaxRoot = fresh.locator(rootSelector);
    await ajaxRoot.locator('select[name=department] option', {hasText:'연구소'}).waitFor({state:'attached'});
    const ajaxOid = await ajaxRoot.locator('select[name=department] option', {hasText:'연구소'}).getAttribute('value');
    await select(fresh, ajaxRoot, ajaxOid);
    assert.equal(await ajaxRoot.count(), 1);
    assert.equal(await fresh.locator('now-tree').count(), 0);
    step('legacy AJAX route mounts selected implementation once');
    await fs.writeFile(path.join(output, 'm7-route.json'), JSON.stringify({result:'PASS',steps,restoredReads:historyReads},null,2));
}

async function recordLoginView(browser, view) {
    const page = await browser.newPage();
    const assets = [];
    page.on('response', (response) => {
        const url = new URL(response.url());
        if (url.pathname.endsWith('.js') || url.pathname.endsWith('.css')) {
            assets.push({ path: url.pathname, status: response.status() });
        }
    });
    await page.goto(base + '/adm');
    await page.locator('#signin-form').waitFor();
    await page.waitForLoadState('networkidle');
    const globals = await page.evaluate(() => ({
        forge: typeof window.forge === 'object',
        webCrypto: typeof window.nowJS?.webCrypto === 'object',
        remember: Boolean(document.querySelector('#remember-me')),
    }));
    const formTitle = await page.title();
    let loggedIn = false;
    if (view === 'cm/loginForm') {
        await login(page);
        loggedIn = true;
        await page.goto(url);
        await page.locator('#nowjs-department-users[data-nowjs-tab]').waitFor();
    }
    await fs.writeFile(path.join(output, 'login-view.json'), JSON.stringify({
        result: 'PASS', view, formTitle, globals, assets, loggedIn,
        deployment: 'admin fixture with configured template',
    }, null, 2));
    await page.close();
}

async function run() {
    const browser = await chromium.launch({ headless: true, executablePath: process.env.CHROME_PATH });
    try {
        if (process.env.NOWJS_LOGIN_VIEW) {
            await recordLoginView(browser, process.env.NOWJS_LOGIN_VIEW);
            return;
        }
        if (process.env.M7_STAGE === '3') {
            await routeFlow(browser);
            return;
        }
        if (process.env.M7_STAGE === '2') {
            await companyFlow(browser);
            return;
        }
        const context = await browser.newContext();
        const first = await context.newPage();
        const assets = new Set();
        first.on('response', (response) => {
            const resource = new URL(response.url()).pathname;
            if (/forge|signin\.css|remember\.me|adminlte\.init/.test(resource)) assets.add(resource);
        });
        await first.goto(url);
        await first.locator('#signin-form').waitFor();
        assert.equal(await first.locator(rootSelector).count(), 0);
        step('anonymous direct URL denied');

        await login(first);
        const a = await open(first);
        await select(first, a.root, a.oid);
        const firstId = await a.root.getAttribute('data-nowjs-tab');
        assert.ok(firstId);
        step('authorized root and data');

        const opened = context.waitForEvent('page');
        await first.evaluate((target) => window.open(target, '_blank'), url);
        const second = await opened;
        const b = await open(second);
        assert.notEqual(await b.root.getAttribute('data-nowjs-tab'), firstId);
        assert.equal(await a.root.getAttribute('data-nowjs-owner'), await b.root.getAttribute('data-nowjs-owner'));
        await select(second, b.root, b.oid);
        step('duplicate tab independent identity');

        await first.bringToFront();
        await a.root.getByRole('button', { name: '선택 해제' }).click();
        let release;
        const delayed = new Promise((resolve) => { release = resolve; });
        let reached;
        const request = new Promise((resolve) => { reached = resolve; });
        const intercept = async (route) => {
            if (!route.request().postDataJSON()?.query?.startsWith('query NowJsDepartmentUsers(')) return route.continue();
            const response = await route.fetch();
            reached();
            await delayed;
            try { await route.fulfill({ response }); } catch { /* revoked request */ }
        };
        await first.route('**/graphql', intercept);
        await a.root.locator('select[name=department]').selectOption(a.oid);
        await request;
        await second.bringToFront();
        const logout = second.locator('a[href$="/adm/logout"]').first();
        await logout.click();
        await second.locator('#signin-form').waitFor();
        release();
        await first.unroute('**/graphql', intercept);
        await first.bringToFront();
        await first.waitForFunction((selector) => document.querySelector(selector)?.dataset.nowjsSession === 'session', rootSelector);
        assert.equal(await a.root.locator('tbody tr[data-oid]').count(), 0);
        assert.equal(await a.root.locator('[data-nowjs-studio]').count(), 0);
        step('logout propagates and late response discarded');
        await first.goBack();
        await first.waitForLoadState('networkidle');
        assert.equal(await first.locator(rootSelector + ' tbody tr[data-oid]').count(), 0);
        step('logged out back navigation has no previous data');

        await first.goto(url);
        await first.locator('#signin-form').waitFor();
        assert.equal(await first.locator(rootSelector).count(), 0);
        await login(first);
        const renewed = await open(first);
        assert.notEqual(await renewed.root.getAttribute('data-nowjs-tab'), firstId);
        await select(first, renewed.root, renewed.oid);
        step('reauthentication with fresh page');
        await first.route('**/graphql', (route) => route.fulfill({status:403, body:''}));
        const rejected = first.waitForResponse(response => response.url().endsWith('/graphql') && response.status() === 403);
        await first.evaluate(() => window.dispatchEvent(new Event('focus')));
        await rejected;
        assert.equal(await renewed.root.locator('tbody tr[data-oid]').count(), 0);
        await first.unroute('**/graphql');
        step('focus rechecks actual GraphQL permissions and clears old data');

        await fs.writeFile(path.join(output, 'm7.json'), JSON.stringify({
            result: 'PASS', steps, assets: [...assets].sort(), lateResponse: 0,
        }, null, 2));
    } finally {
        await browser.close();
    }
}
run().catch((error) => { console.error(error); process.exitCode = 1; });
