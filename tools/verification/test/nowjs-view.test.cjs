'use strict';
const assert = require('node:assert/strict');
const { readFileSync } = require('node:fs');
const { resolve } = require('node:path');
const { test } = require('node:test');
const { startBrowser, base } = require('./nowjs-browser.cjs');

async function script(page, file) {
    const url = '/fixture/' + file;
    await page.route('**' + url, (route) =>
        route.fulfill({ path: resolve(base, file), contentType: 'text/javascript' }),
    );
    await page.addScriptTag({ url });
}

// 서버가 채우는 ID와 th:replace만 처리하고 실제 공통 폼 구조를 사용한다.
async function template(page, modal) {
    const name = modal ? 'cmViewModal' : 'cmView';
    const html = readFileSync(
        resolve(
            __dirname,
            '../../../ui/components/src/main/resources/templates/ui',
            name + '.html',
        ),
        'utf8',
    );
    await page.evaluate(
        ({ html, modal }) => {
            const doc = new DOMParser().parseFromString(html, 'text/html');
            const root = doc.querySelector(modal ? '.modal' : '[th\\:id]');
            if (modal) {
                const content = doc.querySelector('[th\\:fragment="viewmodel-content-body"]');
                root.querySelector('.modal-body').replaceChildren(content);
            }
            root.id = modal ? 'item-view-HrUser-modal' : 'item-view-CorpCompany-cont-wrap';
            document.querySelector('#app').replaceChildren(root);
        },
        { html, modal },
    );
}

test('CmView와 CmViewModal 원본 메서드, ID 우선순위, 초기화 및 수정 성공 순서 비교', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const results = [];
    for (const classic of [true, false]) {
        const page = await openPage();
        if (classic) await script(page, 'ui/cm/cm.view.js');
        results.push(
            await page.evaluate(() => {
                const { CmView, CmViewModal, CmCrud } = nowJS.ui;
                history.replaceState({}, '', '?oid=url%20id');
                const compare = (Type) => {
                    const methods = Object.getOwnPropertyNames(Type.prototype)
                        .sort()
                        .map((name) => {
                            const d = Object.getOwnPropertyDescriptor(Type.prototype, name);
                            return [name, d.value?.length, !!d.get, !!d.set];
                        });
                    const fallback = new Type('#app', {}).entityId;
                    const log = [];
                    const view = new Type(
                        '#app',
                        { itemsInfo: [], filter: false, viewform: false, inputform: false },
                        { oid: 'first' },
                    );
                    if (Object.getPrototypeOf(Type.prototype) !== CmCrud.prototype)
                        throw Error('상속');
                    view.initExt = () => log.push('initExt');
                    view.openView = (id, info) => {
                        log.push(['get', id]);
                        info?.successCallback?.();
                    };
                    view.openEdit = (id, info) => log.push(['edit', id, info.event]);
                    view.onViewItem = (item, type) => log.push(['view', item.oid, type]);
                    view.edit = (info) => {
                        log.push(['save', info.event, info.type]);
                        info.successCallback({ item: { oid: 'second' } });
                    };
                    document.getElementById('app').innerHTML =
                        '<div class="item-input-cont-wrap"><input class="item-input-type" value="edit"></div>';
                    view.init();
                    view.init();
                    view.changeEntityId('second');
                    view.onOpenEdit('open');
                    view.onInputOk('ok');
                    view.localList = () => [{ _id: 'a:b' }];
                    const found = view.getItem('a:b');
                    const result = {
                        methods,
                        fallback,
                        log,
                        found,
                        name: view.uiName(),
                        id: view.entityId,
                    };
                    view.destroy();
                    return result;
                };
                return [compare(CmView), compare(CmViewModal), violations];
            }),
        );
        await page.close();
    }
    assert.deepEqual(results[1], results[0]);
    const [view, modal, csp] = results[1];
    assert.deepEqual(
        [view.methods.length, modal.methods.length, view.fallback, modal.fallback, csp],
        [12, 16, 'url id', undefined, []],
    );
    assert.deepEqual(errors, []);
});

