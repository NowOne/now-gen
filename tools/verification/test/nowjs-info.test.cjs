'use strict';

const { test } = require('node:test');
const assert = require('node:assert/strict');
const { readFileSync, readdirSync } = require('node:fs');
const { resolve } = require('node:path');
const { startBrowser, base } = require('./nowjs-browser.cjs');

test('원본의 전체 UI 설정과 GraphQL을 비교하고 언어 전환 시 UI만 다시 등록한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    const dir = require('./nowjs-classic.cjs').beforeUnification();
    const source = readdirSync(dir, { recursive: true })
        .filter(file => file.endsWith('.ui.info.js') || file.endsWith('.gql.query.js'))
        .sort()
        .map(file => {
            const register = readFileSync(resolve(dir, file), 'utf8').replace(/^export default /, '');
            return '(' + register + ')(window.nowJS);';
        })
        .join('\n');
    // 원본은 별도 객체에만 등록한다. 실제 화면의 nowJS는 Vite가 구성한 상태로 비교한다.
    await page.route('**/original-info.js', (route) =>
        route.fulfill({
            contentType: 'text/javascript',
            body: 'window.registerOriginal = function(window, jQuery) {\n' + source + '\n};',
        }),
    );
    await page.addScriptTag({ url: '/original-info.js' });
    const result = await page.evaluate(async () => {
        const { info, gql } = nowJS;
        const queries = { ...gql.query };
        const snapshot = (value) =>
            JSON.stringify(value, (_, v) => (typeof v === 'function' ? '[function]' : v));
        // 함수 이름은 압축 시 바뀐다. 실제 목록 표시·정렬과 상세보기 결과를 대조한다.
        const rendered = (config) => {
            const row = {
                positionName: '직위',
                gradeName: '직급',
                dutyName: '직책',
                jobName: '직무',
            };
            return config?.itemsInfo?.map((field) => {
                const options = field.input?.options || field.filter?.options;
                const value = options?.find((option) => option.value)?.value ?? 1700000000000;
                return [
                    field.render?.(value, 'display', row),
                    field.render?.(value, 'sort', row),
                    field.view?.render?.(
                        field.view.valueTplId === 'view-list-table-tpl' ? [row] : value,
                        row,
                    ),
                ];
            });
        };
        const checks = [];
        for (const language of ['ko', 'en', 'ko']) {
            if (i18next.language !== language) await nowJS.web.changeLanguage(language);
            const ui = {},
                operations = {};
            const reference = {
                ...nowJS,
                info: { ...info, setInfo: (name, value) => (ui[name] = value) },
                gql: { ...gql, setQuery: (name, value) => (operations[name] = value) },
            };
            registerOriginal({ nowJS: reference }, jQuery);
            // 독립 메뉴가 사라진 화면의 전용 설정은 언어 전환 후에도 등록하지 않는다.
            for (const entity of ['CtClientUser', 'CtClientUri', 'FlmFileAsset']) {
                for (const suffix of ['Grid', 'Validate']) {
                    const key = entity + suffix;
                    if (info.getInfo(key) != null) throw new Error('폐기된 화면 설정 ' + key);
                    if (!Object.hasOwn(ui, key)) throw new Error('비교 설정 누락 ' + key);
                    delete ui[key];
                }
            }
            checks.push({
                ui: Object.keys(ui).length,
                operations: Object.keys(operations).length,
                differentInfo: Object.keys(ui).filter(
                    (k) => snapshot(ui[k]) !== snapshot(info.getInfo(k)),
                ),
                differentRenderers: Object.keys(ui).filter(
                    (k) => snapshot(rendered(ui[k])) !== snapshot(rendered(info.getInfo(k))),
                ),
                differentQueries: Object.keys(operations).filter(
                    (k) =>
                        snapshot(operations[k]) !== snapshot(gql.query[k]) ||
                        queries[k] !== gql.query[k],
                ),
                extraQueries: Object.keys(gql.query).filter((k) => !Object.hasOwn(operations, k)),
            });
        }
        return { checks, violations };
    });
    for (const check of result.checks) {
        assert.deepEqual(check, {
            ui: 100,
            operations: 380,
            differentInfo: [],
            differentRenderers: [],
            differentQueries: [],
            extraQueries: [],
        });
    }
    assert.deepEqual(result.violations, []);
    assert.deepEqual(errors, []);
});

