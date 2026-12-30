'use strict';

const assert = require('node:assert/strict');
const { test } = require('node:test');
const { readFileSync } = require('node:fs');
const { createRequire } = require('node:module');
const { resolve } = require('node:path');
const { pathToFileURL } = require('node:url');
const { startBrowser, root, legacyScripts, legacyAdapter } = require('./nowjs-browser.cjs');

const resources = resolve(root, '../../ui/components/src/main/resources');
const site = resolve(root, '../../solutions/admin/src/main/resources/static/custom');
const first = '/ctx/adm?mode=a&sort=asc';
const next = '/ctx/adm/next';

// nowjs 배포 번들은 일반 preview와 별도로 메모리에서 빌드해 로드한다.
async function nowjsEntry(page) {
    if (!process.env.NOWJS_PREVIEW) return '/src/main.js';
    return serveNowjsBuild(page);
}

async function serveNowjsBuild(page) {
    const local = createRequire(resolve(root, 'package.json'));
    const { build } = await import(pathToFileURL(local.resolve('vite')));
    const { output } = await build({ root, mode: 'nowjs', logLevel: 'error', build: { write: false } });
    for (const chunk of output) {
        if (chunk.type !== 'chunk') continue;
        assert.deepEqual(chunk.moduleIds.filter((id) => /[/\\]jquery(?:-i18next)?[/\\]/.test(id)), []);
        if (chunk.fileName !== 'adminlte.min.js') {
            assert.deepEqual(chunk.moduleIds.filter((id) => /[/\\]admin-lte[/\\]/.test(id)), []);
        }
    }
    await page.route('**/nowjs-build/**', (route) => {
        const name = route.request().url().split('/nowjs-build/')[1];
        const file = output.find((asset) => asset.fileName === name);
        if (name.endsWith('.css')) return route.fulfill({ contentType: 'text/css', body: file.source });
        return route.fulfill({ contentType: 'text/javascript', body: file.code ?? file.source });
    });
    return '/nowjs-build/nowjs.min.js';
}

const layoutEntry = process.env.NOWJS_PREVIEW ? '/nowjs-build/adminlte.min.js' : '/src/layout/adminlte.js';

test('기존 화면의 동기 스크립트는 nowjs.min.js 없이 Bootstrap 전역 API와 jQuery 모달을 사용한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    await serveNowjsBuild(page);
    await page.route('**/classic-check.js', route => route.fulfill({
        contentType: 'text/javascript',
        body: 'window.beforeReady = [document.readyState, bootstrap.Modal.VERSION, typeof window.nowJS];',
    }));
    await page.route('**/classic-page', route => route.fulfill({
        contentType: 'text/html',
        headers: { 'Content-Security-Policy': "script-src 'self'" },
        body: `<!doctype html>${legacyScripts}
            <link rel="stylesheet" href="/nowjs-build/bootstrap.min.css">
            <script src="/nowjs-build/bootstrap.min.js"></script>
            <script src="/classic-check.js"></script>
            <button data-bs-toggle="modal" data-bs-target="#form">입력</button>
            <div class="modal" id="form" tabindex="-1">
                <div class="modal-dialog"><div class="modal-content"><input></div></div>
            </div>`,
    }));
    await page.goto(new URL('/classic-page', page.url()).href);
    const version = JSON.parse(readFileSync(resolve(root, 'package.json'), 'utf8')).dependencies.bootstrap;
    assert.deepEqual(await page.evaluate(() => beforeReady), ['loading', version, 'undefined']);
    await page.click('[data-bs-toggle="modal"]');
    await page.locator('#form.show input').waitFor();
    assert.equal(await page.evaluate(() => {
        $('#form').modal('hide');
        return $.fn.modal.Constructor === bootstrap.Modal;
    }), true);
    await page.locator('#form').waitFor({ state: 'hidden' });
    assert.equal(await page.locator('.modal-backdrop').count(), 0);
    assert.deepEqual(await page.evaluate(() => violations), []);
    assert.deepEqual(errors, []);
});

