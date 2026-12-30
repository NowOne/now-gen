'use strict';

const { test } = require('node:test');
const assert = require('node:assert/strict');
const { resolve } = require('node:path');
const { startBrowser, base } = require('./nowjs-browser.cjs');
const admin = require('../../../ui/runtime/browser/admin-fixture.cjs');

async function script(page, file, dir = base) {
    const url = '/fixture/' + file;
    await page.route('**' + url, (route) =>
        route.fulfill({ path: resolve(dir, file), contentType: 'text/javascript' }),
    );
    await page.addScriptTag({ url });
}

async function exercise(page, classic) {
    if (classic) await script(page, 'ui/cm/cm.grid.js');
    if (classic) await script(page, 'ui/cm/cm.ui.compound.js');
    return page.evaluate((classic) => {
        const { ui, info } = nowJS;
        const methods = Object.getOwnPropertyNames(ui.CmGrid.prototype)
            .sort()
            .map((name) => {
                const d = Object.getOwnPropertyDescriptor(ui.CmGrid.prototype, name);
                return [name, d.value?.length, !!d.get, !!d.set];
            });
        const log = [];
        document.getElementById('app').innerHTML = `
        <div id="g"><div class="toolbar"><select class="grid-page-size"></select></div>
        <span class="card-title"><span class="sub-title"></span></span>
        <div class="item-list-cont-wrap"></div></div>
        <div id="edit"><input class="item-input-type"><form class="item-input-form"></form>
        <button class="item-input-btn-ok"></button><button class="item-input-btn-close"></button></div>
        <div id="view"><div class="item-view-form"></div><button class="item-view-btn-close"></button></div>`;
        const grid = new ui.CmGrid('#g', {
            entityName: 'Demo',
            inputform: true,
            viewform: true,
            filter: true,
            remove: true,
            inputBaseSel: '#edit',
            viewBaseSel: '#view',
            inputFlat: true,
            viewFlat: true,
            toolbar: { show: true, pageSizeList: [5, 15] },
            validate: { rules: { title: { required: true } } },
            itemsInfo: [
                { name: 'oid', key: true, input: info.createHidden({ add: 'disable' }) },
                { name: 'title', input: info.createInputText(), view: info.createTextView() },
            ],
        });
        grid.initExt = () => log.push('init');
        grid.init();
        grid.init();
        grid.initPageSizeEvent();
        if (!classic) grid.initEvent();
        const group = new ui.CmNaviGrid({ grid: { uiInfo: grid.uiInfo }, navi: {} });
        group._grid = grid;
        group.onGridAddItem = () => log.push(['add', grid.getInputAltId()]);
        group.onGridEditItem = (item, source) => log.push(['edit', item.oid, source]);
        group.bindGridActionHandlers();
        const $el = (sel) => document.querySelector(sel);
        const click = (sel) => $el(sel).click();
        for (const name of [
            'reload-btn',
            'item-filter-btn-ok',
            'row-add-btn',
            'row-edit-btn',
            'row-view-btn',
            'row-remove-btn',
        ]) {
            $el('#g').insertAdjacentHTML(
                'beforeend',
                '<button class="' + name + '" data-altid="x:1"><i></i></button>',
            );
        }
        const reload = (...args) => log.push(['reload', ...args]);
        grid.reload = reload;
        grid.localList = () => [{ _id: 'x:1', oid: '1', title: '기존' }];
        grid.setPageSize = (size) => log.push(['size', size]);
        grid.getPageSize = () => 15;
        grid.syncPageSize();
        $el('.grid-page-size').dispatchEvent(new Event('change', { bubbles: true }));
        grid.setSubTitle('<부제>');
        const original = grid.onOpenEdit;
        grid.onOpenEdit = function (e) {
            log.push([e.currentTarget.className, this._getAltId(e), this.getInputAltId()]);
            original.call(this, e);
        };
        grid.afterOkValidate = (type) => {
            log.push(['validate', type]);
            return true;
        };
        grid.editGql = (opts) => {
            log.push(['save', opts.type, opts.altId]);
            opts.successCallback();
        };
        grid.addGql = (opts) => {
            log.push(['save', opts.type, grid.getInputFormData()]);
            opts.successCallback();
        };
        grid.openRemove = (id, opts) => {
            log.push(['remove', id]);
            opts.successCallback({ ok: true });
        };
        click('.reload-btn i');
        click('.item-filter-btn-ok i');
        click('.row-edit-btn i');
        click('.item-input-btn-ok');
        click('.item-input-btn-close');
        click('.row-add-btn i');
        click('.item-input-btn-ok');
        grid.setEditValue('title', ' 추가 ');
        click('.item-input-btn-ok');
        click('.item-input-btn-close');
        click('.row-view-btn i');
        log.push(grid.getViewValue('title'));
        click('.item-view-btn-close');
        click('.row-remove-btn i');
        const result = {
            methods,
            log,
            uiName: grid.uiName(),
            sizes: Array.from($el('.grid-page-size').options, (o) => o.value),
            subtitle: $el('.sub-title').textContent,
        };
        let external = 0;
        jQuery('#edit,#g').on('click.page', () => external++);
        grid.destroy();
        click('.reload-btn i');
        click('.item-input-btn-ok');
        if (!classic && external !== 2) throw Error('업무 이벤트 해제');
        if ($el('.item-input-form').children.length || $el('.item-view-form').children.length)
            throw Error('폼 정리');
        return result;
    }, classic);
}

