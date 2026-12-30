'use strict';
const assert = require('node:assert/strict');
const { resolve } = require('node:path');
const { test } = require('node:test');
const { startBrowser, base } = require('./nowjs-browser.cjs');

async function script(page, file) {
    const url = '/fixture/' + file;
    await page.route('**' + url, (route) =>
        route.fulfill({
            path: resolve(base, file),
            contentType: 'text/javascript',
        }),
    );
    await page.addScriptTag({ url });
}

test('원본 CmTree의 메서드 77개, getter, 메뉴, CRUD 후크 순서와 이벤트 대상을 비교한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const results = [];
    for (const classic of [true, false]) {
        const page = await openPage();
        if (classic) await script(page, 'ui/cm/cm.tree.js');
        results.push(
            await page.evaluate((classic) => {
                const { CmCrud, CmTree } = nowJS.ui;
                const methods = Object.getOwnPropertyNames(CmTree.prototype)
                    .sort()
                    .map((name) => {
                        const d = Object.getOwnPropertyDescriptor(CmTree.prototype, name);
                        return [name, d.value?.length, !!d.get, !!d.set];
                    });
                const root = document.getElementById('app');
                root.innerHTML =
                    '<span class="item-input-parent-title"></span><div class="item-input-cont-wrap"><button class="item-input-btn-ok"></button></div>';
                const tree = new CmTree('#app', {
                    entityName: 'Group',
                    rootValue: 'ROOT',
                    itemsInfo: [
                        { name: 'oid', key: true },
                        { name: 'parent', isParent: true },
                        { name: 'label', isTitle: true },
                    ],
                });
                if (!(tree instanceof CmCrud)) throw Error('상속');
                const log = [];
                tree.initExt = () => log.push('init');
                tree.init();
                tree.init();
                if (!classic) tree.initEvent();
                tree.getItem = (id) => ({ _id: id, label: 'title-' + id, itemStatus: 'ENABLED' });
                tree.getSelected = () => ['p'];
                tree.openAdd = (info) =>
                    log.push(['add', info.event.currentTarget.className, tree.getInputAltId()]);
                tree.deselectAll = () => log.push('deselect');
                tree.setEditValue = (key, value) => log.push([key, value]);
                tree.onOpenRootAddCustom = () => log.push('root');
                tree.onOpenChildAddCustom = (e, item) => log.push(['child', item._id]);
                tree.openView = (id) => log.push(['view', id]);
                tree.openEdit = (id) => log.push(['edit', id, tree.getInputAltId()]);
                tree.openRemove = (id, info) => {
                    log.push(['delete', id, info.title]);
                    info.successCallback();
                };
                tree.removeNode = (id) => log.push(['removed', id]);
                tree.reload = () => log.push('reload');
                tree.changeUseYn = (info) => {
                    log.push(info.params);
                    info.successCallback();
                };
                window.confirm = () => true;
                for (const [cls, id] of [
                    ['tree-root-add-btn'],
                    ['tree-child-add-btn'],
                    ['tree-node-view-btn', 'x'],
                    ['tree-node-edit-btn', 'x'],
                    ['tree-node-remove-btn', 'x'],
                    ['tree-node-useyn-btn', 'x'],
                    ['tree-reload-btn'],
                ]) {
                    const button = document.createElement('button');
                    button.className = cls;
                    if (id) button.dataset.altid = id;
                    button.innerHTML = '<i></i>';
                    root.append(button);
                    button.firstChild.click();
                }
                const result = {
                    methods,
                    log,
                    treeEngine: tree.treeEngine,
                    name: tree.uiName,
                    title: root.querySelector('.item-input-parent-title').textContent,
                    buttons: tree.controlButtons({ _id: 'a:b' }),
                    selectors: [
                        tree.getSearchButtonSelector(),
                        tree.getSearchInputSelector(),
                        tree.getTreeSelector(),
                    ],
                };
                let external = 0;
                jQuery(root).on('click.business', () => external++);
                tree.destroy();
                root.querySelector('.tree-reload-btn').click();
                if (!classic && external !== 1) throw Error('외부 이벤트 소실');
                return result;
            }, classic),
        );
        assert.deepEqual(await page.evaluate(() => window.violations), []);
        await page.close();
    }
    assert.deepEqual(results[1], results[0]);
    assert.equal(results[0].methods.length, 80);
    assert.deepEqual(results[1].log, [
        'init',
        ['add', 'tree-root-add-btn', null],
        'deselect',
        ['parent', 'ROOT'],
        'root',
        ['add', 'tree-child-add-btn', null],
        ['parent', 'p'],
        ['child', 'p'],
        ['view', 'x'],
        ['edit', 'x', 'x'],
        ['delete', 'x', 'title-x'],
        ['removed', 'x'],
        { oid: 'x', useYn: 'N' },
        'reload',
        'reload',
    ]);
    assert.deepEqual(errors, []);
});