test('독립 화면과 관리자 화면에서 Bootstrap은 한 번만 적용되고 사이드바는 관리자에서만 동작한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage({ standalone: true });
    await page.setViewportSize({ width: 1440, height: 900 });
    const { bootstrap } = JSON.parse(readFileSync(resolve(root, 'package.json'), 'utf8')).dependencies;
    const styles = () => page.evaluate(() => {
        const rules = Array.from(document.styleSheets, sheet => Array.from(sheet.cssRules)).flat();
        const dialog = document.createElement('div');
        dialog.className = 'modal-dialog modal-xxl';
        document.body.append(dialog);
        const width = getComputedStyle(dialog).maxWidth;
        dialog.remove();
        return [
            rules.filter(rule => rule.selectorText === '.btn-primary').length,
            rules.some(rule => rule.selectorText === '.app-sidebar'),
            typeof window.adminlte?.PushMenu,
            window.bootstrap?.Modal.VERSION,
            width,
        ];
    });
    assert.deepEqual(await styles(), [1, false, 'undefined', bootstrap, '1320px']);
    const entry = await nowjsEntry(page);
    const css = process.env.NOWJS_PREVIEW
        ? ['/nowjs-build/vendor.min.css', '/nowjs-build/adminlte.min.css', '/nowjs-build/nowjs.min.css']
        : ['/src/styles/vendor.css', '/src/styles/nowjs.css'];
    await page.route('**/adm/home', route => route.fulfill({
        contentType: 'text/html',
        headers: { 'Content-Security-Policy': "script-src 'self'" },
        body: `<!doctype html>${css.map(path => '<link rel="stylesheet" href="' + path + '">').join('')}
            <script type="module" src="${layoutEntry}"></script>
            <script type="module" src="${entry}"></script>
            <body class="layout-fixed sidebar-expand-lg"><div class="app-wrapper">
                <header class="app-header"><button data-lte-toggle="sidebar">메뉴</button></header>
                <aside class="app-sidebar"><ul class="sidebar-menu" data-lte-toggle="treeview">
                    <li class="nav-item"><a class="nav-link" href="#">인사</a>
                        <ul class="nav-treeview"><li class="nav-item"><a class="page-push-link" href="/hr">사용자</a></li></ul>
                    </li>
                </ul></aside>
                <main id="app-content" class="app-main"></main>
            </div></body>`,
    }));
    await page.goto(new URL('/adm/home', page.url()).href);
    await page.waitForFunction(() => history.state?.isfirst);
    assert.deepEqual(await styles(), [1, true, 'function', bootstrap, '1320px']);
    const opened = () => page.locator('.sidebar-menu > .menu-open').count();
    assert.equal(await opened(), 1);
    await page.click('.sidebar-menu > li > .nav-link');
    assert.equal(await opened(), 0);
    await page.click('.sidebar-menu > li > .nav-link');
    assert.equal(await opened(), 1);
    await page.click('[data-lte-toggle="sidebar"]');
    assert.equal(await page.locator('body.sidebar-collapse').count(), 1);
    await page.click('[data-lte-toggle="sidebar"]');
    assert.equal(await page.locator('body.sidebar-collapse').count(), 0);
    assert.deepEqual(await page.evaluate(() => violations), []);
    assert.deepEqual(errors, []);
});

function fragment(id) {
    return `<span class="js-page-data" data-page-json='{"id":"${id}"}'></span>
        <span class="page-js-path" data-pagejs="/webjars/fixture.js"></span>
        <button class="prevent-repeated-clicks">저장</button>`;
}

test('같은 번들이 HTML 선언에 따라 독립 화면, 서버 설정, 사이트 진입 스크립트를 구분한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage({ standalone: true });
    const entry = await nowjsEntry(page);
    const documents = {
        '/start/plain': '<main id="app"></main>',
        '/start/server': '<div id="server-val-id" data-base-path="/portal"></div>',
        '/start/site': '<link data-nowjs-script="entry" href="/start/site.js">',
    };
    await page.route('**/start/*', (route) => {
        const path = new URL(route.request().url()).pathname;
        if (path === '/start/site.js') {
            return route.fulfill({
                contentType: 'text/javascript',
                body: 'window.startSite = nowJS.web.bootstrap;',
            });
        }
        return route.fulfill({
            contentType: 'text/html',
            headers: { 'Content-Security-Policy': "script-src 'self'" },
            body: `<!doctype html><script type="module" src="${entry}"></script>${documents[path]}`,
        });
    });
    const visit = (path) => page.goto(new URL(path, page.url()).href);
    await visit('/start/plain');
    await page.waitForFunction(() => window.i18next?.isInitialized);
    assert.deepEqual(await page.evaluate(() => [
        typeof nowJS.initLayout, history.state, document.getElementById('app').textContent, violations,
    ]), ['undefined', null, 'now-js · Vite + JavaScript', []]);

    await visit('/start/server');
    await page.waitForFunction(() => history.state?.isfirst);
    assert.deepEqual(await page.evaluate(() => [nowJS.getCmProp('basePath'), violations]), ['/portal', []]);

    await visit('/start/site');
    await page.waitForFunction(() => typeof window.startSite === 'function');
    assert.equal(await page.evaluate(() => history.state), null);
    await page.evaluate(() => window.startSite());
    assert.deepEqual(await page.evaluate(() => [history.state.isfirst, violations]), [true, []]);
    assert.deepEqual(errors, []);
});

