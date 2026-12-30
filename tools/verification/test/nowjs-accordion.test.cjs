'use strict';
const { test } = require('node:test');
const assert = require('node:assert/strict');
const { readFileSync } = require('node:fs');
const { resolve } = require('node:path');
const { startBrowser, base } = require('./nowjs-browser.cjs');
const template = readFileSync(
    resolve(
        __dirname,
        '../../../ui/components/src/main/resources/templates/ui/cmAccordion.html',
    ),
    'utf8',
);

async function load(page, file) {
    const url = '/fixture/' + file;
    await page.route('**' + url, (route) =>
        route.fulfill({ path: resolve(base, file), contentType: 'text/javascript' }),
    );
    await page.addScriptTag({ url });
}

async function mount(page, entity = 'Demo') {
    await page.evaluate(
        ({ template, entity }) => {
            const fragment = new DOMParser().parseFromString(template, 'text/html').body
                .firstElementChild;
            const root = fragment.firstElementChild;
            root.id = 'accordion-' + entity + '-cont-wrap';
            root.querySelector('.cmaccd-item-cont').id = 'accordion-' + entity + '-id';
            document.querySelector('#app').replaceChildren(fragment);
            window.selector = '#' + root.id;
        },
        { template, entity },
    );
}

test('CmAccordion 원본의 메서드 24개, 생성자, 그룹 순서, 렌더링 후크와 HTML을 비교한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const results = [];
    for (const classic of [true, false]) {
        const page = await openPage();
        if (classic) {
            await load(page, 'ui/cm/cm.ui.crud.js');
            await load(page, 'ui/cm/cm.accordion.js');
        }
        await mount(page);
        results.push(
            await page.evaluate(() => {
                const { CmAccordion, CmCrud } = nowJS.ui;
                if (Object.getPrototypeOf(CmAccordion.prototype) !== CmCrud.prototype)
                    throw Error('상속');
                const methods = Object.getOwnPropertyNames(CmAccordion.prototype)
                    .sort()
                    .map((name) => [name, CmAccordion.prototype[name].length]);
                const log = [];
                const ui = new CmAccordion(
                    selector,
                    {
                        entityName: 'Demo',
                        accdData: {},
                        onlyOneOpen: true,
                        listData: [
                            { oid: 'a', title: '첫째' },
                            { oid: 'b', title: '둘째' },
                        ],
                        itemsInfo: [
                            { name: 'oid', key: true },
                            {
                                name: 'title',
                                header: true,
                                render: (value, type, row) => {
                                    log.push([value, type, row._id]);
                                    return '<strong>' + value + '</strong>';
                                },
                            },
                        ],
                        groupInfoList: [
                            { name: 'basic', title: '<설정>', idList: ['b', 'a'] },
                            { name: 'other', i18n: 'common.button.edit', idList: [] },
                        ],
                    },
                    { prefix: 'test-' },
                );
                ui.onDraw = () => log.push('draw');
                ui.init();
                ui.init();
                const row = ui.getItem('a');
                const result = {
                    methods,
                    log,
                    name: ui.uiName(),
                    mode: ui.mode,
                    ids: ui.accdData.basic.map((item) => item._id),
                    title: ui._getListHtml('x'),
                    row: ui.renderListItem(row, ui.groupInfoList[0]),
                    headers: [...document.querySelectorAll('.accordion-button')].map((b) =>
                        b.textContent.trim(),
                    ),
                    groups: [...document.querySelectorAll('.accordion-collapse')].map((el) => [
                        el.id,
                        el.classList.contains('show'),
                        el.dataset.bsParent,
                    ]),
                    csp: violations,
                };
                ui.destroy();
                return result;
            }),
        );
        await page.close();
    }
    const [legacy, current] = results;
    assert.equal(legacy.methods.length, 25);
    assert.deepEqual(
        current.methods.filter(([name]) => name === 'onOpenAdd'),
        [['onOpenAdd', 1]],
    );
    current.methods = current.methods.filter(([name]) => name !== 'onOpenAdd');
    assert.deepEqual(current, legacy);
    assert.deepEqual(current.ids, ['b', 'a']);
    assert.deepEqual(current.log, [
        ['둘째', 'display', 'b'],
        ['첫째', 'display', 'a'],
        'draw',
        ['첫째', 'display', 'a'],
    ]);
    assert.deepEqual(current.csp, []);
    assert.deepEqual(errors, []);
});