test('CmGrid 원본과 공개 메서드, 복합 화면, 동적 행 버튼 및 검증 순서를 비교한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const results = [];
    for (const classic of [true, false]) {
        const page = await openPage();
        results.push(await exercise(page, classic));
        assert.deepEqual(await page.evaluate(() => window.violations), []);
        await page.close();
    }
    assert.deepEqual(errors, []);
    assert.deepEqual(results[1], results[0]);
    assert.equal(results[1].methods.length, 59);
    assert.deepEqual(results[1].sizes, ['5', '15']);
    assert.equal(results[1].subtitle, '<부제>');
    assert.deepEqual(results[1].log, [
        'init',
        ['size', 15],
        ['reload', false],
        ['reload', true],
        ['row-edit-btn', 'x:1', 'x:1'],
        ['edit', '1', 'local'],
        ['validate', 'edit'],
        ['save', 'edit', 'x:1'],
        ['reload', false, {}],
        ['add', null],
        ['validate', 'add'],
        ['save', 'add', { title: '추가' }],
        ['reload', true, {}],
        '기존',
        ['remove', 'x:1'],
        ['reload', false, { response: { ok: true } }],
    ]);
});

test('HTTP 오류와 재시도에서 로딩과 조회 Promise가 끝난다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    let attempt = 0;
    await page.route('**/graphql', (route) => {
        const status = [500, 401, 403, 0, 200][attempt++];
        if (!status) return route.abort();
        if (status === 200)
            return route.fulfill({
                json: { data: { shareCode: { result: { list: [{ oid: 'r' }], totalCount: 1 } } } },
            });
        return route.fulfill({ status, json: { message: 'error' } });
    });
    await page.evaluate(() => {
        const grid = new nowJS.ui.CmGrid('#app', {
            entityName: 'ShareCode',
            queryUrl: '/graphql',
            itemsInfo: [{ name: 'oid', key: true }],
        });
        grid.init();
        window.statuses = [];
        let loading = 0;
        nowJS.web.showLoading = () => loading++;
        nowJS.web.hideLoading = () => loading--;
        nowJS.web.alert = () => {};
        (async () => {
            for (let i = 0; i < 5; i++) {
                try {
                    const result = await grid.loadGridData();
                    statuses.push(result.list[0]._id);
                } catch (e) {
                    statuses.push(e.status);
                }
            }
            grid.destroy();
            window.balance = loading;
        })();
    });
    await page.waitForFunction(() => window.balance !== undefined);
    assert.deepEqual(await page.evaluate(() => [statuses, balance, violations]), [
        [500, 401, 403, 0, 'r'],
        0,
        [],
    ]);
    assert.deepEqual(errors, []);
});

for (const name of ['CmDataTable', 'CmTabulator']) {
    const dt = name === 'CmDataTable';
    test(
        name + ' 실제 렌더링과 선택 복원, reInit 및 A2UI 연결',
        async (t) => {
            const { openPage, errors } = await startBrowser(t);
            const page = await openPage();
            await page.route('**/graphql', (route) => {
                const {
                    variables: {
                        searchParam: { page },
                    },
                } = route.request().postDataJSON();
                return route.fulfill({
                    json: {
                        data: {
                            shareCode: {
                                result: {
                                    list: [{ oid: String(page), codeName: 'row' + page }],
                                    totalCount: 30,
                                },
                            },
                        },
                    },
                });
            });
            await page.evaluate(async (dt) => {
                const { A2GridComponent } = await import('/src/a2ui/components/grid/grid.component.js');
                const { A2TabulatorComponent } =
                    await import('/src/a2ui/components/grid/tabulator.component.js');
                const component = dt ? A2GridComponent : A2TabulatorComponent;
                const root = document.querySelector('#app');
                root.innerHTML =
                    '<input class="selected-values">' +
                    (dt ? '<table class="grid-table"></table>' : '<div class="grid-table"></div>');
                window.config = () => ({
                    entityName: 'ShareCode',
                    queryUrl: '/graphql',
                    selectMode: 'multi',
                    selectTitleName: 'codeName',
                    itemsInfo: [
                        { name: 'oid', key: true },
                        { name: 'codeName', title: '코드명', header: true },
                    ],
                    gridInfo: dt
                        ? { select: { style: 'multi' }, layout: { topEnd: null } }
                        : { paginationSize: 10 },
                });
                const Grid = nowJS.ui[component.controller];
                const grid = (window.grid = component.createController(Grid, root, config(), {
                    type: 'select',
                }));
                if (!(grid instanceof nowJS.ui.CmGrid)) throw Error('상속');
                window.rendered = 0;
                grid.drawExt = () => rendered++;
                grid.init();
            }, dt);
            await page.waitForFunction(() => rendered > 0);
            await page.evaluate(() => {
                grid.reload(true);
            });
            await page.waitForFunction(() => !!grid.getItem('0'));
            await page.evaluate(() => {
                grid.selectByAltId('0');
            });
            await page.waitForFunction(() => grid.selectedTagDataFirst()?.title === 'row0');
            await page.evaluate(() => {
                grid.goPage(1);
            });
            await page.waitForFunction(() => !!grid.getItem('1'));
            await page.evaluate(() => {
                grid.goPage(0);
            });
            await page.waitForFunction(() => grid.selected(0) && grid.getItem('0') !== null);
            await page.evaluate(() => {
                grid.tagUI.remove('0');
            });
            await page.waitForFunction(() => !grid.selected(0));
            await page.evaluate(() => {
                rendered = 0;
                grid.reInit(config());
            });
            await page.waitForFunction(() => rendered > 0 && grid.getItem('0') !== null);
            assert.deepEqual(
                await page.evaluate(() => {
                    const count = document.querySelectorAll('.tagify').length;
                    if (!grid.uiInfo.checkbox) throw Error('선택 Grid 재초기화 후 체크박스 누락');
                    grid.destroy();
                    return [count, grid.uiObject, grid.tagUI, window.violations];
                }),
                [1, null, null, []],
            );
            assert.deepEqual(errors, []);
        },
    );
}