test('사이트 스크립트에서 재정의한 초기화와 페이지 메서드를 최초 GET과 POST 모두 사용한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    const entry = await nowjsEntry(page);
    await page.route('**/override.js', (route) => route.fulfill({
        contentType: 'text/javascript',
        body: `
            const calls = [];
            window.calls = calls;
            const web = nowJS.web;
            message_en.testCaption = 'Site';
            web.initLanguage = () => { calls.push('language'); return 'en'; };
            for (const [target, key] of [
                [nowJS, 'initCacheEnableSwitch'], [nowJS, 'initThemeChangerSwitch'],
                [web, 'loadPageData'], [web, 'loadScripts'], [web, 'activeMenuItem'],
            ]) {
                const original = target[key];
                target[key] = function (...args) {
                    calls.push(key);
                    return original.apply(this, args);
                };
            }
            const registered = [];
            window.registered = registered;
            for (const [target, key, name] of [
                [nowJS.gql, 'setQuery', 'getHrUser'], [nowJS.info, 'setInfo', 'HrUserGrid'],
            ]) {
                const original = target[key];
                target[key] = function (...args) {
                    if (args[0] === name) registered.push(name);
                    return original.apply(this, args);
                };
            }
            const oldPush = web.checkAndPushPage;
            web.checkAndPushPage = function (...args) {
                calls.push('push');
                return oldPush.apply(this, args);
            };
            $(function () { calls.push('ready:' + nowJS.msg('testCaption')); });
        `,
    }));
    await page.route('**/webjars/fixture.js', (route) => route.fulfill({
        contentType: 'text/javascript', body: "window.calls.push('page:' + nowJS.pageData.id);",
    }));
    await page.route('**/custom-start', (route) => route.fulfill({
        contentType: 'text/html',
        headers: { 'Content-Security-Policy': "script-src 'self'" },
        body: `<!doctype html>${legacyScripts}${legacyAdapter}<link data-nowjs-script href="/override.js">
            <script type="module" src="${entry}"></script><body>
            <a class="page-push-link" href="/custom-next">Next</a>
            <div id="app-content">${fragment('first')}</div>`,
    }));
    await page.route('**/custom-next', (route) =>
        route.fulfill({ contentType: 'text/html', body: fragment('next') }));
    await page.goto(new URL('/custom-start', page.url()).href);
    await page.waitForFunction(() => window.calls?.includes('page:first'));
    await page.click('a.page-push-link');
    await page.waitForFunction(() => window.calls.includes('page:next'));
    assert.deepEqual(await page.evaluate(() => window.registered), ['getHrUser', 'HrUserGrid']);
    assert.deepEqual(await page.evaluate(() => window.calls), [
        'language', 'loadPageData', 'initCacheEnableSwitch', 'initThemeChangerSwitch',
        'activeMenuItem', 'ready:Site', 'loadScripts', 'page:first',
        'push', 'activeMenuItem', 'loadPageData', 'loadScripts', 'page:next',
    ]);
    assert.deepEqual(await page.evaluate(() => violations), []);
    assert.deepEqual(errors, []);
});

