'use strict';

const { test } = require('node:test');
const assert = require('node:assert/strict');
const { resolve } = require('node:path');
const { startBrowser, base } = require('./nowjs-browser.cjs');

async function loadLegacy(page, file) {
    await page.route('**/' + file, (route) =>
        route.fulfill({ path: resolve(base, file), contentType: 'text/javascript' }),
    );
    await page.addScriptTag({ url: '/' + file });
}

async function compare(page) {
    return page.evaluate(() => {
        const { ui, info, web } = nowJS;
        function signature(obj) {
            return Object.getOwnPropertyNames(obj)
                .sort()
                .map((key) => {
                    const d = Object.getOwnPropertyDescriptor(obj, key);
                    // 빌드에서 축약되는 클래스명 문자열의 길이는 함수 인자 수와 무관하다.
                    const arity = typeof d.value === 'function' ? d.value.length : undefined;
                    return [key, arity, !!d.get, !!d.set];
                });
        }
        const result = { methods: signature(ui.CmCrud.prototype), statics: signature(ui.CmCrud) };
        const app = document.getElementById('app');
        app.innerHTML = `<div class="item-list-cont-wrap"></div>
        <div class="item-view-cont-wrap d-none"><div class="item-view-form"></div></div>
        <div class="item-input-cont-wrap d-none"><input class="item-input-type"><button class="item-input-btn-ok"></button>
        <form class="item-input-form"></form></div>`;
        const form = new ui.CmCrud(
            '#app',
            {
                entityName: 'Example',
                inputform: true,
                viewform: true,
                inputFlat: true,
                viewFlat: true,
                initEditValues: { title: 'first' },
                formUnchangedList: ['company'],
                validate: { rules: { title: { required: true } } },
                itemsInfo: [
                    { name: 'oid', key: true, input: info.createHidden({ add: 'disable' }) },
                    {
                        name: 'title',
                        input: info.createInputText({ edit: 'readonly' }),
                        view: info.createTextView({ render: (v) => '#' + v }),
                    },
                    {
                        name: 'company',
                        input: info.createModalSelect({ editTitle: 'companyName' }),
                    },
                    { name: 'note', input: info.createTextarea(), view: info.createTextView() },
                    { name: 'amount', input: info.createInputText(), valueType: 'int' },
                    { name: 'active', input: info.createSwitch('Y'), boolval: true },
                    {
                        name: 'token',
                        input: info.createInputText({
                            add: 'none',
                            addDisabled: true,
                            edit: 'invisible',
                        }),
                    },
                    { name: 'extra', view: info.createTextareaView() },
                ],
            },
            { prefix: 'test-' },
        );
        result.uiName = form.uiName;
        const trace = [];
        for (const name of [
            'initFlat',
            'initInputForm',
            'initView',
            'initEvent',
            'initUiEvent',
            'initExt',
            'onAfterInit',
        ]) {
            const orig = form[name];
            form[name] = function (...args) {
                trace.push(name);
                return orig.apply(this, args);
            };
        }
        form.init();
        form.init();
        trace.push(form.getEditValue('title'));
        result.trace = trace;
        const log = [];
        form.getGqlQuery = (type) => ({ type });
        form.callGql = (query, options) => {
            log.push([query.type, query.variables, !!options.processResponse]);
            options.successCallback({ item: { oid: 'y', title: 'remote' } }, 'params');
        };
        form.globalSuccessCallBack = (type) => log.push('global-' + type);
        const hide = form.hideInputModal.bind(form);
        form.hideInputModal = () => {
            log.push('hide');
            hide();
        };
        const edit = (name, postFix) => document.getElementById(form.getEditId(name, postFix));
        form.setEditValue('company', 'Acme');
        form.openAdd();
        form.setEditValue('title', '  title  ');
        form.setEditValue('amount', '0');
        form.setEditValue('note', '  ');
        form.setEditValue('token', 'omitted');
        edit('active', '_check').click();
        result.add = [
            form.getInputMode(),
            edit('oid').disabled,
            form.getEditValue('active'),
            edit('token').closest('.input-col').classList.contains('d-none'),
            app.querySelector('.item-list-cont-wrap').classList.contains('d-none'),
        ];
        edit('active', '_check').click();
        form.add({ successCallback: () => log.push('added') });
        form.getItem = (oid) => ({
            oid,
            title: 'Joe',
            amount: 0,
            token: 'current',
            company: 'A',
            companyName: 'Company',
            note: 'one\ntwo',
            active: 'N',
            extra: 'plain',
        });
        form.openEdit('y');
        result.edit = [
            edit('title').readOnly,
            edit('token').closest('.input-col').classList.contains('invisible'),
            form.getEditValue('company', '-title'),
            form.getInputFormData(),
        ];
        form.edit({
            queryType: 'specialEdit',
            variables: { id: 'y' },
            successCallback: () => log.push('edited'),
        });
        const confirm = web.confirm;
        web.confirm = (title, callback) => callback(false);
        form.openRemove('cancel');
        web.confirm = (title, callback) => callback(true);
        form.openRemove('y', { successCallback: () => log.push('removed') });
        web.confirm = confirm;
        result.log = log;
        form.openView('y');
        result.view = [
            form.getViewValue('title'),
            form.getViewValue('note'),
            document.getElementById(form.getViewId('extra')).value,
        ];
        form.hideViewModal();
        form.uiInfo.inputDataRemote = true;
        form.openView('y', {
            successCallback: () => log.push('before-' + form.getViewValue('title')),
        });
        result.remote = form.getViewValue('title');
        form.hideViewModal();
        form.setInputAltId('y');
        const calls = [];
        for (const name of ['CmGrid', 'CmTree', 'CmView', 'CmViewModal', 'CmAccordion']) {
            const proto = ui[name].prototype;
            if (!(proto instanceof ui.CmCrud)) throw Error(name);
            form.editGql = (options) => calls.push([name, options.altId || '', options.event.id]);
            form.validator.valid = () => false;
            proto.onInputOk.call(form, { id: 'invalid' });
            form.validator.valid = () => true;
            form.afterOkValidate = () => false;
            proto.onInputOk.call(form, { id: 'blocked' });
            form.afterOkValidate = () => true;
            proto.onInputOk.call(form, { id: 'ok' });
        }
        result.calls = calls;
        form.destroy();
        return result;
    });
}