for (const a2ui of [false, true]) {
    test(
        (a2ui ? 'A2UI' : '기존') + ' 회사 상세 화면 조회, 읽기 전용과 수정 후 재조회',
        async (t) => {
            const { openPage, errors } = await startBrowser(t);
            for (const readOnly of [false, true]) {
                const page = await openPage();
                await template(page, false);
                const calls = [];
                const item = {
                    oid: 'co1',
                    compId: 'abc',
                    compName: '회사명',
                    groupOid: 'grp',
                    subscribeYn: 'Y',
                    itemStatus: 'ENABLED',
                };
                await page.route('**/graphql', (route) => {
                    const { operationName, variables } = route.request().postDataJSON();
                    calls.push([operationName, variables]);
                    if (operationName === 'editCorpCompany')
                        item.compName = variables.input.compName;
                    return route.fulfill({ json: { data: { corpCompany: { item } } } });
                });
                await page.evaluate(
                    async ({ readOnly, a2ui }) => {
                        const root = document.querySelector('#app');
                        if (readOnly) {
                            root.dataset.readOnly = 'true';
                            if (!a2ui) {
                                // Git에서 가져온 역사 fixture는 dataset 대신 이 표식으로 읽기 전용을 판별한다.
                                root.insertAdjacentHTML(
                                    'beforeend',
                                    '<span hidden id="ui25d-company-view-mode"></span>',
                                );
                            }
                        }
                        nowJS.web.selectCompany = () => ({ oid: 'co1' });
                        nowJS.web.toast = () => {};
                        if (a2ui) {
                            const { A2ViewComponent } =
                                await import('/src/a2ui/components/form/view.component.js');
                            const { RequestScope } = await import('/src/a2ui/pagejs/request-scope.js');
                            const scope = new RequestScope(() => true);
                            nowJS.a2ui = { adapters: new Map() };
                            window.ctx = {
                                now: nowJS,
                                root,
                                create: (_, sel, info, params) =>
                                    A2ViewComponent.controllerFactory(
                                        root.querySelector(sel),
                                        info,
                                        params,
                                    )(),
                                start(view) {
                                    scope.observe(view);
                                    view.init();
                                    window.detail = view;
                                },
                            };
                        }
                    },
                    { readOnly, a2ui },
                );
                if (a2ui) {
                    await page.evaluate(async () => {
                        const { default: connect } = await import('/src/a2ui/adapters/corp-company-view.js');
                        connect(ctx);
                    });
                } else await script(page, 'pagejs/corp/admin.corp.company.view.js');
                await page
                    .locator('.item-view-form')
                    .getByText('회사명', { exact: true })
                    .waitFor();
                assert.equal(await page.locator('.row-edit-btn').isVisible(), !readOnly);
                if (!readOnly) {
                    await page.locator('.row-edit-btn i').click();
                    const field = page.locator('.item-input-form [name=compName]');
                    await field.fill('');
                    await page.locator('.item-input-btn-ok').click();
                    assert.equal(calls.length, 2);
                    await field.fill('수정회사');
                    await page.locator('.item-input-btn-ok').click();
                    await page
                        .locator('.item-view-form')
                        .getByText('수정회사', { exact: true })
                        .waitFor();
                    await page.locator('.modal-backdrop').waitFor({ state: 'detached' });
                    assert.equal(calls[2][1].input.oid, 'co1');
                    assert.equal(calls[2][1].input.compName, '수정회사');
                }
                assert.equal(calls[0][1].oid, 'co1');
                assert.deepEqual(
                    calls.map((c) => c[0]),
                    readOnly
                        ? ['getCorpCompany']
                        : ['getCorpCompany', 'getCorpCompany', 'editCorpCompany', 'getCorpCompany'],
                );
                assert.deepEqual(
                    await page.evaluate((a2ui) => {
                        if (a2ui) detail.destroy();
                        else nowJS.web.destroyPage();
                        return [
                            document.querySelector('.item-view-form').childElementCount,
                            violations,
                        ];
                    }, a2ui),
                    [0, []],
                );
                await page.close();
            }
            assert.deepEqual(errors, []);
        },
    );
}