test('복합 클래스 3개의 원본 API, 초기화, 선택과 CRUD 후크 호출 순서를 비교한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const results = [];
    for (const classic of [true, false]) {
        const page = await openPage();
        if (classic) await script(page, 'ui/cm/cm.ui.compound.js');
        results.push(
            await page.evaluate(() => {
                const { CmNaviGrid, CmListNaviGrid, CmTreeNaviGrid, CmGrid } = nowJS.ui;
                const api = [CmNaviGrid, CmListNaviGrid, CmTreeNaviGrid].map((C) =>
                    Object.getOwnPropertyNames(C.prototype)
                        .sort()
                        .map((key) => {
                            const d = Object.getOwnPropertyDescriptor(C.prototype, key);
                            return [key, d.value?.length, !!d.get, !!d.set];
                        }),
                );
                const log = [];
                CmGrid.prototype.onAddItem = function () {
                    log.push(['add', this.selector]);
                };
                CmGrid.prototype.onEditItem = function (item, type) {
                    log.push(['edit', this.selector, item, type]);
                };
                for (const Group of [CmListNaviGrid, CmTreeNaviGrid]) {
                    const item = { oid: 'g', name: '기획' };
                    const group = new Group({
                        navi: {
                            selector: '#nav',
                            treeType: 'WubTree',
                            uiInfo: { cache: true },
                            initFilterValues: { active: 'Y' },
                        },
                        grid: { selector: '#child', uiInfo: {}, initEditValues: { kind: 'A' } },
                        toGrid: {
                            filter: { oid: 'parent' },
                            edit: { oid: 'parent', name: 'parent-title' },
                            subTitle: 'name',
                        },
                        check: {
                            columns: ['parent'],
                            alertMsg: (name) => log.push(['required', name]),
                        },
                    });
                    const { navi, grid } = group;
                    if (!(group instanceof CmNaviGrid)) throw Error('상속');
                    navi.assertReady = () => {};
                    navi.init = () => log.push('navi');
                    grid.init = () => log.push(['grid', grid.initFetchData]);
                    group.initEvent = () => log.push('events');
                    navi.getUICache = () => ({});
                    navi.setUICache = (cache) => log.push(['cache', cache]);
                    navi.onSelectedCustom = (...args) => log.push(['custom', ...args]);
                    navi.getItem = () => item;
                    navi.selectedDataFirst = () => item;
                    navi.getFirstSelected = () => item.oid;
                    grid.getFilterValue = grid.getEditValue = () => '';
                    navi.setFilterValue = (...args) => log.push(['initial', ...args]);
                    grid.setFilterValue = (...args) => log.push(['filter', ...args]);
                    grid.setEditValue = (...args) => log.push(['input', ...args]);
                    grid.setSubTitle = (title) => log.push(['title', title]);
                    grid.reload = (reset) => log.push(['reload', reset]);
                    grid.clear = () => log.push('clear');
                    group.init();
                    group.init();
                    grid.onReload();
                    grid.onFilterOk();
                    grid.onOpenAdd();
                    navi.onSelected('g', 'click', 'native');
                    grid.onAddItem();
                    grid.onEditItem('row', 'local');
                    navi.responseEmptyCallback?.({});
                    navi.destroy = () => log.push('destroy navi');
                    grid.destroy = () => log.push('destroy grid');
                    group.destroy();
                }
                return { api, log, violations };
            }),
        );
        await page.close();
    }
    assert.deepEqual(results[1], results[0]);
    assert.deepEqual(results[1].violations, []);
    assert.deepEqual(errors, []);
});