test('Wunderbaum에서 A2UI, HrGroup 메타데이터, 선택 복원 및 이동 요청을 확인한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    const calls = [];
    await page.route('**/graphql', (route) => {
        const { operationName, variables } = route.request().postDataJSON();
        calls.push([operationName, variables]);
        const list = [
            { oid: 'a', parentOid: '', groupName: '본사', itemStatus: 'ENABLED' },
            { oid: 'b', parentOid: 'a', groupName: '개발', itemStatus: 'ENABLED' },
            { oid: 'c', parentOid: 'a', groupName: '영업', itemStatus: 'DISABLED' },
        ];
        const hrGroup =
            operationName === 'listWithPageHrGroup'
                ? { result: { list, totalCount: 3 } }
                : { item: list[2] };
        return route.fulfill({ json: { data: { hrGroup } } });
    });
    await page.evaluate(async () => {
        const { A2TreeComponent } = await import('/src/a2ui/components/tree/tree.component.js');
        const root = document.querySelector('#app');
        root.innerHTML =
            '<button class="tree-root-add-btn"></button><div class="cmtree" style="height:260px"></div>';
        const config = nowJS.info.getTreeInfo(
            'HrGroupGrid',
            'WubtreeInfo',
            'HrGroupValidate',
        );
        Object.assign(config, {
            inputform: false,
            viewform: false,
            filter: false,
            rootAddDisable: true,
        });
        const tree = (window.tree = A2TreeComponent.controllerFactory(root, config)());
        if (!(tree instanceof nowJS.ui.CmTree) || tree.treeEngine !== 'wubTree')
            throw Error('트리 상속');
        window.cache = { selectedId: 'b', other: true };
        window.events = [];
        tree.getUICache = () => cache;
        tree.setUICache = (data) => (window.cache = data);
        tree.onSelectedCustom = (id, event, data) => events.push([id, !!event, !!data]);
        tree.globalSuccessCallBack = (type, response) =>
            events.push([type, response.item._id]);
        tree.init();
        tree.init();
    });
    await page.waitForFunction(
        () => tree.getFirstSelected() === 'b' && events.some((e) => e[0] === 'b'),
    );
    assert.deepEqual(
        await page.evaluate(() => {
            const info = tree.getNodeInfo('b');
            return [
                tree.getRootChildren(),
                tree.getChildren('a'),
                info.title,
                info.depth,
                info.parentId,
                cache,
                !!document.querySelector('.tree-root-add-btn'),
                events.at(-1),
            ];
        }),
        [
            ['a'],
            ['b', 'c'],
            '개발',
            1,
            'a',
            { selectedId: 'b', other: true },
            false,
            ['b', true, true],
        ],
    );
    await page.evaluate(() => tree.selectOnly('c'));
    await page.waitForFunction(() => cache.selectedId === 'c');
    await page.evaluate(() => tree.onNodeMoved('c', '#', {}));
    await page.waitForFunction(() => events.some((e) => e[0] === 'changeParentOrder'));
    await page.evaluate(() => {
        window.confirm = () => true;
        tree.reload = () => events.push(['reload']);
        const btn = document.createElement('button');
        btn.className = 'tree-node-useyn-btn';
        btn.dataset.altid = 'c';
        document.querySelector('#app').append(btn);
        btn.click();
    });
    await page.waitForFunction(() => events.some((e) => e[0] === 'changeUseYn'));
    assert.equal(calls[0][0], 'listWithPageHrGroup');
    assert.deepEqual(calls.slice(1), [
        ['changeParentOrderHrGroup', { oid: 'c', parentOid: 'a', preOid: 'b' }],
        ['changeUseYnHrGroup', { oid: 'c', useYn: 'Y' }],
    ]);
    assert.deepEqual(
        await page.evaluate(() => {
            tree.destroy();
            return [tree.uiObject, events.slice(-3), violations];
        }),
        [null, [['changeParentOrder', 'c'], ['reload'], ['changeUseYn', 'c']], []],
    );
    assert.deepEqual(errors, []);
});

