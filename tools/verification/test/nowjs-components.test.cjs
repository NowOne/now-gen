'use strict';

const { test } = require('node:test');
const assert = require('node:assert/strict');
const { resolve } = require('node:path');
const { startBrowser, base, root } = require('./nowjs-browser.cjs');
const widgets = {
    'form/select': 'CmSelect',
    'form/dual-list': 'CmDualListBox',
    'form/date-picker': 'CmDatePicker',
    'form/autocomplete': 'CmAutocompUI',
    'form/tag': 'CmTagUI',
    'list/pagination': 'CmPagination',
    'list/list': 'CmListUI',
};

// 두 페이지의 공통 라이브러리와 플러그인 버전은 같게 두고 컴포넌트 구현만 바꾼다.
async function compare(page) {
    return page.evaluate(async (names) => {
        const ui = nowJS.ui;
        const results = {};
        for (const name of names) {
            const proto = ui[name].prototype;
            results[name] = Object.getOwnPropertyNames(proto).map((key) => {
                const d = Object.getOwnPropertyDescriptor(proto, key);
                return [key, d.value?.length, !!d.get, !!d.set];
            });
        }
        document.querySelector('#app').innerHTML = `
            <div id="nav"></div><input id="day" type="hidden"><input id="day-datepicker"><button id="day-clear"></button>
            <input id="range-startDate"><input id="range-endDate"><input id="range-datepicker">
            <select id="select" data-info="b"></select><input id="tags"><input id="auto">
            <section id="list"><div class="item-search-cont"><button class="list-search-btn"></button></div>
            <div class="empty-view-cont"></div><div class="cmlist-item-cont"></div><div class="pagination-cont"></div></section>`;
        const nav = new ui.CmPagination('#nav', { totalCount: 41, size: 10, pageCount: 3 });
        const pages = [];
        nav.onPageClick = (number, event) => pages.push([number, event.currentTarget.dataset.num]);
        nav.init();
        nav.init();
        nav.draw();
        for (const sel of ['[data-num="1"]', '[aria-label="Next"] span', '[data-num="4"]']) {
            document.querySelector('#nav ' + sel).click();
        }
        results.pages = [
            pages,
            nav.pageFirstNumber,
            nav.pageLastNumber,
            document.querySelector('#nav .active').textContent,
        ];
        const day = new ui.CmDatePicker('#day', {});
        const range = new ui.CmDatePicker('#range', {}, '', 'range');
        day.init();
        range.init();
        const start = 1712200000000,
            end = 1712500000000;
        day.setDate(start);
        range.setRangeDate(new Date(start), end);
        range.setRangeDate(0, end);
        results.dates = [
            day.getDate().getTime(),
            document.querySelector('#day').value,
            range.getRangeDate(),
            document.querySelector('#range-startDate').value,
            document.querySelector('#range-endDate').value,
        ];
        document.querySelector('#day-clear').click();
        range.clear();
        results.cleared = [document.querySelector('#day').value, range.getRangeDate()];
        const select = new ui.CmSelect('#select', { entityName: 'Role' });
        select.init();
        const calls = [];
        select.getGqlQuery = (type) => ({ type });
        select.getCacheName = (params) => 'Role_' + params.code;
        select.processGqlVariables = (type, variables, info) => ({ code: info.params.code });
        select.processListResponse = (response) => response.list;
        select.callGql = (query, info) => {
            calls.push(query.variables.code);
            info.successCallback(info.processResponse({ list: [{ value: 'b', title: '나' }] }));
        };
        select.changeOptionRemote({ code: 'test' });
        select.changeOptionRemote({ code: 'test' });
        results.options = [select.uiObject.value, select.uiObject.options.length, calls];
        const tags = new ui.CmTagUI('#tags', {
            tagInfo: {
                whitelist: [
                    { value: 'a', title: '가' },
                    { value: 'b', title: '나' },
                ],
            },
        });
        tags.init();
        tags.addTags(['a', 'b']);
        results.tags = [tags.getSelectedValues(), tags.getSelectedData().map((item) => item.title)];
        // Tagify는 beforeRemoveTag와 전환 효과가 끝난 뒤 remove를 알린다.
        await new Promise((resolve, reject) => {
            const timeout = setTimeout(() => reject(new Error('Tagify remove')), 3000);
            tags.uiObject.on('remove', () => {
                clearTimeout(timeout);
                resolve();
            });
            tags.remove('a');
        });
        results.tags.push(tags.getSelectedValues());
        tags.removeAll();
        results.tags.push(tags.getSelectedValues());
        const auto = new ui.CmAutocompUI('#auto', {
            autoConfig: {
                threshold: 3,
                events: {
                    input: {
                        selection: (event) => {
                            event.target.value = event.detail.selection.value.title;
                        },
                    },
                },
            },
        });
        auto.init();
        auto.uiObject.input.dispatchEvent(
            new CustomEvent('selection', { detail: { selection: { value: { title: '회사' } } } }),
        );
        results.auto = [auto.uiObject.input.value, auto.uiObject.threshold];
        const list = new ui.CmListUI('#list', {
            cache: true,
            entityName: 'Role',
            titleName: (item) => item.label,
            itemsInfo: [{ name: 'oid', key: true }],
            isSearch: true,
            isPagination: true,
            initFetchData: false,
            pageInfo: { size: 1, pageCount: 2 },
        });
        const actions = [];
        list.onSelected = function (id, event) {
            ui.CmListUI.prototype.onSelected.call(this, id, event);
            actions.push(['select', id, event?.currentTarget.dataset.id]);
        };
        list.listDataRemote = (info) => actions.push(['load', info.size, info.currentPage]);
        list.responseEmptyCallback = () => actions.push(['empty']);
        list.init();
        list.setUICache({ selectedId: 'b' });
        list.listCallback({
            result: {
                list: [
                    { oid: 'a', label: '<가>' },
                    { oid: 'b', label: '나' },
                ],
                pageInfo: { totalCount: 4 },
            },
        });
        const selected = list.selectedDataFirst().oid;
        document.querySelector('#list .cmlist-item-title').click();
        document.querySelector('#list [data-num="1"]').click();
        document.querySelector('#list .list-search-btn').click();
        results.list = [
            selected,
            list.selectedDataFirst().oid,
            list.getUICache().selectedId,
            actions,
            document.querySelector('#list .cmlist-item-title').textContent,
        ];
        list.listCallback({ result: { list: [], totalCount: 0 } });
        for (const item of [list, nav, day, range, tags, auto, select]) item.destroy();
        results.cleanup = document.querySelectorAll(
            '.flatpickr-calendar,.autoComplete_wrapper,.tagify',
        ).length;
        return results;
    }, Object.values(widgets));
}