test('목록·트리와 A2UI에서 실제 선택을 필터, 부제목 및 등록·수정 폼으로 한 번 전달한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    for (const tree of [false, true]) {
        const page = await openPage();
        await page.evaluate(async (tree) => {
            const { A2SelectionBindings } = await import('/src/a2ui/catalog/selection.binding.js');
            const { A2TreeGridComponent } =
                await import('/src/a2ui/components/compound/tree-grid.component.js');
            const { A2ListGridComponent } =
                await import('/src/a2ui/components/compound/list-grid.component.js');
            const Component = tree ? A2TreeGridComponent : A2ListGridComponent;
            const { info } = nowJS;
            document.querySelector('#app').innerHTML = `<div id="nav">
                <div class="cmtree" style="height:240px"></div><div class="cmlist-item-cont"></div>
                <div class="pagination-cont"></div></div><div id="child" data-now-widget="Grid">
                <div class="card-title"><span class="sub-title"></span></div>
                <div class="item-filter"><form class="item-filter-form"></form></div>
                <div class="item-input-cont-wrap"><input class="item-input-type"><form class="item-input-form"></form></div>
                <table class="grid-table"></table></div>`;
            const nav = document.querySelector('#nav'),
                child = document.querySelector('#child');
            const rows = [
                { oid: 'p1', _id: 'p1', name: '본사' },
                { oid: 'p2', _id: 'p2', name: '지사' },
            ];
            const config = {
                navi: {
                    selector: '#nav',
                    treeType: 'WubTree',
                    uiInfo: {
                        entityName: 'Parent',
                        cache: false,
                        itemsInfo: [{ name: 'oid', key: true }],
                        titleName: 'name',
                        ...(tree
                            ? { treeInfo: info.getInfo('WubtreeInfoSelect', true) }
                            : { listData: rows }),
                    },
                },
                grid: {
                    selector: '#child',
                    uiInfo: {
                        entityName: 'Child',
                        inputform: true,
                        isInputPage: true,
                        filter: true,
                        cache: false,
                        itemsInfo: [
                            {
                                name: 'parentOid',
                                input: info.createHidden(),
                                filter: info.createHidden(),
                            },
                            { name: 'title', header: true, input: info.createInputText() },
                        ],
                    },
                },
                check: { columns: ['parentOid'] },
            };
            const { widget } = Component.navigation(config.navi);
            nav.dataset.nowWidget = widget;
            nav.node = { componentId: 'left' };
            child.node = { componentId: 'right' };
            window.bindings = new A2SelectionBindings([
                { id: 'left', component: tree ? 'A2TreeUI' : 'A2ListUI' },
                {
                    id: 'right',
                    component: 'A2GridUI',
                    binding: {
                        source: 'left',
                        filter: { oid: 'parentOid' },
                        edit: { oid: 'parentOid' },
                        subTitle: 'name',
                    },
                },
            ]);
            window.group = bindings.compound(widget, nav, child, config, (options) =>
                Component.controllerFactory(nav, options)(),
            );
            if (tree) group.navi.listDataRemote = (opts) => opts.successCallback({ list: rows });
            window.filters = [];
            group.grid.listDataRemote = (opts) => {
                const id = group.grid.getFilterValue('parentOid');
                filters.push(id);
                opts.successCallback({ result: { list: [{ title: id }], totalCount: 1 } });
            };
            window.selected = [];
            const select = group.onNaviSelected.bind(group);
            group.onNaviSelected = (id, event) => {
                selected.push(id);
                return select(id, event);
            };
            window.external = 0;
            jQuery(nav)
                .add(child)
                .on('business.user', () => external++);
            group.init();
            group.init();
        }, tree);
        await page.waitForFunction(() => group.grid.localList()?.[0]?.title === 'p1');
        await page
            .locator(tree ? '.wb-title' : '.cmlist-item-title')
            .filter({ hasText: '지사' })
            .click();
        await page.waitForFunction(() => group.grid.localList()?.[0]?.title === 'p2');
        const result = await page.evaluate(() => {
            const { grid, navi } = group;
            grid.openAdd();
            const added = grid.getEditValue('parentOid');
            grid.onEditItem({ title: '수정' }, 'local');
            const edited = grid.getEditValue('parentOid');
            const title = document.querySelector('.sub-title').textContent;
            group.destroy();
            group.destroy();
            bindings.destroy();
            jQuery('#nav,#child').trigger('business');
            return [
                selected,
                filters,
                added,
                edited,
                title,
                navi.uiInfo,
                grid.uiInfo,
                external,
                violations,
            ];
        });
        assert.deepEqual(result, [
            ['p1', 'p2'],
            ['p1', 'p2'],
            'p2',
            'p2',
            '지사',
            null,
            null,
            2,
            [],
        ]);
        await page.close();
    }
    assert.deepEqual(errors, []);
});