for (const single of [false, true]) {
    test('A2UI 로컬 목록과 Bootstrap 펼침·닫힘 및 종료, onlyOneOpen=' + single, async (t) => {
        const { openPage, errors } = await startBrowser(t);
        const page = await openPage();
        await mount(page);
        await page.evaluate(async (single) => {
            const { A2AccordionComponent } =
                await import('/src/a2ui/components/panel/accordion.component.js');
            const root = document.querySelector(selector);
            const wrapper = root.parentElement;
            wrapper.dataset.nowWidget = 'Accordion';
            wrapper.node = { props: { value: { onlyOneOpen: single } } };
            const options = {
                entityName: 'Demo',
                listData: [{ oid: '1', title: '표시' }],
                groupInfoList: [
                    { name: 'a', idList: ['1'] },
                    { name: 'b', idList: ['1'] },
                ],
                itemsInfo: [
                    { name: 'oid', key: true },
                    {
                        name: 'title',
                        header: true,
                        render: (value) => value + '<script>bad()</script><img onerror="bad()">',
                    },
                ],
            };
            window.widget = A2AccordionComponent.bind(root, options);
            widget.init();
            widget.init();
            if (widget.instance.uiInfo.onlyOneOpen !== single || options.onlyOneOpen !== undefined)
                throw Error('옵션 매핑');
            window.externalCount = 0;
            jQuery(root).on('probe', () => window.externalCount++);
        }, single);
        const state = async (expected) => {
            await page.waitForFunction(() => !document.querySelector('.collapsing'));
            assert.deepEqual(
                await page.evaluate(() =>
                    [...document.querySelectorAll('.accordion-button')].map((b) => [
                        b.ariaExpanded,
                        b
                            .closest('.accordion-item')
                            .querySelector('.accordion-collapse')
                            .classList.contains('show'),
                    ]),
                ),
                expected.map((flag) => [String(flag), flag]),
            );
        };
        await state([true, false]);
        assert.equal(
            await page.locator('.accordion-body script, .accordion-body [onerror]').count(),
            0,
        );
        const rows = page.locator('.accordion-body .row');
        assert.equal(await rows.evaluateAll((els) => new Set(els.map((el) => el.id)).size), 2);
        await page.locator('.accordion-button').nth(1).click();
        await state([!single, true]);
        await page.locator('.close-all-btn').click();
        await state([false, false]);
        await page.locator('.open-all-btn').click();
        await state([true, !single]);
        await page.evaluate(() => {
            const ui = widget.instance;
            ui.getItem('1').title = '수정';
            ui.redrawItem(ui.getItem('1'));
        });
        assert.deepEqual(await rows.allTextContents(), ['수정', '수정']);
        assert.equal(
            await page.locator('.accordion-body script, .accordion-body [onerror]').count(),
            0,
        );
        await page.evaluate(() => {
            widget.instance.closeAll();
            widget.destroy();
            widget.destroy();
            jQuery(selector).trigger('probe');
            widget.init();
        });
        await state([true, false]);
        await page.locator('.close-all-btn').click();
        await state([false, false]);
        assert.deepEqual(
            await page.evaluate(() => {
                widget.destroy();
                return [
                    externalCount,
                    document.querySelectorAll('.accordion-item').length,
                    violations,
                ];
            }),
            [1, 0, []],
        );
        assert.deepEqual(errors, []);
    });
}