test('공통 트리의 검색 경로와 선택 행 액션을 편집 여부에 맞춰 표시한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage({ standalone: true });
    await page.evaluate(async () => {
        const root = document.querySelector('#app');
        for (const id of ['editable', 'readonly']) {
            const section = document.createElement('section');
            section.id = id;
            section.innerHTML = '<input name="treeSearchInput"><div class="cmtree" style="height:230px"></div>';
            root.append(section);
        }
        const { CmWubTree } = nowJS.ui;
        await CmWubTree.prepare();
        window.trees = {};
        window.actions = [];
        for (const [id, controlbutton] of [['editable', true], ['readonly', false]]) {
            const tree = new CmWubTree('#' + id, {
                entityName: 'Group', titleName: 'name', controlbutton, maxAddDepth: 1,
                treeInfo: { dnd: false, rowHeightPx: 34 },
            });
            tree.createInitialSource = async () => [
                { key: 'hq', title: '본사', children: [{ key: 'a', title: '플랫폼팀' }] },
                { key: 'region', title: '<지역센터>', children: [{ key: 'b', title: '플랫폼팀' }] },
            ];
            tree.onOpenChildAdd = (event) => actions.push(['add', tree._getAltId(event)]);
            tree.onOpenEdit = (event) => actions.push(['edit', tree._getAltId(event)]);
            tree.init();
            trees[id] = tree;
        }
    });
    const edit = page.locator('#editable');
    const search = edit.locator('input');
    await page.setViewportSize({ width: 816, height: 660 });
    await edit.getByText('본사', { exact: true }).waitFor();
    await edit.getByText('본사', { exact: true }).click();
    const add = edit.locator('.cm-tree-row-actions .tree-child-add-btn:visible');
    assert.equal(await add.getAttribute('data-altid', { timeout: 2000 }), 'hq');
    const actionBar = edit.locator('.cm-tree-row-actions:visible');
    const spacing = () => actionBar.evaluate(actions => {
        const title = actions.closest('.wb-node').querySelector('.wb-title').getBoundingClientRect();
        const row = actions.closest('.wb-row').getBoundingClientRect();
        const bar = actions.getBoundingClientRect();
        return {
            nameGap: bar.left - title.right,
            rightGap: row.right - bar.right,
            verticalGap: Math.abs((row.top + row.bottom - bar.top - bar.bottom) / 2),
        };
    });
    const wide = await spacing();
    assert.ok(wide.nameGap >= 0, '부서 이름과 작업 버튼이 겹치지 않는다');
    assert.ok(wide.rightGap >= 0 && wide.rightGap <= 12, `행 오른쪽과 버튼 사이 간격: ${wide.rightGap}px`);
    assert.ok(wide.verticalGap <= 2, `행과 버튼의 세로 중심 차이: ${wide.verticalGap}px`);
    const expander = edit.locator('.wb-row.wb-active .wb-expander');
    const expanderSize = await expander.evaluate(icon => ({
        line: parseFloat(getComputedStyle(icon).lineHeight),
        box: icon.getBoundingClientRect().height,
    }));
    assert.ok(expanderSize.line <= expanderSize.box,
        `펼침 화살표의 줄 높이 ${expanderSize.line}px가 아이콘 높이 ${expanderSize.box}px를 넘지 않는다`);
    await add.press('Enter');
    assert.equal(await page.evaluate(() => trees.editable.getFirstSelected()), 'hq');

    await search.fill('플랫폼팀');
    await search.press('Enter');
    const paths = edit.locator('.cm-tree-search-path');
    await paths.first().waitFor({ timeout: 2000 });
    assert.deepEqual((await paths.allTextContents()).map(text => text.trim()), ['본사', '<지역센터>']);
    const indent = edit.locator('.wb-indent:has(+ .wb-expander)').first();
    assert.equal(await indent.evaluate(el => getComputedStyle(el).backgroundImage), 'none',
        '폴더 펼침 버튼 앞에 가로선을 그리지 않는다');
    await edit.locator('.wb-row').filter({
        has: page.locator('.cm-tree-search-path').filter({ hasText: '<지역센터>' })
    })
        .locator('.wb-title').click();
    assert.equal(await page.evaluate(() => trees.editable.getFirstSelected()), 'b');
    assert.equal(await actionBar.evaluate(actions =>
        actions.previousElementSibling.classList.contains('cm-tree-search-path')
    ), true);
    assert.equal(await add.count(), 0);
    await edit.locator('.cm-tree-row-actions .dropdown-toggle:visible').click();
    await edit.locator('.tree-node-edit-btn:visible').click();
    assert.deepEqual(await page.evaluate(() => actions), [['add', 'hq'], ['edit', 'b']]);
    assert.equal(await page.evaluate(() => trees.editable.getFirstSelected()), 'b');
    await search.fill('없는 항목');
    await search.press('Enter');
    await page.waitForFunction(() => !document.querySelector('#editable .cm-tree-search-path'));
    await search.fill('');
    await search.press('Enter');
    await edit.getByText('본사', { exact: true }).waitFor();
    assert.equal(await paths.count(), 0);

    await page.setViewportSize({ width: 390, height: 660 });
    await page.evaluate(() => {
        trees.editable.getNode('region').setTitle('좁은 화면에서 말줄임으로 표시하는 긴 부서 이름 '.repeat(8));
        trees.editable.select('region');
    });
    await edit.locator('.cm-tree-row-actions .tree-child-add-btn:visible[data-altid=region]').waitFor();
    const narrow = await spacing();
    assert.ok(narrow.rightGap >= 0 && narrow.rightGap <= 12, `좁은 행 오른쪽 간격: ${narrow.rightGap}px`);
    assert.ok(narrow.nameGap >= 0 && narrow.nameGap <= 12, `좁은 화면의 이름과 버튼 사이 간격: ${narrow.nameGap}px`);
    const activeTitle = edit.locator('.wb-row.wb-active .wb-title');
    assert.equal(await activeTitle.evaluate(el =>
        el.scrollWidth > el.clientWidth && getComputedStyle(el).textOverflow === 'ellipsis'
    ), true);
    await actionBar.locator('.dropdown-toggle').click();
    const menu = actionBar.locator('.dropdown-menu.show');
    const menuBox = await menu.boundingBox();
    const treeBox = await edit.locator('.cmtree').boundingBox();
    assert.ok(menuBox.x >= treeBox.x && menuBox.x + menuBox.width <= treeBox.x + treeBox.width,
        '더보기 메뉴가 트리의 가로 영역을 벗어나지 않는다');

    const readOnly = page.locator('#readonly');
    await readOnly.getByText('본사', { exact: true }).click();
    assert.equal(await page.evaluate(() => trees.readonly.getFirstSelected()), 'hq');
    assert.equal(await readOnly.locator('.cm-tree-row-actions').count(), 0);
    assert.deepEqual(errors, []);
});