test('A2UI 부서별 사용자는 선택 전 조회를 보류하고 부서 키를 조회와 등록에 전달한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    const calls = [];
    await page.route('**/graphql', (route) => {
        const { operationName, variables } = route.request().postDataJSON();
        if (operationName === 'getHrUser') {
            calls.push([operationName, variables]);
            return route.fulfill({
                json: { data: { hrUser: { item: { oid: 'u1', userName: '직원 상세' } } } },
            });
        }
        const fields = Object.fromEntries(
            variables.searchParam.columnList.map(({ column, keyword }) => [column, keyword]),
        );
        calls.push([operationName, fields]);
        const tree = operationName === 'listWithPageHrGroup';
        const list = tree
            ? [{ oid: 'dept1', groupName: '개발팀', parentOid: '', itemStatus: 'ENABLED' }]
            : [
                  {
                      oid: 'member1',
                      orgYn: 'Y',
                      jobOid: 'job1',
                      jobName: '개발자',
                      joinTime: 1700000000000,
                      groupOid: 'dept1',
                      userOid: 'u1',
                      userName: '직원',
                      itemStatus: 'ENABLED',
                  },
              ];
        return route.fulfill({
            json: {
                data: { [tree ? 'hrGroup' : 'hrGroupUser']: { result: { list, totalCount: 1 } } },
            },
        });
    });
    await page.evaluate(() => {
        nowJS.a2ui = { adapters: new Map() };
        nowJS.gql.fetchShareCode = (_, done) => done({ list: [] });
    });
    await page.evaluate(async () => {
        const { A2ModalComponent } = await import('/src/a2ui/components/modal/modal.component.js');
        const { RequestScope } = await import('/src/a2ui/pagejs/request-scope.js');
        const requests = new RequestScope(() => true);
        const { A2GridComponent } = await import('/src/a2ui/components/grid/grid.component.js');
        const { default: membership } = await import('/src/a2ui/adapters/membership.js');
        const root = document.querySelector('#app');
        root.innerHTML = `<div id="grid-select-HrUser-cont-wrap"><input class="selected-values"><table class="grid-table"></table></div>
        <div id="item-view-HrUser-modal" class="modal"><div class="modal-dialog"><div class="modal-content">
        <div class="item-view-cont-wrap"><div class="item-view-form"></div><div class="card-footer"></div></div></div></div></div>
        <div id="tree-simple-HrGroup-cont-wrap"><div class="cmtree" style="height:250px"></div></div>
        <div id="grid-HrGroupUser-cont-wrap">
            <div class="item-filter"><form class="item-filter-form"></form></div>
            <div class="item-input-cont-wrap"><input class="item-input-type"><form class="item-input-form"></form></div>
            <table class="grid-table"></table></div>`;
        let detail;
        window.actions = [];
        membership({
            now: nowJS,
            root,
            page: { route: 'hr-dept-user' },
            createPresetGrid: (preset, options) =>
                (window.picker = A2GridComponent.controllerFactory(
                    root.querySelector(options.selector),
                    { preset, options },
                )()),
            create(type, selector, info, params) {
                detail = window.detail = A2ModalComponent.controllerFactory(
                    root.querySelector(selector),
                    info,
                    params,
                )();
                requests.observe(detail);
                return detail;
            },
            createCompound(type, config) {
                Object.assign(config.grid.uiInfo, { isInputPage: true, viewform: false });
                config.toGrid = { filter: { oid: 'groupOid' }, edit: { oid: 'groupOid' } };
                return (window.group = new nowJS.ui.CmTreeNaviGrid(config));
            },
            requests: {
                cancel(target) {
                    requests.cancel(target);
                    actions.push(target === detail ? 'detail' : 'grid');
                },
                begin: () => () => true,
            },
            set: (key, value) => actions.push([key, value]),
            wrap(target, name, fn) {
                const original = target[name].bind(target);
                target[name] = (...args) => fn(original, ...args);
            },
            observe() {},
            refreshWith() {},
            start: (obj) => obj.init?.(),
        });
    });
    const dept = page.locator('.wb-title').filter({ hasText: '개발팀' });
    await dept.waitFor();
    assert.equal(await page.locator('#grid-HrGroupUser-cont-wrap').isVisible(), false);
    assert.deepEqual(calls, [
        ['listWithPageHrGroup', { itemStatus: 'ENABLED', groupType: 'DEPT' }],
    ]);
    await dept.click();
    await page.waitForFunction(() => group.grid.localList()?.[0]?.userOid === 'u1');
    await page.locator('#grid-HrGroupUser-cont-wrap tbody .dropdown-toggle').click();
    await page.locator('.row-user-view-btn').click();
    await page
        .locator('#item-view-HrUser-modal.show .item-view-form')
        .getByText('직원 상세', { exact: true })
        .waitFor();
    assert.equal(await page.locator('#item-view-HrUser-modal .card-footer').isVisible(), false);
    await page.evaluate(() => detail.hideViewModal());
    const result = await page.evaluate(() => {
        detail.destroy();
        group.grid.onOpenAdd({});
        const id = group.grid.getEditValue('groupOid');
        if (!(picker instanceof nowJS.ui.CmDataTable) || picker.type !== 'select')
            throw Error('사용자 선택');
        const title = document.getElementById(group.grid.getEditId('userOid', '-title'));
        if (!title || group.grid.validator.element(title)) throw Error('필수값 검증');
        group.grid.setEditValue('userOid', '직원', '-title');
        nowJS.ui.BaseUiUtil.validModalSelectRemoveError(group.grid, 'userOid');
        if (!group.grid.validator.element(title)) throw Error('선택 후 재검사');
        picker.destroy();
        group.destroy();
        return [id, actions, violations];
    });
    assert.deepEqual(result, ['dept1', ['detail', 'grid', ['selection', '개발팀'], 'grid'], []]);
    assert.equal(calls.length, 3);
    assert.deepEqual(calls[2], ['getHrUser', { oid: 'u1' }]);
    assert.equal(calls[1][0], 'listWithPageHrGroupUser');
    assert.equal(calls[1][1].groupOid, 'dept1');
    assert.equal(calls[1][1].itemStatus, 'ENABLED');
    assert.deepEqual(errors, []);
});