async function checkReset(page) {
    await page.evaluate(() => {
        const { ui, info } = nowJS;
        document.querySelector('.item-input-cont-wrap').classList.remove('d-none');
        const form = new ui.CmCrud('#app', {
            entityName: 'R',
            inputform: true,
            viewform: true,
            isInputPage: true,
            isViewPage: true,
            validate: { rules: {} },
            itemsInfo: [
                { name: 'note', input: info.createTextarea(), view: info.createTextView() },
                { name: 'user.title', view: info.createTextView() },
                { name: 'date', input: info.createDataPicker() },
                { name: 'role', input: info.createModalSelect({ editTitle: 'display' }) },
                { name: 'active', input: info.createSwitch('N') },
                { name: 'count', input: info.createInputText({ defaultValue: 0 }) },
                { name: 'alias', input: info.createInputText({ name: 'actual' }) },
                { name: 'file', input: { type: 'uploader', tplId: 'input-text-tpl' } },
            ],
        });
        const events = [];
        ui.setTemplate('summary-tpl', '<strong onclick="bad()">{{label}}</strong>');
        form.uiInfo.itemsInfo.push({
            name: 'summary',
            view: info.createTextView({ valueTplId: 'summary-tpl' }),
        });
        ui.CmUploadUI = class {
            init() {
                events.push('upload');
            }
            clear() {
                events.push('clear');
            }
            destroy() {
                events.push('destroy');
            }
        };
        form.init();
        const old = form.validator,
            date = form.uiCompMap['input-date'];
        form.uiCompMap['filter-date'] = { destroy: () => events.push('filter') };
        form.uiTypeMap['filter-date'] = 'datepicker';
        form.initInputForm();
        form.initUiEvent();
        if (old === form.validator || date.uiObject || events.join() !== 'upload,destroy,upload')
            throw Error('재초기화 ' + events);
        form.openAdd();
        if (form.getEditValue('count') !== '0') throw Error('zero');
        form.onEditItem(
            { note: 'prior', date: 1712200000000, role: 'id', display: 'role', alias: 'a' },
            'local',
        );
        if (form.getEditValue('actual') !== 'a') throw Error('alias');
        form.onEditItem({}, 'local');
        for (const key of ['note', 'date', 'role', 'actual'])
            if (form.getEditValue(key) !== '') throw Error('남은 값 ' + key);
        if (form.getEditValue('role', '-title')) throw Error('title');
        form.onViewItem(
            { note: 'prior', user: { title: '사용자' }, summary: { label: '<값>' } },
            'local',
        );
        if (
            document.getElementById(form.getViewId('summary')).innerHTML !==
            '<strong>&lt;값&gt;</strong>'
        )
            throw Error('상세 템플릿');
        if (form.getViewValue('user.title') !== '사용자') throw Error('경로');
        form.onViewItem({}, 'local');
        if (form.getViewValue('note') || form.getViewValue('user.title'))
            throw Error('남은 상세 값');
        form.setViewHtml('note', '<b onclick="bad()">ok</b><script>bad()</script>');
        if (document.getElementById(form.getViewId('note')).innerHTML !== '<b>ok</b>')
            throw Error('sanitize');
        ui.CmCrud.validModalSelectRequired(form, 'role');
        const title = document.getElementById(form.getEditId('role', '-title'));
        if (
            title.dataset.errorElemId !== form.getEditId('role', '-btn') ||
            form.validator.element(title)
        )
            throw Error('필수');
        form.setEditValue('role', '선택', '-title');
        ui.CmCrud.validModalSelectRemoveError(form, 'role');
        if (!form.validator.element(title)) throw Error('선택');
        form.uiInfo.formUnchangedList = ['role', 'date'];
        form.setEditValue('role', 'key');
        form.setFormInputValue('input', 'date', { date: 1712200000000 });
        form.openAdd();
        if (
            form.getEditValue('role') !== 'key' ||
            form.getEditValue('role', '-title') !== '선택' ||
            form.getEditValue('date') !== '1712200000000'
        )
            throw Error('유지 필드');
        const extra = document.querySelector(form.getFormSelector());
        extra.insertAdjacentHTML(
            'beforeend',
            '<input name="iptcb_name" value=" test " readonly><input name="skip" disabled value="fail"><input name="file" type="file"><select multiple name="many"><option selected>a</option><option selected>b</option></select>',
        );
        const values = form.getInputFormData();
        if (values.name !== 'test' || values.skip || values.file || values.many !== 'b')
            throw Error('전송 필드');
        const hidden = document.getElementById(form.getEditId('active'));
        const checkbox = document.getElementById(form.getEditId('active', '_check'));
        checkbox.click();
        if (form.getEditValue('active') !== 'Y') throw Error('change');
        form.destroy();
        checkbox.click();
        if (
            hidden.value !== 'Y' ||
            !events.includes('clear') ||
            events.filter((x) => x === 'destroy').length !== 2 ||
            events.filter((x) => x === 'filter').length !== 1
        )
            throw Error('destroy ' + events);
    });
}

