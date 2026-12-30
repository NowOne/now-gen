'use strict';

const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const {chromium} = require('playwright-core');
const {AdminPage} = require('./support.cjs');

const output = path.join(process.env.NOW_EVIDENCE, 'tenant');
fs.mkdirSync(output, {recursive: true});
const trace = [];
function step(name, observations = {}) {
    trace.push({step: name, ...observations});
    fs.writeFileSync(path.join(output, 'trace.json'), JSON.stringify(trace, null, 2) + '\n');
}

async function signIn(browser, company, second = false) {
    const page = await browser.newPage({locale: 'ko-KR'});
    page.setDefaultTimeout(12000);
    const admin = new AdminPage(page, second ? process.env.SECOND_ORIGIN : process.env.A2UI_ORIGIN);
    step('login-' + company + (second ? '-extra' : ''));
    await admin.loginAs(company === 'A' ? 'bandisso' : 'companyb', process.env['PASSWORD_' + company]);
    // React는 서버의 허용 목록에서 등록된 화면만 골라 메뉴에 표시한다.
    const menu = page.locator('#allowed');
    const expected = 'E2E_' + company + (second ? 'clientExtra' : 'client0001');
    step('menu-' + expected);
    await menu.getByText(expected, {exact: true}).waitFor({state: 'attached'});
    const markers = (await menu.textContent()).match(/E2E_[AB]client(?:0001|Extra)/g);
    assert.deepEqual(markers, [expected]);
    assert.equal(await page.locator('#server-val-id').getAttribute('data-company'),
        company === 'A' ? 'corpcompany0001' : 'corpcompany0002');
    step('client-display-' + expected);
    assert.equal(await page.locator('html').getAttribute('data-client-oid'), second ? 'clientExtra' : 'client0001');
    await page.locator(second ? 'html.dark .shell.toggle' : 'html:not(.dark) .shell:not(.toggle)').waitFor();
    step('cms-link-' + expected);
    await page.locator('aside nav a[href="/adm/cms-content"]').waitFor({state: 'attached'});
    return admin;
}

async function notice(admin, company, round) {
    const other = company === 'A' ? 'B' : 'A';
    const title = '회사 ' + company + ' 공지';
    step('query-' + round);
    const {cmsContent} = await admin.query(`query($other:String!) {
        cmsContent {
            own:get(oid:"sameNotice"){oid cntTitle}
            foreign:get(oid:$other){oid cntTitle}
        }
    }`, {other: 'only' + other});
    assert.deepEqual(cmsContent, {own:{oid:'sameNotice', cntTitle:title}, foreign:null});
    step('grid-' + round);
    const response = await admin.page.goto(admin.origin + '/adm/cms-content');
    assert.equal(response.status(), 200);
    step('notice-' + round);
    const table = admin.page.locator('[data-widget="Grid_CmsContent"] table.records');
    await table.locator('tr[data-oid="sameNotice"]').getByText(title, {exact:true}).waitFor();
    const grid = await table.innerText();
    assert.ok(grid.includes('E2E_' + company + ' 전용'));
    assert.ok(!grid.includes('회사 ' + other + ' 공지') && !grid.includes('E2E_' + other + ' 전용'));
    assert.equal(await table.locator('tr[data-oid="only' + other + '"]').count(), 0);
    await table.screenshot({path:path.join(output, round + '.png')});
    step('checked-' + round, {title:cmsContent.own.cntTitle, foreign:cmsContent.foreign, grid:true});
}

async function denied(browser) {
    step('missing-company');
    const page = await browser.newPage();
    const admin = new AdminPage(page, process.env.A2UI_ORIGIN);
    await page.goto(admin.origin + '/adm');
    const form = page.locator('#signin-form');
    await form.locator('input[type=text]').fill('test');
    await form.locator('input[type=password]').fill(process.env.PASSWORD_UNMAPPED);
    await Promise.all([
        page.waitForResponse(response => response.request().method() === 'POST'),
        form.locator('[type=submit]').first().click()
    ]);
    await page.goto(admin.origin + '/adm');
    await form.waitFor();
    assert.equal(await page.locator('#allowed, .now-a2ui, aside nav').count(), 0);
    await page.close();
}

async function run() {
    step('launch');
    const browser = await chromium.launch({headless:true, executablePath:process.env.CHROME_PATH});
    try {
        const first = await signIn(browser, 'A');
        await notice(first, 'A', 'first');
        await notice(await signIn(browser, 'B'), 'B', 'second');
        await denied(browser);
        await notice(first, 'A', 'return');
        await notice(await signIn(browser, 'A', true), 'A', 'extra');
        await notice(await signIn(browser, 'A'), 'A', 'first-again');
        step('done');
    } finally {
        await browser.close();
    }
}

run().catch(error => {
    step('failed', {kind:error.name, reason:/^(HTTP_\d+|GRAPHQL)$/.test(error.message) ? error.message : undefined});
    process.exitCode = 1;
});