test('A2UI 부서별 사용자 재방문 시 이전 화면의 직무 응답을 폐기한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage({ standalone: true });
    await page.route('**/graphql', (route) => {
        const list = [{ oid: 'dept1', groupName: '개발팀', parentOid: '', itemStatus: 'ENABLED' }];

        return route.fulfill({ json: { data: { hrGroup: { result: { list, totalCount: 1 } } } } });
    });
    await page.evaluate(() => {
        document.querySelector('#app').innerHTML = '<div id="app-content"></div>';
        window.jobResponses = [];
        nowJS.gql.fetchShareCode = (code, done) => {
            if (code !== 'JOB') {
                throw Error('예상하지 않은 공통 코드: ' + code);
            }

            jobResponses.push(done);
        };
    });
    const visit = () => page.evaluate(
        (html) => nowJS.web.pageAjaxSuccess('/adm/hr-dept-user', html),
        admin('adminHrDeptUser'),
    );
    const jobFilter = '#filter-HrGroupUser-jobOid';
    await visit();
    await page.waitForFunction(() => jobResponses.length === 1);
    await page.locator(jobFilter).evaluate((field) => { window.previousJobFilter = field; });
    await page.evaluate(() => nowJS.web.pageAjaxSuccess('/adm/next', '<p>next</p>'));
    await visit();
    await page.waitForFunction(() => jobResponses.length === 2);

    const state = await page.locator(jobFilter).evaluate((field) => {
        jobResponses[1]({ list: [{ oid: 'current', codeName: '현재 직무' }] });
        jobResponses[0]({ list: [{ oid: 'stale', codeName: '이전 직무' }] });

        return {
            oldAttached: previousJobFilter.isConnected,
            oldHasStaleCode: [...previousJobFilter.options].some(({ value }) => value === 'stale'),
            options: [...field.options].map(({ value }) => value),
            violations,
        };
    });

    assert.deepEqual(state, {
        oldAttached: false,
        oldHasStaleCode: false,
        options: ['', 'current'],
        violations: [],
    });
    assert.deepEqual(errors, []);
});

test('CmDataTable 원본의 메서드, 기본 설정, 컬럼 변환 및 모드별 동작을 비교한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const snapshots = [];
    for (const classic of [true, false]) {
        const page = await openPage();
        if (classic) await script(page, 'ui/cm/cm.datatables.js');
        const snapshot = await page.evaluate(() => {
            const { CmDataTable, CmGrid } = nowJS.ui;
            if (!(CmDataTable.prototype instanceof CmGrid)) throw Error('Grid 상속');
            const methods = Object.getOwnPropertyNames(CmDataTable.prototype)
                .sort()
                .map((key) => {
                    const d = Object.getOwnPropertyDescriptor(CmDataTable.prototype, key);
                    return [key, d.value?.length, !!d.get, !!d.set];
                });
            const defaults = ['DataTableInfo', 'DataTableInfoSelect', 'DataTableInfoView'].map(
                (key) => nowJS.info.getInfo(key, true),
            );
            const modes = ['grid', 'select', 'input'].map((type) => {
                const settings = {
                    entityName: 'Demo',
                    cache: false,
                    selectMode: 'single',
                    gridInfo: { pageLength: 25, layout: { topEnd: null } },
                    itemsInfo: [
                        { name: 'oid', key: true },
                        {
                            name: 'title',
                            header: true,
                            initSort: true,
                            initOrder: 'DESC',
                            render: (v) => '#' + v,
                        },
                        { name: '_id', header: true },
                    ],
                };
                const grid = new CmDataTable('#app', settings, { type });
                const options = grid.genDatatableInfo();
                const columns = options.columns.map(({ data, name, render, orderable, title }) => [
                    data,
                    name,
                    typeof render,
                    orderable,
                    title,
                    data === 'title' ? render('X') : '',
                ]);
                return [
                    grid.uiName(),
                    grid.initFetchData,
                    columns,
                    options.order,
                    options.select,
                    options.pageLength,
                    options.layout,
                ];
            });
            return { methods, defaults, modes };
        });
        snapshots.push(snapshot);
        assert.deepEqual(await page.evaluate(() => window.violations), []);
        await page.close();
    }
    assert.equal(snapshots[0].methods.length, 22);
    assert.deepEqual(snapshots[1], snapshots[0]);
    assert.deepEqual(errors, []);
});

