'use strict';

const assert = require('node:assert/strict');
const fs = require('node:fs/promises');
const path = require('node:path');
const { chromium } = require('playwright-core');
const { checkUserPicker, checkMembershipWrite, checkWriteDenied } = require('../task_m5_328/probe.cjs');

const [, , mode, origin, output] = process.argv;
assert.equal(mode, 'jar');
assert.match(origin, /^http:\/\/127\.0\.0\.1:\d+$/);
const base = origin + (process.env.NOWJS_TEST_CONTEXT_PATH ?? '');

async function login(page, username, password) {
    await page.goto(base + '/adm');
    const form = page.locator('#signin-form');
    await form.locator('input[type=text]').fill(username);
    await form.locator('input[type=password]').fill(password);
    await form.locator('[type=submit]').first().click();
    await page.waitForURL((url) => url.pathname.replace(/\/$/, '') === new URL(base + '/adm').pathname);
    await page.waitForLoadState('networkidle');
}

async function checkBinding(page) {
    await page.goto(base + '/adm/hr-dept-user?nowJsApp=true');
    const root = page.locator('#nowjs-department-users');
    const department = root.locator('select[name=department]');
    const research = department.locator('option', { hasText: '연구소' });
    await research.waitFor({ state: 'attached' });
    const oid = await research.getAttribute('value');
    let requests = 0;
    let release;
    const delayed = new Promise((resolve) => { release = resolve; });
    let requested;
    const reached = new Promise((resolve) => { requested = resolve; });
    const interceptor = async (route) => {
        const body = route.request().postDataJSON();
        if (!body?.query?.startsWith('query NowJsDepartmentUsers(')) return route.continue();
        requests++;
        const response = await route.fetch();
        requested(body.variables);
        await delayed;
        try { await route.fulfill({ response }); } catch { /* 취소된 요청의 응답은 적용되지 않는다. */ }
    };
    await page.route('**/graphql', interceptor);
    await department.selectOption(oid);
    const variables = await reached;
    assert.ok(JSON.stringify(variables).includes(oid));
    await root.getByRole('button', { name: '선택 해제' }).click();
    release();
    await page.unroute('**/graphql', interceptor);
    await page.waitForLoadState('networkidle');
    assert.equal(requests, 1);
    assert.equal(await root.locator('tbody tr[data-oid]').count(), 0);
    assert.equal(await department.inputValue(), '');
    assert.ok(await root.locator('[data-member-add]').isDisabled());
    await department.selectOption(oid);
    await root.getByText('조회 결과 6명', { exact: true }).waitFor();
    assert.equal(await root.locator('tbody tr[data-oid]').count(), 6);
    await root.getByRole('button', { name: '선택 해제' }).click();
    let closeRelease;
    const closing = new Promise((resolve) => { closeRelease = resolve; });
    let closeReached;
    const closeRequest = new Promise((resolve) => { closeReached = resolve; });
    const closeInterceptor = async (route) => {
        if (!route.request().postDataJSON()?.query?.startsWith('query NowJsDepartmentUsers(')) return route.continue();
        const response = await route.fetch();
        closeReached();
        await closing;
        try { await route.fulfill({ response }); } catch { /* 종료가 요청을 취소한다. */ }
    };
    await page.route('**/graphql', closeInterceptor);
    await department.selectOption(oid);
    await closeRequest;
    const oldRoot = await root.elementHandle();
    await oldRoot.evaluate((element) => element.remove());
    closeRelease();
    await page.unroute('**/graphql', closeInterceptor);
    await page.waitForLoadState('networkidle');
    assert.equal(await oldRoot.evaluate((element) => element.querySelectorAll('tbody tr[data-oid]').length), 0);
    await page.goto(base + '/adm/hr-dept-user?nowJsApp=true');
    await department.locator('option[value="' + oid + '"]').waitFor({ state: 'attached' });
    await department.selectOption(oid);
    await root.getByText('조회 결과 6명', { exact: true }).waitFor();
    return { selectedOidDelivered: true, duplicateRequests: 0, lateResponseAfterClear: 0, lateResponseAfterClose: 0, reselected: 6 };
}

