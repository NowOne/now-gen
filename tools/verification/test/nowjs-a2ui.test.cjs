'use strict';

const { test } = require('node:test');
const assert = require('node:assert/strict');
const { startBrowser } = require('./nowjs-browser.cjs');

test('jQuery 없는 페이지에서 A2UI 체크리스트를 지연 로딩하고 재진입 시 초기화한다', async t => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage({ standalone: true });
    const requests = [];
    page.on('request', request => {
        if (request.resourceType() === 'script') requests.push(new URL(request.url()));
    });
    const show = () => page.evaluate(() => {
        nowJS.web.pageAjaxSuccess('/page/a2ui-test', `
            <div data-a2ui-checklist><a2ui-surface id="checklist"></a2ui-surface></div>
            <div class="page-js-path" data-pagejs="/webjars/nowjs/2.0.0/base/a2ui/pagejs/test.js?_fv=1"></div>`);
    });
    await page.evaluate(() => {
        document.querySelector('#app').innerHTML = '<div id="app-content"></div>';
    });
    assert.equal(await page.evaluate(() => Boolean(customElements.get('a2ui-surface') || window.A2UI || window.jQuery)), false);
    await show();
    const options = page.locator('#checklist').getByRole('checkbox');
    await options.nth(2).waitFor();
    for (const [index, path] of ['/title', '/body', '/preview'].entries()) {
        const option = options.nth(index);
        await option.click();
        assert.equal(await option.isChecked(), true);
        assert.equal(await page.locator('#checklist').evaluate((el, key) => el.surface.dataModel.get(key), path), true);
        await page.locator('#checklist').evaluate((el, key) => el.surface.dataModel.set(key, false), path);
        await page.waitForFunction(index => !document.querySelector('#checklist').surface.dataModel.get(index), path);
        assert.equal(await option.isChecked(), false);
    }
    await options.first().click();
    await page.evaluate(() => nowJS.web.pageAjaxSuccess('/other', '<p>다른 화면</p>'));
    await show();
    await options.nth(2).waitFor();
    assert.equal(await options.first().isChecked(), false);
    assert.equal(await page.evaluate(() => typeof window.jQuery), 'undefined');
    assert.equal(await page.evaluate(() => typeof customElements.get('a2ui-surface')), 'function');
    assert.equal(await page.evaluate(() => typeof window.A2UI), 'undefined');
    const paths = requests.map(url => url.pathname);
    assert.equal(paths.filter(path => /\/a2ui\.min(-[\w-]+)?\.js$/.test(path)).length, 0, paths.join(', '));
    assert.ok(!paths.some(path => /\/base\/a2ui\/|\/a2ui-ai|\/a2ui-admin/.test(path)));
    assert.deepEqual(await page.evaluate(() => violations), []);
    assert.deepEqual(errors, []);
});

test('jQuery 없이 관리자 어댑터가 재진입마다 한 번 조회하고 페이지와 함께 해제된다', async t => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage({ standalone: true });
    await page.evaluate(() => {
        document.querySelector('#app').innerHTML = '<div id="app-content"></div>';
        window.queries = [];
        nowJS.gql.call = ({ gqlQuery, gqlSuccessCallback }) => {
            queries.push(gqlQuery.operationName);
            gqlSuccessCallback({ amResource: { result: { list: [{ resUrl: '/adm/hr-user', resName: '사용자' }] } } });
        };
    });
    for (let visit = 1; visit <= 2; visit++) {
        await page.evaluate(() => nowJS.web.pageAjaxSuccess('/adm/test1?ui=a2ui', `
            <section class="now-a2ui" data-admin="/adm" data-view="admin/test1" aria-busy="true">
                <details data-page-links hidden><summary></summary><nav></nav></details>
                <div data-surface></div><div data-widgets hidden></div><div data-status></div>
            </section>
            <div class="page-js-path" data-pagejs="/webjars/nowjs/2.0.0/base/a2ui/pagejs/admin.js"></div>`));
        await page.locator('[data-surface] a[href="/adm/hr-user"]').waitFor();
        assert.equal(await page.locator('[data-page-links]').isVisible(), false);
        assert.equal(await page.locator('a[href*="editor=studio"]').count(), 0);
        assert.equal(await page.locator('[data-original]').count(), 0);
        const surface = page.locator('a2ui-surface');
        assert.equal(await surface.count(), 1);
        const { pathToFileURL } = require('node:url');
        const schema = require('node:path').resolve(__dirname, '../../../ui/runtime/src/a2ui/express/schema.js');
        const { adminCatalog } = await import(pathToFileURL(schema).href);
        assert.deepEqual(await page.evaluate(() => nowJS.a2ui.catalog.toJson()),
            JSON.parse(JSON.stringify(adminCatalog.toJson())));
        assert.ok(await surface.evaluate(element => element instanceof customElements.get('a2ui-surface')));
        assert.equal(await page.evaluate(() => typeof window.A2UI), 'undefined');
        assert.deepEqual(await page.evaluate(() => queries), Array(visit).fill('listWithPageAmResource'));
        await page.evaluate(() => nowJS.web.pageAjaxSuccess('/other', '<p>다른 화면</p>'));
        assert.equal(await page.evaluate(() => nowJS.a2ui.currentLayout), null);
    }
    assert.equal(await page.evaluate(() => typeof window.jQuery), 'undefined');
    assert.deepEqual(await page.evaluate(() => violations), []);
    assert.deepEqual(errors, []);
});