test('HrGroup 입력 폼과 검증, 등록·수정·삭제 GraphQL 성공 후 노드를 반영한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    const calls = [];
    await page.route('**/graphql', (route) => {
        const { operationName, variables } = route.request().postDataJSON();
        calls.push([operationName, variables]);
        const item = { ...variables.input, oid: 'new' };
        return route.fulfill({ json: { data: { hrGroup: { item } } } });
    });
    await page.evaluate(() => {
        document.querySelector('#app').innerHTML = `
            <button class="tree-child-add-btn" data-altid="parent"></button>
            <button class="tree-node-edit-btn" data-altid="new"></button>
            <button class="tree-node-remove-btn" data-altid="new"></button>
            <div class="item-input-cont-wrap">
              <span class="item-input-parent-title"></span><input class="item-input-type">
              <form class="item-input-form"></form><button class="item-input-btn-ok"></button>
            </div>`;
        const info = nowJS.info.getTreeInfo('HrGroupGrid', undefined, 'HrGroupValidate');
        info.itemsInfo = info.itemsInfo.filter((item) =>
            ['oid', 'parentOid', 'groupName', 'groupId'].includes(item.name),
        );
        Object.assign(info, {
            inputFlat: true,
            inputDataRemote: false,
            filter: false,
            viewform: false,
            cache: false,
        });
        const tree = (window.tree = new nowJS.ui.CmTree('#app', info));
        const items = new Map([['parent', { _id: 'parent', oid: 'parent', groupName: '본사' }]]);
        window.log = [];
        tree.getItem = (id) => items.get(id);
        tree.addNode = (parent, item, pos) => {
            items.set(item._id, item);
            log.push(['add', parent, item._id, pos]);
        };
        tree.editNode = (item) => log.push(['edit', item._id, item.groupName]);
        tree.removeNode = (id) => log.push(['remove', id]);
        tree.globalSuccessCallBack = (type) => log.push(type);
        nowJS.web.confirm = (_, cb) => cb(true);
        tree.init();
        document.querySelector('.tree-child-add-btn').click();
        const ok = document.querySelector('.item-input-btn-ok');
        if (tree.getEditValue('parentOid') !== 'parent' || tree.validator.valid())
            throw Error('부모/필수값');
        ok.click();
        tree.setEditValue('groupId', 'g1');
        tree.setEditValue('groupName', '등록');
        tree.afterOkValidate = () => false;
        ok.click();
        tree.afterOkValidate = () => true;
        ok.click();
    });
    await page.waitForFunction(() => log.includes('add'));
    await page.evaluate(() => {
        document.querySelector('.tree-node-edit-btn').click();
        if (tree.getEditValue('groupName') !== '등록') throw Error('편집 초기값');
        tree.setEditValue('groupName', '수정');
        document.querySelector('.item-input-btn-ok').click();
    });
    await page.waitForFunction(() => log.includes('edit'));
    await page.locator('.tree-node-remove-btn').click();
    await page.waitForFunction(() => log.includes('remove'));
    assert.deepEqual(
        calls.map(([name]) => name),
        ['addHrGroup', 'editHrGroup', 'removeHrGroup'],
    );
    assert.equal(calls[0][1].input.parentOid, 'parent');
    assert.equal(calls[1][1].input.oid, 'new');
    assert.deepEqual(calls[2][1], { oid: 'new' });
    assert.deepEqual(
        await page.evaluate(() => {
            tree.destroy();
            return [log, violations];
        }),
        [
            [
                ['add', 'parent', 'new', 'last'],
                'add',
                ['edit', 'new', '수정'],
                'edit',
                ['remove', 'new'],
                'remove',
            ],
            [],
        ],
    );
    assert.deepEqual(errors, []);
});