async function openStudio(page, slug, action) {
    await page.goto(base + '/adm/hr-dept-user?nowJsApp=true');
    const panel = page.locator('[data-nowjs-studio]');
    await panel.locator('summary').click();
    await panel.locator('input[name=studio-slug]').fill(slug);
    await panel.locator('[data-studio-action=' + action + ']').click();
    await panel.locator('textarea').waitFor({ state: 'visible' });
    await page.waitForFunction(() => !document.querySelector('[data-studio-action=validate]').disabled);
    return panel;
}

async function editStudio(panel, title) {
    const textarea = panel.locator('textarea');
    const spec = JSON.parse(await textarea.inputValue());
    spec.title = title;
    await textarea.fill(JSON.stringify(spec, null, 2));
    return spec;
}

async function validateStudio(panel) {
    await panel.locator('[data-studio-action=validate]').click();
    await panel.getByText('검증했습니다.', { exact: true }).waitFor();
}

async function published(page, slug) {
    const result = await page.evaluate(async ({ endpoint, slug }) => {
        const response = await fetch(endpoint);
        if (!response.ok) throw new Error('HTTP_' + response.status);
        const links = await response.json();
        return links.find((link) => link.slug === slug) ?? null;
    }, { endpoint: base + '/adm/api/a2ui/pages', slug });
    return result;
}