test('CmCrud 원본과 Vite의 공개 API, 폼, 조회·저장·삭제, 상속 호환성을 비교한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const results = [];
    for (const classic of [true, false]) {
        const page = await openPage();
        if (classic) {
            await loadLegacy(page, 'ui/cm/cm.ui.crud.js');
            await loadLegacy(page, 'ui/cm/cm.grid.js');
            await loadLegacy(page, 'ui/cm/cm.tree.js');
            await loadLegacy(page, 'ui/cm/cm.view.js');
            await loadLegacy(page, 'ui/cm/cm.accordion.js');
        }
        results.push(await compare(page));
        if (!classic) await checkReset(page);
        assert.deepEqual(await page.evaluate(() => window.violations), []);
        await page.close();
    }
    assert.deepEqual(errors, []);
    const [before, after] = results;
    assert.deepEqual(after, before);
    assert.equal(after.uiName, 'CmCrud');
    assert.deepEqual(after.add, ['add', true, 'N', true, true]);
    assert.deepEqual(after.log.slice(0, 12), [
        ['add', { input: { title: 'title', company: 'Acme', amount: 0, active: true } }, true],
        'added',
        'hide',
        'global-add',
        ['specialEdit', { id: 'y' }, true],
        'edited',
        'hide',
        'global-edit',
        ['remove', { oid: 'y' }, false],
        'removed',
        'hide',
        'global-remove',
    ]);
    assert.deepEqual(after.view, ['#Joe', 'one\ntwo', 'plain']);
    assert.equal(after.remote, '#remote');
    assert.equal(after.calls.length, 5);
    assert.ok(after.calls.every((row) => row[2] === 'ok'));
});