test('관리자 GET과 POST 조각에서 쿼리, 이력, 필터, 공통 이벤트와 초기화 순서를 유지한다', async (t) => {
    const layout = readFileSync(resolve(resources, 'templates/fragments/adminlayout.html'), 'utf8');
    assert.doesNotMatch(layout, /layout\.init\.js/);
    assert.doesNotMatch(layout, /now\.utils\.lib\.js/);
    assert.doesNotMatch(layout, /jquery-i18next/i);
    assert.match(layout, /jquery\/.*jquery\.min\.js[\s\S]*now\.jquery\.compat\.js[\s\S]*site\.custom\.js[\s\S]*nowjs\.min\.js/);
    assert.match(layout, /data-nowjs-script="entry"[^>]*site\.custom\.js/);
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    const entry = await nowjsEntry(page);
    const posts = [];
    await page.route('**/observe-start.js', (route) => route.fulfill({
        contentType: 'text/javascript',
        body: `
            const startSite = nowJS.web.bootstrap;
            window.starts = [];
            nowJS.web.bootstrap = function () {
                starts.push([document.currentScript?.src, typeof this.pageFilter,
                    typeof nowJS.initLayout, nowJS.getCmProp('basePath')]);
                return startSite.call(this);
            };`,
    }));
    await page.route('**/site.custom.js', (route) =>
        route.fulfill({ path: resolve(site, 'js/site.custom.js'), contentType: 'text/javascript; charset=utf-8' }));
    await page.route('**/ctx/webjars/fixture.js', (route) => route.fulfill({
        contentType: 'text/javascript',
        body: `window.runs ??= [];
            runs.push([nowJS.pageData.id, typeof nowJS.web.pageFilter, !!nowJS.web.selectCompany()]);
            nowJS.web.destroyPage = () => { window.cleanups = (window.cleanups || 0) + 1; };`,
    }));
    await page.route('**/ctx/adm**', (route) => {
        const request = route.request();
        const url = new URL(request.url());
        if (request.method() === 'POST') {
            posts.push(url.pathname + url.search);
            return route.fulfill({ contentType: 'text/html', body: fragment(url.pathname === next ? 'next' : 'first') });
        }
        return route.fulfill({
            contentType: 'text/html; charset=utf-8',
            headers: { 'Content-Security-Policy': "script-src 'self'" },
            body: `<!DOCTYPE html>${legacyScripts}${legacyAdapter}<link data-nowjs-script href="/observe-start.js">
                <link data-nowjs-script="entry" href="/site.custom.js">
                <script type="module" src="${layoutEntry}"></script>
                <script type="module" src="${entry}"></script><body>
                <div id="server-val-id" data-base-url="${url.origin}/ctx/" data-base-path="/adm"></div>
                <input id="themeChangerSwitch" type="checkbox"><input id="cacheEnableSwitch" type="checkbox">
                <button class="lang-btn" data-lang="en">English</button>
                <ul class="sidebar-menu">
                  <li class="nav-item"><a class="nav-link page-push-link" id="first" href="/adm?mode=a&amp;sort=asc">처음</a></li>
                  <li class="nav-item"><a class="nav-link page-push-link" id="next" href="/adm/next"><span class="title">다음</span></a></li>
                </ul><main id="app-content">${fragment('first')}</main>`,
        });
    });
    const waitForRuns = (count) => page.waitForFunction((n) => window.runs?.length === n, count);
    const active = () => page.evaluate(() => document.querySelector('.menu-open a.active')?.id);
    await page.goto(new URL(first, page.url()).href);
    await waitForRuns(1);
    assert.deepEqual(await page.evaluate(() => runs), [['first', 'function', true]]);
    assert.deepEqual(await page.evaluate(() => window.starts), [
        [new URL('/site.custom.js', page.url()).href, 'function', 'function', '/adm'],
    ]);
    assert.equal(await active(), 'first');
    assert.equal(await page.evaluate(() => history.state.url), '/adm?mode=a&sort=asc');
    if (!process.env.NOWJS_PREVIEW) {
        // 재초기화해도 클릭, popstate, 언어 전환을 한 번씩만 처리한다.
        await page.evaluate(async () => (await import('/src/lib/web/layout.js')).initLayout());
    }
    const plugins = await page.evaluate(() => {
        window.oldContent = document.getElementById('app-content');
        window.oldButton = oldContent.querySelector('button');
        $(oldContent).add(oldButton).on('click.sample', () => {});
        const label = $('<span data-i18n="common.button.save"></span>').localize().text();
        return [$.fn.jquery, $.fn.modal.Constructor === bootstrap.Modal, label === nowJS.msg('common.button.save')];
    });
    assert.deepEqual(plugins, ['4.0.0', true, true]);
    await page.check('#themeChangerSwitch');
    await page.check('#cacheEnableSwitch');
    await page.click('#next .title');
    await waitForRuns(2);
    assert.equal(await page.evaluate(() => $.hasData(oldContent) || $.hasData(oldButton)), false);
    assert.equal(await page.title(), '다음');
    assert.equal(await active(), 'next');
    await page.click('#next');
    await page.goBack();
    await waitForRuns(3);
    assert.equal(await active(), 'first');
    await page.goForward();
    await waitForRuns(4);
    assert.equal(await active(), 'next');
    assert.deepEqual(posts, [next, first, next]);
    assert.equal(await page.evaluate(() => cleanups), 3);
    await page.evaluate(() => {
        window.blocked = [];
        nowJS.web.pageFilter = ({ event }) => { blocked.push(event.currentTarget.id); return false; };
    });
    await page.click('#first');
    assert.deepEqual(await page.evaluate(() => blocked), ['first']);
    assert.equal(new URL(page.url()).pathname, next);
    await page.click('#app-content button');
    assert.equal(await page.isDisabled('#app-content button'), true);
    await page.waitForSelector('#app-content button:enabled');
    await page.reload();
    await waitForRuns(1);
    assert.deepEqual(await page.evaluate(() => [
        document.documentElement.dataset.bsTheme, nowJS.cache.isUse, nowJS.getCmProp('isPageStorage'),
    ]), ['dark', true, undefined]);
    assert.equal(await page.isChecked('#themeChangerSwitch'), true);
    assert.equal(await page.isChecked('#cacheEnableSwitch'), true);
    await page.click('.lang-btn');
    await waitForRuns(2);
    assert.equal(await page.evaluate(() => nowJS.getItem('session', 'selectedLang')), 'en');
    assert.deepEqual(posts, [next, first, next, next]);
    await page.route('**/ctx/unavailable', (route) => route.fulfill({ status: 500, body: 'failed' }));
    await page.evaluate(() => {
        window.notices = [];
        window.ajaxEvents = [];
        $(document).on('ajaxError.probe', (event, xhr) => ajaxEvents.push(xhr.status));
        window.alert = (message) => notices.push(message);
        nowJS.web.go('/unavailable');
    });
    await page.waitForFunction(() => notices.length === 1);
    const results = await page.evaluate(() => {
        const notify = () => $(document).trigger('ajaxError', [{ status: 403 }, {}, 'Forbidden']);
        const paths = [];
        nowJS.handleGlobalError = (xhr) => paths.push(xhr.status);
        notify();
        const clock = Date.now;
        try {
            Date.now = () => clock() + 2100;
            notify();
        } finally {
            Date.now = clock;
        }
        return { alerts: notices, paths, loading: nowJS.web.isPageLoading() };
    });
    assert.match(results.alerts[0], /\/ctx\/unavailable/);
    assert.deepEqual(results.paths, [403]);
    assert.deepEqual(await page.evaluate(() => ajaxEvents), [500, 403, 403]);
    assert.equal(results.loading, false);

    // 실제 site.custom.js에서 회사가 선택되지 않은 경우의 메뉴 이동을 확인한다.
    await page.evaluate(() => nowJS.removeItem('session', '_sel_cpny'));
    await page.click('#first');
    await waitForRuns(3);
    assert.equal(new URL(page.url()).pathname, '/ctx/adm/corp-company');
    assert.deepEqual(posts, [next, first, next, next, '/ctx/adm/corp-company']);
    assert.deepEqual(await page.evaluate(() => violations), []);
    assert.deepEqual(errors, []);
});