async function checkWidgets(page) {
    return page.evaluate(async (widgets) => {
        const app = document.querySelector('#app');
        app.innerHTML = `<select id="sel" data-oid="b"></select><input id="date"><input id="date-datepicker">
            <input id="tag"><input id="ac"><div id="pager"></div><div id="items"></div>
            <div id="dual"><input class="list-condition"><div class="list-box left-list"><ul></ul></div>
            <div class="list-box right-list"><ul></ul></div><button class="to-right"><i></i></button>
            <button class="to-left-all"></button><button class="dual-list-box-btn-refresh"></button></div>`;
        const ids = ['sel', 'dual', 'date', 'ac', 'tag', 'pager', 'items'];
        const a = { id: 'a', text: '가' },
            b = { id: 'b', text: '나' };
        const options = [
            { entityName: 'test' },
            { listData: [a], wholeList: [a, b] },
            {},
            {},
            {},
            {},
            { initFetchData: false },
        ];
        const bindings = [];
        const container = document.createElement('div');
        container.dataset.nowWidget = 'Pagination';
        container.node = { props: { value: { pageSize: 20, pageCount: 4 } } };
        app.append(container);
        container.append(document.getElementById('pager'));
        for (const [file, name] of Object.entries(widgets)) {
            const [component] = Object.values(
                await import('/src/a2ui/components/' + file + '.component.js'),
            );
            const index = bindings.length;
            const element = document.getElementById(ids[index]);
            const binding = component.bind(element, options[index]);
            binding.init();
            binding.init();
            if (!(binding.instance instanceof nowJS.ui[name])) throw Error(name);
            bindings.push(binding);
        }
        const [select, dual, , auto, , pager] = bindings.map((b) => b.instance);
        if (pager.pageCount !== 4 || pager.size !== 20) throw Error('A2UI pagination options');
        const pending = [];
        select.getGqlQuery = () => ({});
        select.callGql = (query, info) => pending.push(info.successCallback);
        select.changeOptionRemote();
        select.changeOptionRemote();
        pending[1]([{ value: 'b', title: '나' }]);
        pending[0]([{ value: 'a', title: '가' }]);
        const values = [select.uiObject.value];
        select.getCacheName = () => 'empty';
        select.changeOptionRemote();
        pending[2](null);
        values.push(select.uiObject.options.length);
        auto.uiObject.input.dispatchEvent(
            new CustomEvent('selection', { detail: { selection: { value: '회사' } } }),
        );
        values.push(auto.uiObject.input.value);
        for (const sel of [
            '.left-list li',
            '.to-right i',
            '.to-left-all',
            '.dual-list-box-btn-refresh',
        ]) {
            document.querySelector(sel).click();
            values.push(dual.getUpdateList());
        }
        for (const binding of bindings) binding.destroy();
        document.querySelector('.left-list li').click();
        if (document.querySelector('.left-list .selected')) throw Error('destroy');
        const remote = new nowJS.ui.CmDualListBox('#dual', {
            queryName: 'listRoles',
            filterName: 'user',
            wholeList: [a, b],
            initFetchData: false,
        });
        nowJS.gql.setQuery('listRoles', { operationName: 'listRoles', query: 'query listRoles' });
        remote.callGql = (query, info) => {
            values.push(query.variables);
            info.successCallback({ result: [b] });
        };
        remote.init();
        remote.reload('u');
        values.push(remote.selectedData());
        remote.destroy();
        return values;
    }, widgets);
}