test('선택 모달 위임, 취소, 확인, 복귀와 외부 이벤트 해제', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    await page.evaluate(() => {
        const modal = (html) =>
            '<div class="modal-dialog"><div class="modal-content">' + html + '</div></div>';
        document.querySelector('#app').innerHTML =
            '<div id="edit" class="modal">' +
            modal('<button class="pick" data-idx="1"><span>선택</span></button>') +
            '</div>' +
            '<div id="pick0" class="modal">' +
            modal('0') +
            '</div><div id="pick1" class="modal">' +
            modal(
                '<input class="select-name" value="user"><button class="select-btn-ok">선택</button>',
            ) +
            '</div>';
        const { CmCrud } = nowJS.ui;
        const grid = (window.grid = new CmCrud('#app', { inputBaseSel: '#edit', itemsInfo: [] }));
        grid.init();
        const events = (window.events = []);
        const choices = [0, 1].map((i) => ({
            getSelector: (s) => '#pick' + i + ' ' + s,
            deselectAll: () => events.push(i),
        }));
        let allow = false;
        nowJS.ui.BaseUiUtil.setSelectModalEvent({
            gridObj: grid,
            btnSel: '#edit',
            clickSel: '.pick',
            selectWrapSel: ['#pick0', '#pick1'],
            selectObj: choices,
            name: 'user',
            getSelectIndex: (event) => Number(event.currentTarget.dataset.idx),
            clickCallback: () => allow,
            okCallback: (g, s, e, i) =>
                events.push(
                    g === grid &&
                        s === choices[1] &&
                        e.currentTarget.matches('.select-btn-ok') &&
                        i === 1,
                ),
        });
        grid.showInputModal();
        document.querySelector('.pick span').click();
        if (!document.querySelector('#edit.show')) throw Error('취소');
        allow = true;
        document.querySelector('.pick span').click();
        document.querySelector('#pick1.show .select-btn-ok').click();
    });
    await page.waitForSelector('#edit.show');
    assert.deepEqual(
        await page.evaluate(() => {
            grid.hideInputModal();
            grid.destroy();
            document.querySelector('.pick span').click();
            return [events, window.violations, document.querySelectorAll('.modal-backdrop').length];
        }),
        [[1, 1, true], [], 0],
    );
    assert.deepEqual(errors, []);
});