test('HR 상세 모달은 명시적으로 조회하고 편집 결과를 재조회 없이 반영한 뒤 이벤트와 폼을 정리한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    await template(page, true);
    const calls = [];
    await page.route('**/graphql', (route) => {
        const { operationName, variables } = route.request().postDataJSON();
        calls.push([operationName, variables]);
        const item = {
            oid: 'u1',
            userName: variables.input ? variables.input.userName + ' 저장됨' : '직원',
        };
        return route.fulfill({ json: { data: { hrUser: { item } } } });
    });
    await page.evaluate(() => {
        const info = nowJS.info.getGridInfo('HrUserGrid', 'DataTableInfo', 'HrUserValidate');
        info.itemsInfo = info.itemsInfo.filter((x) => ['oid', 'userName'].includes(x.name));
        info.filter = false;
        nowJS.web.toast = () => {};
        const selector = '#item-view-HrUser-modal';
        window.externalCount = 0;
        jQuery(selector).on('probe', () => window.externalCount++);
        window.detail = new nowJS.ui.CmViewModal(selector, info);
        detail.init();
        detail.initEvent();
        detail.init();
        detail.changeEntityId('u1');
        detail.reload();
    });
    assert.deepEqual(calls, []);
    await page.evaluate(() => detail.openView('u1'));
    const view = page.locator('.modal.show .item-view-form');
    await view.getByText('직원', { exact: true }).waitFor();
    await page.locator('.row-edit-btn i').click();
    await page.locator('.item-input-btn-todetail').click();
    await view.waitFor();
    await page.locator('.row-edit-btn').click();
    const field = page.locator('.item-input-form [name=userName]');
    await field.fill('');
    await page.locator('.item-input-btn-ok').click();
    assert.equal(calls.length, 3);
    await field.fill('수정');
    await page.locator('.item-input-btn-ok').click();
    await view.getByText('수정 저장됨', { exact: true }).waitFor();
    assert.deepEqual(
        calls.map((c) => c[0]),
        ['getHrUser', 'getHrUser', 'getHrUser', 'editHrUser'],
    );
    assert.equal(calls[3][1].input.oid, 'u1');
    await page.evaluate(() => {
        detail.destroy();
        detail.destroy();
    });
    await page.locator('.modal-backdrop').waitFor({ state: 'detached' });
    assert.deepEqual(
        await page.evaluate(() => {
            jQuery('#item-view-HrUser-modal').trigger('probe');
            return [
                externalCount,
                document.body.classList.contains('modal-open'),
                document.querySelectorAll('.item-view-form > *, .item-input-form > *').length,
                violations,
            ];
        }),
        [1, false, 0, []],
    );
    assert.deepEqual(errors, []);
});

test('모달을 여는 도중 화면을 종료해도 배경과 읽기 전용 표시를 정리한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    await template(page, true);
    await page.evaluate(() => {
        const root = document.querySelector('.modal');
        root.setAttribute('aria-hidden', 'true');
        const view = new nowJS.ui.CmViewModal('#' + root.id, {
            filter: false,
            itemsInfo: [],
            viewform: false,
            inputform: false,
        });
        view.init();
        view.showViewModal();
        view.destroy();
    });
    await page.waitForFunction(
        () =>
            !document.body.classList.contains('modal-open') &&
            !document.querySelector('.modal-backdrop'),
    );
    assert.deepEqual(
        await page.evaluate(() => [
            document
                .querySelector('.item-view-cont-wrap .card-footer')
                .classList.contains('d-none'),
            violations,
        ]),
        [false, []],
    );
    assert.deepEqual(errors, []);
});