async function checkStudio(browser, page, denied) {
    const second = await browser.newPage();
    await login(second, process.env.A2UI_TEST_LOGIN, process.env.A2UI_TEST_PASSWORD);
    const slug = 'm6-studio-contract';
    const first = await openStudio(page, slug, 'new');
    await page.setViewportSize({ width: 390, height: 844 });
    await first.locator('summary').focus();
    await page.keyboard.press('Tab');
    assert.ok(await first.locator('input[name=studio-slug]').evaluate((element) => element === document.activeElement));
    assert.ok(await first.evaluate((element) => element.scrollWidth <= element.clientWidth + 1));
    await page.evaluate(() => window.i18next.changeLanguage('en'));
    await first.getByRole('button', { name: 'Validate', exact: true }).waitFor();
    await page.evaluate(() => window.i18next.changeLanguage('ko'));
    await page.setViewportSize({ width: 1280, height: 720 });
    const initial = await editStudio(first, 'M6 Revision One');
    const incompatible = require('../../../../now-ui/now-js/test/fixtures/a2ui/workspace.page.json');
    await first.locator('textarea').fill(JSON.stringify(incompatible, null, 2));
    await first.locator('[data-studio-action=validate]').click();
    await first.getByText(/INCOMPATIBLE_DOCUMENT/).waitFor();
    assert.ok(await first.locator('[data-studio-action=publish]').isDisabled());
    assert.equal(await published(page, slug), null);
    await first.locator('textarea').fill(JSON.stringify(initial, null, 2));
    let writes = 0;
    let mutations = 0;
    const count = (request) => {
        if (request.method() !== 'POST') return;
        if (request.url().includes('/adm/api/a2ui/pages/')) writes++;
        if (request.url().endsWith('/graphql') && request.postDataJSON()?.query?.startsWith('mutation')) mutations++;
    };
    page.on('request', count);
    await validateStudio(first);
    await first.locator('[data-studio-action=preview]').click();
    const preview = first.locator('[data-studio-preview]');
    await preview.getByRole('heading', { name: 'M6 Revision One' }).waitFor();
    await preview.getByText('연구소', { exact: true }).first().click();
    await preview.getByText('조회 결과 6명', { exact: true }).waitFor();
    assert.equal(await preview.locator('tbody tr[data-oid]').count(), 6);
    assert.equal(writes, 0);
    assert.equal(mutations, 0);
    assert.equal(await published(page, slug), null);
    page.off('request', count);
    await first.locator('[data-studio-action=publish]').click();
    await first.getByText('게시했습니다.', { exact: true }).waitFor();
    assert.deepEqual(await published(page, slug), { slug, title: 'M6 Revision One', revision: 1 });

    const other = await openStudio(second, slug, 'open');
    await editStudio(first, 'M6 Revision Two');
    const conflicted = await editStudio(other, 'M6 Conflicting Draft');
    await validateStudio(first);
    await validateStudio(other);
    await first.locator('[data-studio-action=draft]').click();
    await first.getByText('초안을 저장했습니다.', { exact: true }).waitFor();
    await other.locator('[data-studio-action=draft]').click();
    await other.getByText(/REVISION_CONFLICT/).waitFor();
    assert.deepEqual(JSON.parse(await other.locator('textarea').inputValue()), conflicted);
    assert.deepEqual(await published(page, slug), { slug, title: 'M6 Revision One', revision: 1 });

    await first.locator('[data-studio-action=publish]').click();
    await first.getByText('게시했습니다.', { exact: true }).waitFor();
    assert.deepEqual(await published(page, slug), { slug, title: 'M6 Revision Two', revision: 3 });
    await first.locator('[data-studio-action=history]').click();
    await first.locator('select[name=studio-revision] option[value="1"]').waitFor({ state: 'attached' });
    await first.locator('select[name=studio-revision]').selectOption('1');
    await first.locator('[data-studio-action=restore]').click();
    await first.getByText('이전 문서를 복원했습니다.', { exact: true }).waitFor();
    assert.deepEqual(JSON.parse(await first.locator('textarea').inputValue()), initial);
    assert.deepEqual(await published(page, slug), { slug, title: 'M6 Revision One', revision: 4 });

    const forbidden = await denied.evaluate(async ({ endpoint, initial, slug }) => {
        const header = document.querySelector('meta[name=_csrf_header]')?.content;
        const token = document.querySelector('meta[name=_csrf]')?.content;
        const headers = { 'Content-Type': 'application/json' };
        if (header && token) headers[header] = token;
        const response = await fetch(endpoint + '/' + slug, {
            method: 'POST', headers,
            body: JSON.stringify({ source: 'hr-dept-user', revision: 4, spec: { ...initial, title: 'Denied' } }),
        });
        return response.status;
    }, { endpoint: base + '/adm/api/a2ui/pages', initial, slug });
    assert.equal(forbidden, 403);
    assert.deepEqual(await published(page, slug), { slug, title: 'M6 Revision One', revision: 4 });

    const publishedUrl = base + '/adm/a2ui/' + slug;
    const expected = new URL(base + '/webjars/nowjs/2.0.0/base/a2ui/pagejs/admin.js').pathname;
    const response = await second.goto(publishedUrl);
    assert.equal(response.status(), 200);

    // GET과 AJAX 조각 모두 현재 컨텍스트에서 같은 부트스트랩을 한 번만 로드해야 한다.
    const paths = await second.evaluate(async () => {
        const header = document.querySelector('meta[name=_csrf_header]').content;
        const token = document.querySelector('meta[name=_csrf]').content;
        const fragment = await fetch(location.href, {
            method: 'POST', headers: { [header]: token, 'X-Requested-With': 'XMLHttpRequest' },
        });
        const html = new DOMParser().parseFromString(await fragment.text(), 'text/html');
        return {
            status: fragment.status,
            get: Array.from(document.querySelectorAll('script[src$="/a2ui/pagejs/admin.js"]'), el => el.getAttribute('src')),
            post: Array.from(html.querySelectorAll('.page-js-path[data-pagejs]'), el => el.dataset.pagejs),
        };
    });
    assert.deepEqual(paths, { status: 200, get: [expected], post: [expected] });
    await second.getByText('M6 Revision One', { exact: true }).first().waitFor();
    await second.locator('now-tree').getByText('연구소', { exact: true }).first().click();
    const rows = second.locator('#grid-HrGroupUser-cont-wrap').first().locator('tbody tr:has(.row-edit-btn)');
    await rows.nth(5).waitFor({ state: 'attached' });
    assert.equal(await rows.count(), 6);
    await second.close();

    return { previewReads: 6, previewWrites: 0, previewMutations: 0, conflictDraftPreserved: true, publishedUnchangedDuringDraft: true, publishedRevision: 4, restoredPrevious: true, deniedPublish: 403, incompatibleBlocked: true, keyboardFocus: true, narrow: true, locale: true, legacyRead: 6, paths };
}