test('기존 화면과 A2UI의 ShareConfig 동적 검증 및 CMS 게시글 저장 재정의', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    for (const a2ui of [false, true]) {
        const page = await openPage();
        await page.evaluate(() => {
            const j = nowJS;
            j.web.alert = () => {};
            j.a2ui = { adapters: new Map() };
            // 화면 스크립트가 생성하는 실제 복합 컨트롤러에 HTML과 서버 응답만 제공한다.
            j.ui.CmTreeNaviGrid = class extends j.ui.CmTreeNaviGrid {
                constructor(config) {
                    const { navi, grid } = config;
                    document.querySelector('#app').innerHTML =
                        '<div id="' +
                        navi.selector.slice(1) +
                        '"><div class="cmtree" style="height:240px"></div></div>' +
                        '<div id="' +
                        grid.selector.slice(1) +
                        '"><div class="item-input-cont-wrap"><input class="item-input-type"><button class="item-input-btn-ok"></button><form class="item-input-form"></form></div><div class="item-view-cont-wrap"><div class="item-view-form"></div></div><table class="grid-table"></table></div>';
                    Object.assign(navi.uiInfo, {
                        cache: false,
                        inputform: false,
                        viewform: false,
                        filter: false,
                    });
                    Object.assign(grid.uiInfo, {
                        isInputPage: true,
                        isViewPage: true,
                        cache: false,
                        filter: false,
                    });
                    super(config);
                    window.currentGroup = this;
                    window.current = this.grid;
                    this.navi.listDataRemote = (opts) =>
                        opts.successCallback({
                            list: [{ _id: 'board', oid: 'board', name: '선택' }],
                        });
                    this.grid.listDataRemote = (opts) =>
                        opts.successCallback({ result: { list: [], totalCount: 0 } });
                    this.grid.globalSuccessCallBack = () => {};
                    this.grid.hideInputModal = () => {};
                    this.grid.getItem = (oid) => ({ oid, cntOid: 'post', boardOid: 'board' });
                    this.grid.callGql = (query, options) => {
                        window.posts.push(query.variables.input);
                        options.successCallback({ item: {} });
                    };
                }
            };
            window.posts = [];
            j.gql.call = (options) => {
                if (!document.querySelector(current.getInputOkSelector()).disabled)
                    throw Error('조회 중 저장');
                options.gqlSuccessCallback({
                    item: { oid: 'post', cntTitle: '글', cntBody: '본문', cntSummary: '요약' },
                });
            };
            window.ctx = {
                now: j,
                on() {}, off() {},
                createCompound: (_, config) => {
                    const key =
                        config.grid.uiInfo.entityName === 'ShareConfig' ? 'groupOid' : 'boardOid';
                    return new j.ui.CmTreeNaviGrid({
                        ...config,
                        toGrid: { filter: { oid: key }, edit: { oid: key } },
                    });
                },
                start(group) {
                    group.init();
                },
                wrap(obj, name, handler) {
                    const orig = obj[name];
                    obj[name] = function (...args) {
                        return handler.call(this, orig?.bind(this), ...args);
                    };
                },
                graphql: { query: (_, action) => j.gql.getQuery(action + 'PostCmsContentBoard') },
                requests: { cancel() {}, call: (gql, options) => gql.call(options) },
            };
        });
        for (const [adapter, path] of [
            ['share-config', 'share/admin.share.config'],
            ['cms-content-board', 'cms/admin.cms.contentboard'],
        ]) {
            if (a2ui) {
                await page.evaluate(async (key) => {
                    const { default: connect } = await import('/src/a2ui/adapters/' + key + '.js');
                    connect(window.ctx);
                }, adapter);
            } else await loadLegacy(page, 'pagejs/' + path + '.js');
            await page.waitForFunction(
                (key) =>
                    key === 'share-config'
                        ? !!window.current?.applyConfigValueInput
                        : !!window.current?.setInputOkEnabled,
                adapter,
            );
            await page.waitForFunction(
                () => window.currentGroup.navi.getFirstSelected() === 'board',
            );
            if (adapter === 'share-config') {
                const result = await page.evaluate(() => {
                    const row = {
                        configInfo: JSON.stringify({
                            inputUi: 'digit',
                            valid: { required: true, digits: true, max: 3 },
                        }),
                        configValue: '4',
                    };
                    current.onEditItem(row, 'remote');
                    const value = () => document.getElementById(current.getEditId('configValue'));
                    const state = [value().tagName, current.validator.element(value())];
                    current.setEditValue('configValue', '3');
                    state.push(current.validator.element(value()));
                    current.openAdd();
                    state.push(value().tagName, value().value);
                    currentGroup.destroy();
                    return state;
                });
                assert.deepEqual(result, ['INPUT', false, true, 'TEXTAREA', '']);
            } else {
                const result = await page.evaluate(() => {
                    current.openAdd();
                    current.setEditValue('cntTitle', '새 글');
                    current.setEditValue('cntBody', '내용');
                    current.add();
                    current.openEdit('row');
                    if (
                        current.getInputAltId() !== 'row' ||
                        document.querySelector(current.getInputOkSelector()).disabled
                    )
                        throw Error('본문 조회');
                    current.edit();
                    currentGroup.destroy();
                    return posts;
                });
                assert.deepEqual(result, [
                    { boardOid: 'board', cntTitle: '새 글', cntBody: '내용', primaryYn: 'N' },
                    {
                        boardOid: 'board',
                        cntOid: 'post',
                        cntTitle: '글',
                        cntSummary: '요약',
                        cntBody: '본문',
                    },
                ]);
            }
        }
        assert.deepEqual(await page.evaluate(() => window.violations), []);
        await page.close();
    }
    assert.deepEqual(errors, []);
});