test('기존 hr-user 화면이 이식한 사용자·메타 설정과 공통코드로 신규 사용자를 등록한다', async (t) => {
    const { openPage, errors } = await startBrowser(t);
    const page = await openPage();
    const codes = [],
        users = [];
    await page.route('**/graphql', (route) => {
        const { operationName, variables } = route.request().postDataJSON();
        let data;
        if (operationName === 'listShareCode') {
            const code = variables.searchParam.columnList.keyword;
            codes.push(code);
            data = { shareCode: { list: [{ oid: code, codeName: code }] } };
        } else if (operationName === 'listWithPageHrUser') {
            data = { hrUser: { result: { list: users, totalCount: users.length } } };
        } else if (operationName === 'addHrUser') {
            const item = { oid: 'new-user', ...variables.input };
            users.push(item);
            data = { hrUser: { item } };
        } else {
            errors.push(operationName);
            return route.abort();
        }
        return route.fulfill({ json: { data } });
    });
    await page.evaluate(() => {
        document.getElementById('app').innerHTML = `
            <div id="app-content">
                <div id="grid-input-HrUserMeta-cont-wrap"><table class="grid-table"></table></div>
                <div id="grid-HrUser-cont-wrap">
                    <div class="item-filter"><form class="item-filter-form"></form></div>
                    <button class="row-add-btn">등록</button><table class="grid-table"></table>
                    <div class="item-input-cont-wrap modal" tabindex="-1">
                        <div class="modal-dialog"><div class="modal-content">
                            <input type="hidden" class="item-input-type">
                            <form class="item-input-form"></form>
                            <button class="item-input-btn-ok">저장</button>
                        </div></div>
                    </div>
                    <div class="item-view-cont-wrap"><div class="item-view-form"></div></div>
                </div>
            </div>`;
    });
    await page.route('**/admin.hr.user.js', (route) =>
        route.fulfill({
            path: resolve(base, 'pagejs/hr/admin.hr.user.js'),
            contentType: 'text/javascript',
        }),
    );
    await page.addScriptTag({ url: '/admin.hr.user.js' });
    await page.waitForSelector('#input-HrUser-positionOid option[value="POSITION"]', {
        state: 'attached',
    });
    await page.locator('#grid-HrUser-cont-wrap .row-add-btn').first().click();
    const division = page.locator('#input-HrUser-division');
    const status = page.locator('#input-HrUser-userStatus');
    await division.selectOption('EMPLOYEE');
    assert.equal(await status.inputValue(), 'INIT');
    await division.selectOption('EXTERNAL');
    assert.equal(await status.inputValue(), 'ACTIVE');
    await page.locator('.item-input-btn-ok').click();
    assert.equal(users.length, 0);
    await page.locator('#input-HrUser-userId').fill('newuser');
    await page.locator('#input-HrUser-userName').fill('신규 사용자');
    await page.locator('#input-HrUser-userEmail').fill('newuser@example.com');
    await page.locator('#input-HrUser-positionOid').selectOption('POSITION');
    await page.locator('.item-input-btn-ok').click();
    await page
        .locator('#grid-HrUser-cont-wrap tbody')
        .getByText('신규 사용자', { exact: true })
        .waitFor();
    assert.deepEqual(codes.sort(), ['DUTY', 'GRADE', 'POSITION']);
    assert.equal(users.length, 1);
    assert.equal(users[0].userStatus, 'ACTIVE');
    assert.equal(users[0].division, 'EXTERNAL');
    assert.equal(users[0].positionOid, 'POSITION');
    assert.deepEqual(await page.evaluate(() => violations), []);
    assert.deepEqual(errors, []);
});