test('Bootstrap 5 Buttons와 캐시 페이지 복원, 중복 초기화, 입력 모드 및 종료를 확인한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    await page.evaluate(() => {
        document.querySelector('#app').innerHTML = '<table class="grid-table"></table>';
        window.log = [];
        window.requests = [];
        const config = {
            entityName: 'Demo',
            cache: true,
            gridInfo: {
                layout: {
                    topStart: null,
                    topEnd: { buttons: [{ text: '추가', action: () => log.push('button') }] },
                },
            },
            itemsInfo: [{ name: 'title', header: true, searchPrefix: 'revision' }],
        };
        const grid = (window.grid = new nowJS.ui.CmDataTable('#app', config, { type: 'input' }));
        grid.getUICache = () => ({
            searchParamStr: JSON.stringify({
                page: 1,
                size: 20,
                sortList: [{ column: 'revision.title', order: 'DESC' }],
            }),
        });
        grid.initGridExt = () => log.push('grid');
        grid.initDatatablesExt = () => log.push('init');
        grid.drawExt = () => log.push('draw');
        grid.listDataRemote = (info) => {
            requests.push([info.currentPage, info.size, info.sortList]);
            info.successCallback({
                result: { list: [{ title: 'row' + info.currentPage }], totalCount: 80 },
            });
        };
        grid.init();
        const table = grid.uiObject;
        grid.init();
        if (table !== grid.uiObject) throw Error('중복 초기화');
        grid.uiObject.columns.adjust();
        if (grid.showInputModal === nowJS.ui.CmCrud.prototype.showInputModal)
            throw Error('입력 모드');
        if (!document.querySelector('.dt-bootstrap5')) throw Error('Bootstrap 5');
    });
    await page.waitForFunction(() => grid.localList()[0]?.title === 'row1');
    await page.locator('#app .dt-buttons button').first().click();
    assert.deepEqual(await page.evaluate(() => [requests, log, grid.getPageSize()]), [
        [
            [0, 20, [{ column: 'title', order: 'DESC' }]],
            [1, 20, [{ column: 'title', order: 'DESC' }]],
        ],
        ['grid', 'draw', 'init', 'draw', 'button'],
        20,
    ]);
    await page.evaluate(() => grid.setPageSize(10));
    await page.waitForFunction(() => grid.localList()[0]?.title === 'row0');
    assert.deepEqual(
        await page.evaluate(() => {
            const size = grid.getPageSize();
            grid.destroy();
            grid.destroy();
            return [
                size,
                document.querySelectorAll('.dt-container').length,
                grid.uiObject,
                window.violations,
            ];
        }),
        [10, 0, null, []],
    );
    assert.deepEqual(errors, []);
});

test('CmTabulator 원본의 26개 메서드와 생성자, 기본 설정, 컬럼 및 모드별 옵션을 비교한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const snapshots = [];
    for (const classic of [true, false]) {
        const page = await openPage();
        if (classic) await script(page, 'ui/cm/cm.tabulator.js');
        const snapshot = await page.evaluate(() => {
            const { CmGrid, CmTabulator } = nowJS.ui;
            if (!(CmTabulator.prototype instanceof CmGrid)) throw Error('Grid 상속');
            const methods = Object.getOwnPropertyNames(CmTabulator.prototype)
                .filter((key) => !['getPageSize', 'setPageSize'].includes(key))
                .sort()
                .map((key) => [key, CmTabulator.prototype[key].length]);
            const defaults = ['TabulatorInfo', 'TabulatorInfoSelect', 'TabulatorInfoView'].map(
                (key) => nowJS.info.getInfo(key, true),
            );
            const modes = ['grid', 'select', 'input'].map((type) => {
                const grid = new CmTabulator(
                    '#app',
                    {
                        entityName: 'Demo',
                        cache: false,
                        selectMode: 'single',
                        gridInfo: { paginationSize: 25, rowHeight: 38, toolbar: { end: [] } },
                        itemsInfo: [
                            { name: 'oid', key: true },
                            {
                                name: 'title',
                                header: true,
                                initSort: true,
                                initOrder: 'DESC',
                                i18n: 'demo.title',
                                title: '제목',
                                formatter: 'plaintext',
                                width: 160,
                            },
                            {
                                name: 'code',
                                header: true,
                                visible: false,
                                sort: false,
                                frozen: true,
                            },
                            { name: '_id', header: true },
                        ],
                    },
                    { type },
                );
                const { ajaxRequestFunc, ...options } = grid.genTabulatorInfo();
                return [
                    grid.uiName(),
                    grid.initFetchData,
                    grid.getToolbarInfo(),
                    options,
                    typeof ajaxRequestFunc,
                ];
            });
            return { methods, defaults, modes };
        });
        snapshots.push(snapshot);
        assert.deepEqual(await page.evaluate(() => window.violations), []);
        await page.close();
    }
    assert.equal(snapshots[0].methods.length, 27);
    assert.deepEqual(snapshots[1], snapshots[0]);
    assert.deepEqual(errors, []);
});

