'use strict';

const { test } = require('node:test');
const assert = require('node:assert/strict');
const { startBrowser } = require('./nowjs-browser.cjs');

async function openAdmin(t) {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage({ standalone: true });
    const requests = [];
    page.on('request', request => {
        if (request.resourceType() === 'script') requests.push(new URL(request.url()).pathname);
    });
    await page.evaluate(() => {
        document.querySelector('#app').innerHTML = '<div id="app-content"></div>';
        window.queries = [];
        nowJS.gql.call = ({ gqlQuery, gqlSuccessCallback }) => {
            queries.push(gqlQuery.operationName);
            gqlSuccessCallback({ amResource: { result: { list: [] } } });
        };
    });
    const show = view => page.evaluate(key => nowJS.web.pageAjaxSuccess('/adm/test1', `
        <section class="now-a2ui" data-admin="/adm" data-view="${key}" aria-busy="true">
            <details data-page-links><summary></summary><nav></nav></details>
            <div data-surface></div><div data-widgets hidden></div><div data-status></div>
        </section>`), view);
    return { page, show, requests, errors };
}

const bundlePaths = requests => requests.filter(path => /\/assets\/a2ui-page-[a-z0-9-]+-[\w-]{8}\.js$/.test(path));

test('등록 화면별 최초 요청은 전용 JS 하나이고 재진입 시 모듈만 재사용한다', async t => {
    const { page, show, requests, errors } = await openAdmin(t);
    await show('admin/test1');
    await page.locator('.now-a2ui[aria-busy=false] a2ui-surface').waitFor({ state: 'attached' });
    const views = await page.evaluate(() => Object.keys(nowJS.a2ui.pages.views));
    for (const view of views) {
        const before = requests.length;
        const route = await page.evaluate(async key => {
            const pages = nowJS.a2ui.pages;
            const model = await pages.loadPage(key);
            const next = await pages.loadPage(key);
            if (model === next || model.primary === next.primary || model.view !== key) throw Error(key);
            const ids = model.parts.map(part => part.id);
            if (!ids.length || new Set(ids).size !== ids.length) throw Error('잘못된 위젯 구성 ' + key);
            for (const part of model.parts) {
                if (part.kind === 'Grid' && !nowJS.info.getInfo(part.entity + 'Grid')) {
                    throw Error('그리드 설정 누락 ' + key + ' ' + part.id);
                }
            }
            return model.route;
        }, view);
        if (!process.env.NOWJS_PREVIEW) continue;
        const paths = bundlePaths(requests.slice(before));
        assert.equal(paths.length, view === 'admin/test1' ? 0 : 1, view);
        if (paths.length) assert.ok(paths[0].includes('/a2ui-page-' + route + '-'), view);
    }
    await page.evaluate(() => nowJS.web.pageAjaxSuccess('/other', '<p>다른 화면</p>'));
    await show('admin/test1');
    await page.waitForFunction(() => queries.length === 2);
    if (process.env.NOWJS_PREVIEW) {
        assert.equal(bundlePaths(requests).length, views.length);
        assert.ok(!requests.some(path => path.includes('.a2ui') || path.includes('a2ui-ai')));
    }
    assert.ok(!requests.some(path => path.includes('/base/pagejs/') || path.includes('/src/pagejs/')));
    assert.equal(await page.locator('script[data-runtime-pagejs]').count(), 0);
    assert.deepEqual(await page.evaluate(() => queries), ['listWithPageAmResource', 'listWithPageAmResource']);
    assert.deepEqual(errors, []);
});

test('전환 중 도착한 화면은 마운트하지 않고 실패 후 재진입을 허용한다',
    { skip: !process.env.NOWJS_PREVIEW }, async t => {
        const { page, show, requests, errors } = await openAdmin(t);
        const delayed = Promise.withResolvers();
        const release = Promise.withResolvers();
        await page.route('**/assets/a2ui-page-tree-*.js', async route => {
            delayed.resolve();
            await release.promise;
            await route.continue();
        });
        await show('admin/adminTreeTest');
        await delayed.promise;
        await show('admin/test1');
        await page.waitForFunction(() => queries.length === 1);
        release.resolve();
        await page.evaluate(() => nowJS.a2ui.pages.loadPage('admin/adminTreeTest').then(p => p.route));
        await page.evaluate(() => new Promise(resolve => requestAnimationFrame(() => resolve())));
        assert.ok(!requests.some(path => path.includes('/base/pagejs/') || path.includes('/src/pagejs/')));
        assert.equal(await page.locator('script[data-runtime-pagejs]').count(), 0);
        assert.deepEqual(await page.evaluate(() => queries), ['listWithPageAmResource']);
        assert.equal(await page.locator('a2ui-surface').count(), 1);

        await page.route('**/assets/a2ui-page-share-code-*.js', route => route.fulfill({ status: 404 }), { times: 1 });
        await show('admin/adminShareCode');
        await page.locator('[data-status][role=alert]').waitFor({ state: 'attached' });
        assert.equal(await page.locator('a2ui-surface').count(), 0);
        await show('admin/test1');
        await page.waitForFunction(() => queries.length === 2);
        assert.deepEqual(errors, []);
        assert.equal(await page.evaluate(async () => (await nowJS.a2ui.pages.loadPage('admin/adminShareCode')).route),
            'share-code');
    });