test('CmWubTree 원본 API 53개, getter, 프리셋과 변환 결과를 0.15에서 비교한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const results = [];
    for (const classic of [true, false]) {
        const page = await openPage();
        if (classic) await script(page, 'ui/cm/cm.wubtree.js');
        results.push(
            await page.evaluate(() => {
                const { CmWubTree, CmTree } = nowJS.ui;
                const tree = new CmWubTree('#app', { rootValue: '', titleName: 'label' });
                if (!(tree instanceof CmTree)) throw Error('상속');
                const methods = Object.getOwnPropertyNames(CmWubTree.prototype)
                    .sort()
                    .map((key) => {
                        const d = Object.getOwnPropertyDescriptor(CmWubTree.prototype, key);
                        return [key, d.value?.length, !!d.get, !!d.set];
                    });
                const presets = ['', 'Select', 'MultSelect', 'Simple'].map((suffix) => {
                    const { icon, ...config } = nowJS.info.getInfo('WubtreeInfo' + suffix);
                    const icons = ['ENABLED', 'DISABLED'].map((itemStatus) =>
                        icon({ node: { data: { itemStatus } } }),
                    );
                    return { config, icons };
                });
                const data = tree.convertTreeData([
                    { _id: 'b', parentOid: 'a', label: '자식' },
                    { _id: 'a', parentOid: '', label: '부모' },
                ]);
                return {
                    methods,
                    presets,
                    data,
                    type: tree.uiName,
                    engine: tree.treeEngine,
                    version: mar10.Wunderbaum.version,
                };
            }),
        );
        await page.close();
    }
    assert.deepEqual(results[1], results[0]);
    assert.equal(results[1].methods.length, 56);
    assert.equal(results[1].version, 'v0.15.0');
    assert.deepEqual(errors, []);
});

