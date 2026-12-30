'use strict';
const assert = require('node:assert/strict');
const { resolve } = require('node:path');
const { test } = require('node:test');
const { startBrowser, base } = require('./nowjs-browser.cjs');

async function load(page, file) {
    const url = '/fixture/' + file;
    await page.route('**' + url, (route) =>
        route.fulfill({
            path: resolve(base, file),
            contentType: 'text/javascript',
        }),
    );
    await page.addScriptTag({ url });
}

test('BaseUiUtil의 원본 정적 메서드 13개, 화면별 설정과 A2UI 프리셋을 비교한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const snapshots = [];
    for (const legacy of [true, false]) {
        const page = await openPage();
        if (legacy) await load(page, 'ui/base.ui.comp.js');
        snapshots.push(
            await page.evaluate(async () => {
                const { A2GridComponent } = await import('/src/a2ui/components/grid/grid.component.js');
                const { BaseUiUtil: util, CmDataTable, CmWubTree } = nowJS.ui;
                const api = Object.getOwnPropertyNames(util)
                    .filter((k) => typeof util[k] === 'function')
                    .sort()
                    .map((k) => [k, util[k].length]);
                const app = document.querySelector('#app');
                const capture = (control) => {
                    const { selector, prefix, type, isInit, uiInfo, initFetchData } = control;
                    return {
                        selector,
                        prefix,
                        type,
                        isInit,
                        initFetchData,
                        grid: control instanceof CmDataTable,
                        tree: control instanceof CmWubTree,
                        uiInfo: JSON.parse(
                            JSON.stringify(uiInfo, (_, v) =>
                                typeof v === 'function' ? '[function]' : v,
                            ),
                        ),
                    };
                };
                const presets = [];
                for (const [method, preset] of [
                    ['getUserSelectGrid', 'userSelect'],
                    ['getCompanySelectGrid', 'companySelect'],
                    ['getCodeSelectGrid'],
                    ['getPermSelectGrid', 'permSelect'],
                    ['getIpFilterInputGrid', 'ipFilterInput'],
                ]) {
                    presets.push(capture(util[method]({ selector: '#app' })));
                    const options = {
                        selector: '#app',
                        prefix: 'custom',
                        entityType: 'USER',
                        toUiInfo: { selectMode: 'multi', formUnchangedList: ['entityOid'] },
                    };
                    const control = preset
                        ? A2GridComponent.controllerFactory(app, { preset, options })()
                        : util[method](options);
                    presets.push(capture(control));
                }
                const log = [];
                const gridOptions = {
                    entity: 'ShareCode',
                    wrapSel: '#app',
                    params: { prefix: 'in', type: 'input' },
                    toUiInfo: { cache: false, initFetchData: false },
                };
                const grid = util.getPageGrid(gridOptions, (uiInfo, infos) => {
                    log.push([
                        infos === gridOptions,
                        infos.uiType,
                        uiInfo.cache,
                        uiInfo.validate.rules.code.required,
                    ]);
                    uiInfo.gridInfo.paging = false;
                });
                const treeOptions = {
                    entity: 'HrGroup',
                    uiType: 'WubtreeInfoSelect',
                    wrapSel: '#app',
                    toUiInfo: { rootAddDisable: true },
                };
                const tree = util.getPageTree(treeOptions, (uiInfo, infos) => {
                    log.push([infos === treeOptions, infos.uiType, uiInfo.rootAddDisable]);
                    nowJS.info.getItemInfo(uiInfo, 'groupType').input = {
                        type: 'hidden',
                        defaultValue: 'DEPT',
                    };
                });
                return { api, presets, grid: capture(grid), tree: capture(tree), log, violations };
            }),
        );
        await page.close();
    }
    assert.deepEqual(snapshots[1], snapshots[0]);
    const { api, grid, tree, log, violations } = snapshots[1];
    assert.equal(api.length, 13);
    assert.ok(grid.grid && tree.tree && !grid.isInit && !tree.isInit);
    assert.deepEqual(log, [
        [true, 'DataTableInfo', false, true],
        [true, 'WubtreeInfoSelect', true],
    ]);
    assert.deepEqual(violations, []);
    assert.deepEqual(errors, []);
});

test('기존 ShareCode 화면에서 검색한 코드 유형을 등록 폼으로 전달한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    const calls = [];
    await page.route('**/graphql', (route) => {
        const { operationName, variables } = route.request().postDataJSON();
        const keyword = variables.searchParam.columnList.find(
            (c) => c.column === 'codeType',
        )?.keyword;
        calls.push([operationName, keyword]);
        const list = [
            {
                oid: 'a',
                codeType: 'JOB',
                code: 'DEV',
                codeName: keyword ? '개발' : '전체',
                itemStatus: 'ENABLED',
            },
        ];
        return route.fulfill({
            json: { data: { shareCode: { result: { list, totalCount: 1 } } } },
        });
    });
    await page.evaluate(() => {
        document.querySelector('#app').innerHTML = `<div id="grid-ShareCode-cont-wrap">
          <div class="item-filter"><form class="item-filter-form"></form></div>
          <button class="row-add-btn">등록</button><table class="grid-table"></table>
          <div class="item-input-cont-wrap"><input class="item-input-type"><form class="item-input-form"></form></div>
          <div class="item-view-cont-wrap"><div class="item-view-form"></div></div>
        </div>`;
        Object.assign(nowJS.info.getInfo('ShareCodeGrid'), { isInputPage: true, isViewPage: true });
    });
    await load(page, 'pagejs/share/admin.share.code.js');
    await page.locator('.grid-table tbody').getByText('전체', { exact: true }).waitFor();
    await page.locator('.item-filter-form select[name=codeType]').selectOption('JOB');
    await page.locator('.grid-table tbody').getByText('개발', { exact: true }).waitFor();
    await page.locator('.row-add-btn').first().click();
    assert.equal(await page.locator('.item-input-form select[name=codeType]').inputValue(), 'JOB');
    assert.deepEqual(calls, [
        ['listWithPageShareCode', undefined],
        ['listWithPageShareCode', 'JOB'],
    ]);
    assert.deepEqual(await page.evaluate(() => violations), []);
    assert.deepEqual(errors, []);
});