test('ShareCode 기존 info와 쿼리로 fetch 요청, 오류 후 재시도와 삭제를 확인한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    const requests = [];
    const data = {
        codeType: 'JOB',
        code: 'DEV',
        codeName: '개발',
        sortOrder: '0',
        itemStatus: 'ENABLED',
    };
    const item = { oid: 'one', ...data };
    await page.route('**/graphql', (route) => {
        const { operationName, variables } = route.request().postDataJSON();
        requests.push([operationName, variables]);
        if (requests.length === 3)
            return route.fulfill({ json: { errors: [{ message: '중복' }] } });
        return route.fulfill({ json: { data: { shareCode: { item } } } });
    });
    await page.evaluate(() => {
        document.querySelector('#app').innerHTML =
            '<div class="item-list-cont-wrap"></div><div class="item-input-cont-wrap"><input class="item-input-type"><form class="item-input-form"></form></div>';
        const config = nowJS.info.getGridInfo(
            'ShareCodeGrid',
            'DataTableInfo',
            'ShareCodeValidate',
        );
        const grid = (window.grid = new nowJS.ui.CmCrud('#app', {
            ...config,
            cache: false,
            inputFlat: true,
        }));
        grid.init();
        window.events = [];
        grid.globalSuccessCallBack = (type) => events.push(type);
        grid.openAdd();
        grid.setEditValue('codeType', 'JOB');
        grid.setEditValue('code', ' DEV ');
        grid.setEditValue('codeName', '개발');
        grid.setEditValue('itemStatus', 'ENABLED');
        if (!grid.validator.valid()) throw Error('ShareCodeValidate');
        grid.add();
    });
    await page.waitForFunction(() => events.includes('add'));
    await page.evaluate(() => grid.openEdit('one'));
    await page.waitForFunction(() => grid.getEditValue('oid') === 'one');
    await page.evaluate(() => {
        grid.setEditValue('codeName', '수정');
        grid.edit({ errorCallback: (errors) => events.push(errors[0].message) });
    });
    await page.waitForFunction(() => events.includes('중복'));
    assert.ok(await page.locator('.item-input-cont-wrap').isVisible());
    await page.evaluate(() => grid.edit());
    await page.waitForFunction(() => events.includes('edit'));
    await page.evaluate(() => grid.openRemove('one', { title: '개발' }));
    await page.locator('#common-ui-confirm .confirm-btn-ok').click();
    await page.waitForFunction(() => events.includes('remove'));
    assert.deepEqual(requests, [
        ['addShareCode', { input: data }],
        ['getShareCode', { oid: 'one' }],
        ['editShareCode', { input: { ...item, codeName: '수정' } }],
        ['editShareCode', { input: { ...item, codeName: '수정' } }],
        ['removeShareCode', { oid: 'one' }],
    ]);
    assert.deepEqual(
        await page.evaluate(() => {
            grid.destroy();
            return [events, window.violations];
        }),
        [['add', '중복', 'edit', 'remove'], []],
    );
    assert.deepEqual(errors, []);
});