test('기존 ShareCode 설정과 GraphQL로 상세·수정·검증·등록·삭제를 수행한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    await mount(page, 'ShareCode');
    const requests = [];
    const rows = [
        {
            oid: 'one',
            codeType: 'JOB',
            code: 'DEV',
            codeName: '개발',
            sortOrder: '0',
            itemStatus: 'ENABLED',
        },
    ];
    await page.route('**/graphql', (route) => {
        const { operationName, variables } = route.request().postDataJSON();
        requests.push([operationName, variables]);
        const { input, oid } = variables;
        let item = rows.find((row) => row.oid === (input?.oid || oid));
        if (operationName === 'addShareCode') {
            item = { oid: 'two', ...input };
            rows.push(item);
        }
        if (operationName === 'editShareCode') Object.assign(item, input);
        if (operationName === 'removeShareCode') rows.splice(rows.indexOf(item), 1);
        const shareCode =
            operationName === 'listWithPageShareCode'
                ? { result: { list: rows, totalCount: rows.length } }
                : { item };
        return route.fulfill({ json: { data: { shareCode } } });
    });
    await page.evaluate(() => {
        const info = nowJS.info.getGridInfo('ShareCodeGrid', 'DataTableInfo', 'ShareCodeValidate');
        info.filter = false;
        info.cache = false;
        info.groupInfoList = [
            { name: 'primary', idList: ['one', 'two'] },
            { name: 'copy', idList: ['one'] },
        ];
        document
            .querySelector(selector + ' .card-header')
            .insertAdjacentHTML(
                'beforeend',
                '<button class="row-add-btn"><span>등록</span></button>',
            );
        window.ui = new nowJS.ui.CmAccordion(selector, info);
        window.saved = [];
        ui.globalSuccessCallBack = (type) => saved.push(type);
        ui.init();
        ui.initEvent();
        ui.init();
    });
    const first = page.locator('.accordion-item').first();
    const action = async (type) => {
        await first.locator('.dropdown-toggle').first().click();
        await first
            .locator('.row-' + type + '-btn')
            .first()
            .click();
    };
    const closed = () => page.locator('.modal-backdrop').waitFor({ state: 'detached' });
    await first.getByText('개발', { exact: true }).waitFor();
    assert.equal(requests[0][1].searchParam.size, 10000);
    assert.equal(requests[0][1].searchParam.page, 0);
    await action('view');
    await page.locator('.item-view-cont-wrap.show').getByText('개발', { exact: true }).waitFor();
    await page.locator('.item-view-cont-wrap .modal-footer .item-view-btn-close').click();
    await closed();
    await action('edit');
    const form = page.locator('.item-input-cont-wrap.show');
    const name = form.locator('[name=codeName]');
    const ok = form.locator('.item-input-btn-ok');
    await name.fill('');
    await ok.click();
    assert.equal(requests.length, 3);
    await name.fill('개발팀');
    await ok.click();
    await first.getByText('개발팀', { exact: true }).waitFor();
    await closed();
    assert.equal(
        await page.locator('.accordion-body').getByText('개발팀', { exact: true }).count(),
        2,
    );
    assert.equal(requests.length, 4);
    assert.equal(requests[3][1].input.oid, 'one');
    await page.locator('.row-add-btn span').click();
    await form.waitFor();
    assert.equal(await ok.getAttribute('data-altid'), null);
    await form.locator('[name=codeType]').selectOption('JOB');
    await form.locator('[name=code]').fill('QA');
    await name.fill('품질');
    await form.locator('[name=itemStatus]').selectOption('ENABLED');
    await ok.click();
    await first.getByText('품질', { exact: true }).waitFor();
    await closed();
    assert.equal(requests[4][1].input.oid, undefined);
    await action('remove');
    await page.locator('#common-ui-confirm .confirm-btn-ok').click();
    await page.waitForFunction(() => ui.listData.length === 1 && ui.listData[0].oid === 'two');
    await closed();
    assert.equal(await page.locator('.accordion-body .row').count(), 1);
    assert.deepEqual(
        requests.map(([name]) => name),
        [
            'listWithPageShareCode',
            'getShareCode',
            'getShareCode',
            'editShareCode',
            'addShareCode',
            'listWithPageShareCode',
            'removeShareCode',
            'listWithPageShareCode',
        ],
    );
    assert.deepEqual(requests[6][1], { oid: 'one' });
    // 표시 직후의 닫기 요청도 전환이 끝나면 처리하고 다음 열기에 넘기지 않는다.
    await page.evaluate(() => {
        const modal = document.querySelector(ui.getViewSelector());
        window.earlyClose = [];
        modal.addEventListener('shown.bs.modal', () => earlyClose.push('shown'), { once: true });
        modal.addEventListener('hidden.bs.modal', () => earlyClose.push('hidden'), { once: true });
        const observer = new MutationObserver(() => {
            if (!modal.classList.contains('show')) return;
            observer.disconnect();
            earlyClose.push('close');
            modal.querySelector('.item-view-btn-close').click();
        });
        observer.observe(modal, { attributes: true, attributeFilter: ['class'] });
        ui.showViewModal();
    });
    await page.waitForFunction(() => earlyClose.includes('hidden'));
    assert.deepEqual(await page.evaluate(() => earlyClose), ['close', 'shown', 'hidden']);
    await closed();
    assert.deepEqual(
        await page.evaluate(() => {
            ui.destroy();
            ui.destroy();
            return [
                saved,
                violations,
                document.querySelectorAll('.item-view-form > *, .item-input-form > *').length,
            ];
        }),
        [['edit', 'add', 'remove'], [], 0],
    );
    assert.deepEqual(errors, []);
});