for (const a2ui of [false, true]) {
    test(
        (a2ui ? 'A2UI' : '기존 화면') +
            ' hr-dept의 그룹 이동 제한, 부서 메뉴와 GraphQL 이동 순서를 유지한다',
        async (t) => {
            const { openPage, errors } = await startBrowser(t);
            const page = await openPage();
            await page.evaluate(async () => {
                document.querySelector('#app').innerHTML =
                    '<div id="grid-input-HrGroupMeta-modal"><table class="grid-table"></table></div>' +
                    '<div class="tree-cont" id="tree-HrGroup-cont-wrap"><div class="cmtree" style="height:260px"></div></div>';
                const { ui } = nowJS;
                window.moves = [];
                for (const name of ['HrGroupGrid', 'HrGroupMetaGrid']) {
                    Object.assign(nowJS.info.getInfo(name), {
                        inputform: false,
                        viewform: false,
                        filter: false,
                        cache: false,
                    });
                }
                ui.CmDataTable.prototype.listDataRemote = function (opts) {
                    window.meta = this;
                    opts.successCallback({ result: { list: [], totalCount: 0 } });
                };
                ui.CmWubTree.prototype.listDataRemote = function (opts) {
                    window.tree = this;
                    opts.successCallback({
                        list: ['a', 'b', 'c', 'd'].map((id) => ({
                            oid: id,
                            _id: id,
                            groupType: id === 'b' ? 'VG' : 'DEPT',
                            groupName: id,
                            parentOid: id === 'd' ? 'c' : '',
                            itemStatus: 'ENABLED',
                        })),
                    });
                };
                ui.CmWubTree.prototype.callGql = (query) =>
                    moves.push([query.operationName, query.variables]);
                nowJS.a2ui = { adapters: new Map() };
                const { A2GridComponent } = await import('/src/a2ui/components/grid/grid.component.js');
                const { A2TreeComponent } = await import('/src/a2ui/components/tree/tree.component.js');
                window.ctx = {
                    createGrid: (o, fn) =>
                        A2GridComponent.controllerFactory(
                            document.querySelector(o.wrapSel),
                            ui.BaseUiUtil.getGridUiInfo(o, fn),
                            o.params,
                        )(),
                    createTree: (o, fn) =>
                        A2TreeComponent.controllerFactory(
                            document.querySelector(o.wrapSel),
                            ui.BaseUiUtil.getTreeUiInfo(o, fn),
                            o.params,
                        )(),
                    start: (obj) => obj.init(),
                };
            });
            if (a2ui) {
                await script(page, 'a2ui/pagejs/hr-dept.js');
                await page.evaluate(() => nowJS.a2ui.adapters.get('hr-dept')(ctx));
            } else await script(page, 'pagejs/hr/admin.hr.dept.js');
            await page.waitForFunction(
                () => window.tree?.getNode('d') && document.querySelector('.tree-node-meta-btn'),
            );
            assert.deepEqual(
                await page.evaluate(() => [
                    meta.type,
                    meta.prefix,
                    meta.uiInfo.gridInfo.paging,
                    meta.uiInfo.gridInfo.info,
                    tree.uiInfo.fixedColumnList[0].keyword,
                    nowJS.info.getItemInfo(tree.uiInfo, 'groupType').input.defaultValue,
                ]),
                ['input', 'in', false, false, 'DEPT', 'DEPT'],
            );
            const blocked = await page.evaluate(() => {
                const drop = (from, to, mode = 'appendChild') =>
                    tree.uiInfo.treeInfo.dnd.drop({
                        sourceNode: tree.getNode(from),
                        node: tree.getNode(to),
                        suggestedDropMode: mode,
                    });
                return [
                    drop('a', 'b'),
                    drop('a', 'b', 'before'),
                    drop('c', 'd'),
                    tree.getParentId('a'),
                    moves.length,
                ];
            });
            assert.deepEqual(blocked, [false, false, false, '#', 0]);
            const title = (text) =>
                page.locator('.cmtree .wb-title').filter({ hasText: new RegExp('^' + text + '$') });
            const source = title('a');
            await source.dragTo(title('b'));
            assert.deepEqual(await page.evaluate(() => [tree.getParentId('a'), moves.length]), [
                '#',
                0,
            ]);
            await source.dragTo(title('c'));
            const result = await page.evaluate(() => {
                const parent = tree.getParentId('a');
                meta.destroy();
                tree.destroy();
                return [parent, moves, violations];
            });
            assert.deepEqual(result, [
                'c',
                [['changeParentOrderHrGroup', { oid: 'a', parentOid: 'c', preOid: 'd' }]],
                [],
            ]);
            assert.deepEqual(errors, []);
        },
    );
}