async function checkAI(browser) {
    const page = await browser.newPage();
    let moduleRequests = 0;
    let writes = 0;
    let mutations = 0;
    page.on('request', (request) => {
        if (/\/dist\/app\/assets\/ai-.*\.js$/.test(request.url())) moduleRequests++;
        if (request.method() === 'POST' && request.url().includes('/adm/api/a2ui/pages/')) writes++;
        if (request.method() === 'POST' && request.url().endsWith('/graphql') && request.postDataJSON()?.query?.startsWith('mutation')) mutations++;
    });
    await login(page, process.env.A2UI_TEST_LOGIN, process.env.A2UI_TEST_PASSWORD);
    const slug = 'm6-ai-contract';
    const panel = await openStudio(page, slug, 'new');
    assert.equal(moduleRequests, 0);
    assert.equal(await panel.locator('[data-nowjs-ai]').count(), 0);
    const candidate = require('../../../../now-ui/now-js/test/fixtures/a2ui/independent.page.json');
    candidate.title = 'M6 AI draft';
    candidate.widgets[0] = { id: 'departments', component: 'A2GridUI', dataSource: 'departments', columns: ['groupName'] };

    await page.evaluate((spec) => {
        window.__m6Calls = [];
        const root = document.querySelector('#nowjs-department-users');
        root.dispatchEvent(new CustomEvent('nowjs:studio-install-ai', { detail: {
            provider: async (request) => {
                window.__m6Calls.push(request);
                return window.__m6Calls.length === 1 ? { ...spec, permissions: ['ADMIN'], autoPublish: true } : spec;
            },
        } }));
    }, candidate);
    const ui = panel.locator('[data-nowjs-ai]');
    await ui.waitFor({ state: 'visible' });
    assert.equal(await ui.count(), 1);
    assert.ok(moduleRequests >= 1);
    await page.setViewportSize({ width: 390, height: 844 });
    await ui.getByLabel('화면 요청', { exact: true }).focus();
    await page.keyboard.press('Tab');
    assert.ok(await ui.locator('[data-ai-generate]').evaluate((element) => element === document.activeElement));
    assert.ok(await panel.evaluate((element) => element.scrollWidth <= element.clientWidth + 1));
    await page.evaluate(() => window.i18next.changeLanguage('en'));
    await ui.getByRole('button', { name: 'Generate draft with AI', exact: true }).waitFor();
    await page.evaluate(() => window.i18next.changeLanguage('ko'));
    await page.setViewportSize({ width: 1280, height: 720 });
    await ui.locator('input').fill('부서 사용자 읽기 전용 미리보기');
    await ui.locator('[data-ai-generate]').click();
    await ui.getByText('검증한 AI 초안을 미리보기로 열었습니다.', { exact: true }).waitFor();
    const calls = await page.evaluate(() => window.__m6Calls.map((request) => ({
        prompt: request.prompt, feedback: request.feedback, graphql: Object.hasOwn(request, 'graphql'), permissions: Object.hasOwn(request, 'permissions'),
    })));
    assert.equal(calls.length, 2);
    assert.equal(calls[0].graphql, false);
    assert.equal(calls[0].permissions, false);
    assert.ok(calls[1].feedback.some((error) => error.path === '$.autoPublish'));
    const preview = panel.locator('[data-studio-preview]');
    await preview.getByRole('heading', { name: 'M6 AI draft' }).waitFor();
    await preview.getByText('연구소', { exact: true }).first().click();
    await preview.getByText('조회 결과 6명', { exact: true }).waitFor();
    assert.equal(await preview.locator('table').count(), 2);
    assert.equal(await preview.locator('.wunderbaum').count(), 0);
    assert.equal(await preview.locator('table').last().locator('tbody tr[data-oid]').count(), 6);
    const generated = await panel.locator('textarea').inputValue();
    assert.equal(JSON.parse(generated).format, 'nowone.page/2');
    assert.equal(writes, 0);
    assert.equal(mutations, 0);

    await page.evaluate((spec) => {
        window.__m6BadCalls = 0;
        document.querySelector('#nowjs-department-users').dispatchEvent(new CustomEvent('nowjs:studio-install-ai', { detail: {
            provider: async () => {
                window.__m6BadCalls++;
                return { ...spec, autoPublish: true, permissions: ['ADMIN'], widgets: [{ ...spec.widgets[0], action: 'executeCode' }] };
            },
        } }));
    }, candidate);
    await ui.locator('input').fill('권한 확대 임의 코드 자동 게시');
    await ui.locator('[data-ai-generate]').click();
    await ui.getByText(/INVALID_DOCUMENT/).waitFor();
    assert.equal(await page.evaluate(() => window.__m6BadCalls), 2);
    assert.equal(await panel.locator('textarea').inputValue(), generated);
    assert.equal(await ui.count(), 1);

    async function slow() {
        await page.evaluate(() => {
            window.__m6Slow = null;
            window.__m6Settled = false;
            document.querySelector('#nowjs-department-users').dispatchEvent(new CustomEvent('nowjs:studio-install-ai', { detail: {
                provider: () => new Promise((resolve) => { window.__m6Slow = resolve; }).then((value) => {
                    window.__m6Settled = true;
                    return value;
                }),
            } }));
        });
        await ui.locator('input').fill('late draft');
        await ui.locator('[data-ai-generate]').click();
        await page.waitForFunction(() => typeof window.__m6Slow === 'function');
    }

    await slow();
    await page.evaluate((spec) => {
        document.querySelector('#nowjs-department-users').dispatchEvent(new CustomEvent('nowjs:studio-install-ai', { detail: { provider: async () => spec } }));
    }, candidate);
    await page.waitForFunction(() => document.querySelectorAll('[data-nowjs-ai]').length === 1);
    await page.evaluate((spec) => window.__m6Slow({ ...spec, title: 'late reinstall' }), candidate);
    await page.waitForFunction(() => window.__m6Settled);
    assert.equal(await panel.locator('textarea').inputValue(), generated);

    await slow();
    await panel.locator('summary').click();
    await ui.waitFor({ state: 'detached' });
    await page.evaluate((spec) => window.__m6Slow({ ...spec, title: 'late close' }), candidate);
    await page.waitForFunction(() => window.__m6Settled);
    await panel.locator('summary').click();
    assert.equal(await panel.locator('textarea').inputValue(), generated);
    assert.equal(await ui.count(), 0);
    await page.evaluate((spec) => {
        document.querySelector('#nowjs-department-users').dispatchEvent(new CustomEvent('nowjs:studio-install-ai', { detail: { provider: async () => spec } }));
    }, candidate);
    await ui.waitFor({ state: 'visible' });
    await ui.locator('[data-ai-uninstall]').click();
    await ui.waitFor({ state: 'detached' });
    assert.equal(await published(page, slug), null);
    assert.equal(writes, 0);
    assert.equal(mutations, 0);
    await page.close();

    return { optionalChunk: true, uninstalledCalls: 0, retry: 2, rejectedPrivilegeCodePublish: true, readOnlyPreview: 6, duplicateUi: 0, lateAfterReinstall: 0, lateAfterClose: 0, keyboardFocus: true, narrow: true, locale: true, explicitUninstall: true, businessWrites: 0, publishedPages: 0, realModel: false };
}

async function run() {
    const browser = await chromium.launch({ executablePath: process.env.CHROME_PATH, headless: true });
    try {
        const page = await browser.newPage();
        const denied = await browser.newPage();
        await login(page, process.env.A2UI_TEST_LOGIN, process.env.A2UI_TEST_PASSWORD);
        await login(denied, process.env.A2UI_TEST_DENIED_LOGIN, process.env.A2UI_TEST_DENIED_PASSWORD);
        const binding = await checkBinding(page);
        const picker = await checkUserPicker(page, base);
        const write = await checkMembershipWrite(page, base);
        const deniedWrite = await checkWriteDenied(denied, page, base);
        const studio = process.env.M6_STUDIO === 'true' ? await checkStudio(browser, page, denied) : undefined;
        const ai = process.env.M6_AI === 'true' ? await checkAI(browser) : undefined;
        await fs.mkdir(output, { recursive: true });
        await fs.writeFile(path.join(output, 'm6.json'), JSON.stringify({ binding, picker, write, deniedWrite, studio, ai, result: 'PASS' }, null, 2));
    } finally {
        await browser.close();
    }
}

run().catch((error) => { console.error(error); process.exitCode = 1; });