test('Tabulator 초기 조회, 캐시 페이지, 서버 정렬, 툴바, 입력 모드 및 페이징 해제', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    page.on('console', (msg) => {
        if (msg.type() === 'error') errors.push(msg.text());
    });
    await page.evaluate(() => {
        document.querySelector('#app').innerHTML = '<div class="grid-table"></div>';
        window.log = [];
        window.requests = [];
        nowJS.info.setInfo('Demo', {
            entityName: 'Demo',
            cache: true,
            itemsInfo: [{ name: 'title', header: true, searchPrefix: 'revision' }],
        });
        const config = nowJS.info.getGridInfo('Demo', 'TabulatorInfo');
        const grid = (window.grid = new nowJS.ui.CmTabulator('#app', config, { type: 'input' }));
        const toolbar = grid.initToolbar.bind(grid);
        grid.initToolbar = () => {
            log.push('toolbar');
            toolbar();
        };
        grid.initGridExt = () => log.push('grid');
        grid.initTabulatorExt = () => log.push('built');
        grid.onOpenAdd = () => log.push('add');
        grid.getUICache = () => ({
            searchParamStr: JSON.stringify({
                page: 2,
                size: 20,
                sortList: [{ column: 'revision.title', order: 'DESC' }],
            }),
        });
        grid.listDataRemote = (info) => {
            requests.push([info.currentPage, info.size, info.sortList]);
            info.successCallback({
                result: { list: [{ title: 'row' + info.currentPage }], totalCount: 80 },
            });
        };
        grid.init();
        const table = grid.uiObject;
        grid.init();
        if (grid.uiObject !== table || !(table instanceof window.Tabulator)) throw Error('초기화');
        if (grid.showInputModal === nowJS.ui.CmCrud.prototype.showInputModal)
            throw Error('입력 모드');
    });
    await page.waitForFunction(() => log.includes('built'));
    await page.locator('.grid-toolbar .row-add-btn i').click();
    assert.deepEqual(
        await page.evaluate(() => [requests, log, grid.localList()[0]?.title, grid.getPageSize()]),
        [
            [[2, 20, [{ column: 'title', order: 'DESC' }]]],
            ['toolbar', 'grid', 'built', 'add'],
            'row2',
            20,
        ],
    );
    await page.evaluate(() => grid.uiObject.setSort('title', 'asc'));
    await page.waitForFunction(() => requests.length === 2);
    assert.deepEqual(await page.evaluate(() => requests[1]), [
        0,
        20,
        [{ column: 'title', order: 'ASC' }],
    ]);
    await page.evaluate(() => grid.setPageSize(10));
    assert.equal(await page.evaluate(() => grid.getPageSize()), 10);
    await page.evaluate(() => {
        grid.reInit({
            entityName: 'Demo',
            gridInfo: { pagination: false },
            itemsInfo: [{ name: 'title', header: true }],
        });
    });
    await page.waitForFunction(() => log.filter((x) => x === 'built').length === 2);
    assert.deepEqual(
        await page.evaluate(() => {
            const title = grid.localList()[0]?.title;
            grid.destroy();
            grid.destroy();
            return [
                title,
                requests.length,
                requests.at(-1),
                document.querySelectorAll('.grid-toolbar button').length,
                grid.uiObject,
                violations,
            ];
        }),
        ['row0', 4, [0, 10000, []], 0, null, []],
    );
    assert.deepEqual(errors, []);
});

test('Tabulator 생성 직후 종료와 조회 중 reInit에서 이전 화면이 다시 그려지지 않는다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    await page.evaluate(() => {
        document.querySelector('#app').innerHTML = '<div class="grid-table"></div>';
        window.config = () => ({
            entityName: 'Demo',
            itemsInfo: [{ name: 'title', header: true }],
        });
        window.grid = new nowJS.ui.CmTabulator('#app', config());
        window.requests = [];
        window.built = 0;
        grid.listDataRemote = (info) => requests.push(info);
        grid.initTabulatorExt = () => built++;
        grid.init();
        grid.destroy();
    });
    // Tabulator 생성자가 예약한 초기화 작업이 실행될 시점까지 기다린다.
    await page.evaluate(() => new Promise((resolve) => setTimeout(resolve, 0)));
    assert.deepEqual(
        await page.evaluate(() => [
            document.querySelector('.grid-table').children.length,
            requests.length,
            built,
        ]),
        [0, 0, 0],
    );
    await page.evaluate(() => grid.reInit(config()));
    await page.waitForFunction(() => requests.length === 1);
    await page.evaluate(() => grid.reInit(config()));
    await page.waitForFunction(() => requests.length === 2);
    await page.evaluate(() => {
        for (const i of [1, 0])
            requests[i].successCallback({ result: { list: [{ title: 'row' + i }] } });
    });
    await page.waitForFunction(() => built === 1);
    assert.deepEqual(
        await page.evaluate(() => {
            const title = grid.localList()[0]?.title;
            grid.destroy();
            return [title, built, violations];
        }),
        ['row1', 1, []],
    );
    assert.deepEqual(errors, []);
});