test('Wunderbaum 다중 선택 복원, 검색, 노드 변경, 비활성화와 종료 후 응답을 검증한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    await page.evaluate(() => {
        document.querySelector('#app').innerHTML =
            `<input name="treeSearchInput"><button class="tree-search-btn"></button>
        <button class="tree-expand-btn"></button><div class="tree-cont"><div class="cmtree" style="height:240px"></div></div>`;
        const config = nowJS.info.getInfo('WubtreeInfoMultSelect', true);
        window.tree = new nowJS.ui.CmWubTree('#app', {
            cache: true,
            rootValue: '',
            treeInfo: config,
        });
        tree.getUICache = () => ({ selectedId: 'deleted' });
        tree.setUICache = () => {};
        tree.listDataRemote = (opts) =>
            opts.successCallback({
                list: [
                    { _id: 'a', name: '본사', itemStatus: 'ENABLED' },
                    { _id: 'b', name: '영업', parentOid: 'a' },
                    { _id: 'c', name: '개발' },
                ],
            });
        tree.init();
        tree.initSearchEvent();
        tree.initExpandEvent();
    });
    await page.waitForFunction(() => tree.getFirstSelected() === 'a');
    const result = await page.evaluate(async () => {
        tree.select('c');
        await tree.reloadAll();
        const ids = tree.getSelected();
        const actions = [];
        tree.afterAddNode = (id, node, pos) => actions.push(['add', id, node.key, pos]);
        tree.afterEditNode = (item) => actions.push(['edit', item._id]);
        tree.afterRemoveNode = (node) => actions.push(['remove', node.key]);
        tree.addNode('a', { _id: 'new', parentOid: 'a', name: '기획' }, 'first');
        const first = tree.getChildren('a');
        tree.editNode({ _id: 'new', parentOid: 'c', name: '관리', itemStatus: 'DISABLED' });
        const moved = tree.getNodeInfo('new');
        tree.disableNode('new', { withParent: true });
        const disabled =
            tree.isNodeDisabled('c') && !tree.checkDragStart({ node: tree.getNode('new') });
        tree.enableNode('c', { withChildren: true });
        const enabled =
            !tree.isNodeDisabled('new') && tree.checkDragStart({ node: tree.getNode('new') });
        tree.removeNode('new');
        const input = document.querySelector('[name=treeSearchInput]');
        input.value = '영업';
        input.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', bubbles: true }));
        const filtered = tree.uiObject.isFilterActive();
        input.value = '';
        document.querySelector('.tree-search-btn').click();
        const clear = !tree.uiObject.isFilterActive();
        let finish;
        tree.listDataRemote = (opts) => (finish = opts.successCallback);
        const late = tree.reloadAll(() => actions.push('late'));
        tree.destroy();
        finish({ list: [] });
        await late;
        document.querySelector('.tree-expand-btn').click();
        return {
            ids,
            actions,
            first,
            edited: [moved.parentId, moved.title],
            disabled,
            enabled,
            filtered,
            clear,
            violations,
        };
    });
    assert.deepEqual(result, {
        ids: ['a', 'c'],
        actions: [
            ['add', 'a', 'new', 'first'],
            ['edit', 'new'],
            ['remove', 'new'],
        ],
        first: ['new', 'b'],
        edited: ['c', '관리'],
        disabled: true,
        enabled: true,
        filtered: true,
        clear: true,
        violations: [],
    });
    assert.deepEqual(errors, []);
});