test('관리자 번들도 외부 확장 없이 최초 화면과 POST 조각을 초기화한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage({ standalone: true });
    const entry = await nowjsEntry(page);
    await page.route('**/native-start', (route) => route.fulfill({
        contentType: 'text/html',
        headers: { 'Content-Security-Policy': "script-src 'self'" },
        body: `<!doctype html><script type="module" src="${entry}"></script><body>
            <a class="page-push-link" href="/native-next"><span class="title">Next</span></a>
            <div id="app-content">${fragment('first')}</div>`,
    }));
    await page.route('**/native-next', (route) => route.fulfill({
        contentType: 'text/html',
        body: fragment(route.request().method()) + '<span data-i18n="common.button.save"></span>',
    }));
    await page.route('**/webjars/fixture.js', (route) => route.fulfill({
        contentType: 'text/javascript',
        body: 'window.visits ??= []; visits.push(nowJS.pageData.id);',
    }));
    await page.goto(new URL('/native-start', page.url()).href);
    await page.waitForFunction(() => window.visits?.length === 1);
    await page.click('a .title');
    await page.waitForFunction(() => window.visits.length === 2);
    assert.deepEqual(await page.evaluate(() => [
        visits, typeof window.jQuery, typeof window.$,
        document.querySelector('#app-content [data-i18n]').textContent, violations,
    ]), [['first', 'POST'], 'undefined', 'undefined', '저장', []]);
    assert.deepEqual(errors, []);
});