test('명시적으로 연 Express 편집기는 검증된 제목과 배치만 전달하고 관리자 제목은 표시하지 않는다', async t => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage({ standalone: true });
    const requests = [];
    page.on('request', r => requests.push(r.url()));
    await page.evaluate(() => {
        history.replaceState(null, '', '/adm/test1?ui=a2ui&editor=json');
        document.querySelector('#app').innerHTML = '<div id="app-content"></div>';
        nowJS.gql.call = ({ gqlSuccessCallback }) => gqlSuccessCallback({ amResource: { result: { list: [] } } });
        nowJS.web.pageAjaxSuccess('/adm/test1?ui=a2ui&editor=json', `
            <section class="now-a2ui" data-admin="/adm" data-view="admin/test1" aria-busy="true">
                <details data-page-links><summary></summary><nav></nav></details>
                <details data-json-editor open><summary></summary><small></small><textarea></textarea>
                <input data-page-slug><button data-save></button><a data-published></a>
                <button data-apply></button><button data-reset></button><span role="status"></span></details>
                <div data-surface></div><div data-widgets hidden></div><div data-status></div>
            </section>
            <div class="page-js-path" data-pagejs="/webjars/nowjs/2.0.0/base/a2ui/pagejs/admin.js"></div>`);
    });
    await page.locator('a2ui-surface').waitFor();
    assert.equal(await page.locator('[data-page-links] > a').count(), 0);
    assert.ok(!requests.some(url => /layout.worker|a2ui_agent|antlr4ng/.test(url)));
    await page.locator('[data-express-edit]').click({ timeout: 4000 });
    const editor = page.locator('dialog textarea');
    const json = page.locator('[data-json-editor] textarea');
    const original = JSON.parse(await json.inputValue());
    const template = await editor.inputValue();
    await editor.fill(template.replace('w0 = ', 'w0 = Bad'));
    await page.locator('[data-express-convert]').click();
    await page.locator('dialog [role=status]:not(:empty)').waitFor();
    assert.deepEqual(JSON.parse(await json.inputValue()), original);
    await editor.fill(template + '\nheading = Text(text="override")');
    await page.locator('[data-express-convert]').click();
    await page.waitForFunction(() => !document.querySelector('dialog[open]') ||
        !document.querySelector('[data-express-convert]').disabled);
    assert.equal(await page.locator('dialog[open] [role=status]:not(:empty)').count(), 1);
    assert.deepEqual(JSON.parse(await json.inputValue()), original);
    await editor.fill(template.replace(/heading = Text.*\n/, 'heading = Text(text="Express test")\n'));
    await page.locator('[data-express-convert]').click();
    await page.waitForFunction(() => !document.querySelector('dialog[open]') ||
        document.querySelector('dialog [role=status]').textContent, null, { timeout: 10000 });
    assert.equal(await page.locator('dialog[open]').count(), 0,
        await page.locator('dialog [role=status]').allTextContents().then(items => items.join(' ')));
    assert.deepEqual(JSON.parse(await json.inputValue()), { ...original, title: 'Express test' });
    assert.ok(await page.locator('[data-save]').isDisabled());
    await page.locator('[data-apply]').click();
    await page.locator('[data-json-editor] [role=status]').filter({ hasText: '적용했습니다.' }).waitFor();
    assert.equal(await page.locator('a2ui-surface a2ui-basic-text').count(), 0);
    assert.ok(await page.locator('a2ui-surface > *').count() > 0);
    assert.deepEqual(await page.evaluate(() => violations), []);
    assert.deepEqual(errors, []);
});