test('Wunderbaum 사용자 컬럼, Bootstrap 다크 모드와 HTML 정제를 확인한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    await page.evaluate(() => {
        document.documentElement.dataset.bsTheme = 'dark';
        document.querySelector('#app').innerHTML =
            '<div class="tree-cont"><div class="cmtree" style="height:250px"></div></div>';
        const config = nowJS.info.getInfo('WubtreeInfo', true);
        config.columns = [
            { id: '*', title: '이름' },
            {
                id: 'note',
                title: '설명',
                html: true,
                render: (value) => '<strong>' + value + '</strong><img onerror="window.bad=1">',
            },
        ];
        const tree = (window.tree = new nowJS.ui.CmWubTree('#app', {
            treeInfo: config,
            controlbutton: true,
        }));
        tree.listDataRemote = (opts) =>
            opts.successCallback({
                list: [
                    { _id: 'x', name: '제목', note: '내용', itemStatus: 'ENABLED' },
                    { _id: 'y', name: '다른 행', note: '두 번째' },
                ],
            });
        tree.init();
    });
    await page.waitForFunction(
        () =>
            document.querySelector('.cmtree .wb-active') &&
            document.querySelector('.cmtree strong'),
    );
    await page.evaluate(() => {
        window.nodeViewCalls = [];
        tree.openView = (id) => nodeViewCalls.push(id);
    });
    const selected = page.locator('.cmtree .wb-row.wb-active');
    assert.ok(await selected.locator('.wb-node').evaluate(cell =>
        cell.getBoundingClientRect().right <= cell.nextElementSibling.getBoundingClientRect().left + 1
    ), '이름 셀과 다음 열이 겹치지 않는다');
    assert.equal(await page.locator('.cmtree .dropdown-toggle:visible').count(), 1);
    await selected.locator('.dropdown-toggle').click({ timeout: 3000 });
    assert.equal(await selected.locator('.dropdown-menu').isVisible(), true);
    await selected.locator('.tree-node-view-btn').click({ timeout: 3000 });
    assert.deepEqual(await page.evaluate(() => [nodeViewCalls, tree.getFirstSelected()]), [
        ['x'],
        'x',
    ]);
    assert.equal(await selected.locator('.dropdown-menu').isVisible(), false);
    const state = await page.evaluate(() => {
        const row = document.querySelector('.wb-row.wb-active');
        const bg = getComputedStyle(row).backgroundColor;
        const data = [
            row.querySelector('strong').textContent,
            row.querySelectorAll('.dropdown').length,
            !!row.querySelector('[onerror]'),
            getComputedStyle(document.querySelector('.cmtree')).backgroundColor,
        ];
        document.documentElement.dataset.bsTheme = 'light';
        data.push(bg !== getComputedStyle(row).backgroundColor, violations);
        tree.destroy();
        return data;
    });
    assert.deepEqual(state, ['내용', 1, false, 'rgb(33, 37, 41)', true, []]);
    assert.deepEqual(errors, []);
});

test('Wunderbaum HTTP 및 GraphQL 오류 시 기존 트리를 보존하고 재시도한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    let requests = 0;
    await page.route('**/graphql', (route) => {
        requests++;
        if (requests === 2)
            return route.fulfill({ status: 500, json: { message: 'server error' } });
        if (requests === 3) return route.fulfill({ json: { errors: [{ message: 'invalid' }] } });
        const list = [
            { oid: 'a', parentOid: '', groupName: '응답' + requests, itemStatus: 'ENABLED' },
        ];
        return route.fulfill({ json: { data: { hrGroup: { result: { list, totalCount: 1 } } } } });
    });
    await page.evaluate(() => {
        document.querySelector('#app').innerHTML =
            '<div class="cmtree" style="height:260px"></div>';
        const config = nowJS.info.getTreeInfo('HrGroupGrid', 'WubtreeInfo', 'HrGroupValidate');
        Object.assign(config, { inputform: false, viewform: false, filter: false, cache: false });
        window.tree = new nowJS.ui.CmWubTree('#app', config);
        nowJS.web.alert = () => {};
        tree.gqlAlertError = () => {};
        tree.init();
    });
    await page.waitForFunction(() => tree.getFirstSelected() === 'a');
    await page.evaluate(() => {
        window.completed = 0;
        window.results = [];
        window.retry = async () => {
            await tree.reloadAll(() => completed++);
            results.push([tree.getFirstSelected(), tree.getNode('a').title, completed]);
        };
    });
    for (let i = 1; i <= 3; i++) {
        await page.evaluate(() => {
            retry();
        });
        await page.waitForFunction((n) => results.length === n, i);
    }
    assert.deepEqual(await page.evaluate(() => [results, violations]), [
        [
            ['a', '응답1', 0],
            ['a', '응답1', 0],
            ['a', '응답4', 1],
        ],
        [],
    ]);
    assert.equal(requests, 4);
    assert.deepEqual(errors, []);
});