async function checkCrud(page) {
    const requests = [];
    await page.route('**/graphql', (route) => {
        const { operationName, variables } = route.request().postDataJSON();
        requests.push([operationName, variables.searchParam.page]);
        const list =
            variables.searchParam.page === 0
                ? [{ oid: 'first', codeName: '첫째' }]
                : [{ oid: 'second', codeName: '둘째' }];
        return route.fulfill({
            json: { data: { shareCode: { result: { list, totalCount: 3 } } } },
        });
    });
    await page.evaluate(() => {
        const app = document.querySelector('#app');
        app.innerHTML = `<div id="crud"><div class="item-input-cont-wrap"><form class="item-input-form"></form></div></div>
            <div id="grid"><input class="selected-values"></div>
            <div id="codes"><div class="pagination-cont"></div><div class="cmlist-item-cont"></div></div>`;
        const { info, ui } = nowJS;
        const form = new ui.CmCrud('#crud', {
            inputform: true,
            entityName: 'Sample',
            itemsInfo: [
                { name: 'day', input: info.createDataPicker() },
                { name: 'company', input: info.createAutoComplete() },
                { name: 'code', input: { type: 'tag', tplId: 'input-tag-tpl' } },
            ],
        });
        form.init();
        const map = form.uiCompMap;
        if (!(
            map['input-day'] instanceof ui.CmDatePicker &&
            map['input-company'] instanceof ui.CmAutocompUI &&
            map['input-code'] instanceof ui.CmTagUI
        ))
            throw Error('uiCompMap');
        form.setFormInputValue('input', 'day', { day: 1712200000000 });
        if (form.getEditValue('day') !== '1712200000000') throw Error('edit');
        form.clearFormInputValue('input', 'day');
        if (form.getEditValue('day') !== '') throw Error('clear');
        form.destroy();
        const grid = new ui.CmGrid(
            '#grid',
            { entityName: 'User', itemsInfo: [], selectTitleName: 'title' },
            { type: 'select' },
        );
        grid.init();
        grid.deselectByAltId = (id) => {
            app.dataset.removed = id;
        };
        grid.onGridRowSelected({ _id: 'abc', title: '사용자' });
        if (grid.selectedTagDataFirst()?.title !== '사용자') throw Error('grid selection');
        grid.tagUI.remove('abc');
        const codes = new ui.CmListUI('#codes', {
            entityName: 'ShareCode',
            queryUrl: '/graphql',
            isPagination: true,
            pageInfo: { size: 1 },
            itemsInfo: [
                { name: 'oid', key: true },
                { name: 'codeName', isTitle: true },
            ],
        });
        codes.init();
        window.cleanup = () => {
            grid.destroy();
            codes.destroy();
        };
    });
    await page.waitForSelector('#app[data-removed="abc"]');
    await page.locator('#codes [data-num="1"]').click();
    await page.waitForSelector('#codes .page-link.active[data-num="1"]');
    await page.waitForSelector('#codes .cmlist-item.active[data-id="second"]');
    assert.equal((await page.locator('#codes .cmlist-item.active').textContent()).trim(), '둘째');
    assert.deepEqual(requests, [
        ['listWithPageShareCode', 0],
        ['listWithPageShareCode', 1],
    ]);
    await page.evaluate(() => window.cleanup());
}

test('기존 7개 클래스와 Vite의 공개 API, 이벤트, 데이터, A2UI 연결을 비교한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const results = [];
    for (const classic of [true, false]) {
        const page = await openPage();
        if (classic) {
            for (const [name, path] of Object.entries({
                tag: resolve(root, 'node_modules/@yaireo/tagify/dist/tagify.js'),
                auto: resolve(
                    root,
                    'node_modules/@tarekraafat/autocomplete.js/dist/autoComplete.min.js',
                ),
                original: resolve(base, 'ui/cm/cm.ui.base.comp.js'),
            })) {
                await page.route('**/' + name + '.js', (route) =>
                    route.fulfill({ path, contentType: 'text/javascript' }),
                );
                await page.addScriptTag({ url: '/' + name + '.js' });
            }
        }
        results.push(await compare(page));
        if (!classic) {
            const css = await page.evaluate(() =>
                Array.from(document.styleSheets, (sheet) =>
                    Array.from(sheet.cssRules, (rule) => rule.cssText).join(' '),
                ).join(' '),
            );
            for (const selector of ['.flatpickr-calendar', '.autoComplete_wrapper', '.tagify']) {
                assert.ok(css.includes(selector), selector);
            }
            const clean = { addedItems: [], removeItems: [] };
            assert.deepEqual(await checkWidgets(page), [
                'b',
                1,
                '회사',
                clean,
                { addedItems: ['b'], removeItems: [] },
                { addedItems: [], removeItems: ['a'] },
                clean,
                { user: 'u' },
                [{ id: 'b', text: '나' }],
            ]);
            await checkCrud(page);
        }
        assert.deepEqual(await page.evaluate(() => window.violations), []);
        await page.close();
    }
    assert.deepEqual(errors, []);
    const [before, after] = results;
    for (const name of Object.values(widgets)) {
        const methods = new Map(after[name].map((row) => [row[0], row]));
        assert.deepEqual(
            before[name].map(([key]) => methods.get(key)),
            before[name],
        );
        delete before[name];
        delete after[name];
    }
    // 기존 목록은 검색 시에도 2페이지를 재요청했다. 새 목록은 검색만 첫 페이지로 돌아간다.
    assert.deepEqual(before.list[3].slice(2, 4), [['load', 1, 1], ['load', 1, 1]]);
    assert.deepEqual(after.list[3].slice(2, 4), [['load', 1, 1], ['load', 1, 0]]);
    before.list[3][3] = ['load', 1, 0];
    assert.deepEqual(after, before);
    assert.equal(after.cleanup, 0);
    assert.deepEqual(after.options, ['b', 2, ['test']]);
    assert.equal(after.auto[0], '회사');
    assert.deepEqual(after.pages, [
        [
            [1, '1'],
            [3, '3'],
            [4, '4'],
        ],
        2,
        4,
        '5',
    ]);
    assert.deepEqual(after.tags, [['a', 'b'], ['가', '나'], ['b'], []]);
    assert.deepEqual(after.cleared, ['', []]);
});
