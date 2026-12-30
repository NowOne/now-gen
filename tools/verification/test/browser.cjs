'use strict';

const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const {chromium} = require('playwright-core');
const {AdminPage, checkDepartmentUsers, p95, pixelRatio} = require('./support.cjs');

const mode = process.env.NOW_TEST_MODE;
assert.ok(['hr','cms','visual','perf'].includes(mode));
const output = path.join(process.env.NOW_EVIDENCE, mode);
fs.mkdirSync(output, {recursive:true});
const trace = [], network = [], messages = [];
const write = (name, data) => fs.writeFileSync(path.join(output,name), JSON.stringify(data,null,2) + '\n');
const step = name => {
    trace.push({step:name, ms:Math.round(performance.now())});
    write('trace.json',trace);
};

async function hr(admin) {
    step('hr-menu');
    await admin.openMenu('hr-dept-user');
    await checkDepartmentUsers(admin.page, step);
}

async function legacyHrLinks({page, origin}) {
    const route = '/adm/hr-dept-user';
    const tree = page.locator('[data-widget="SimpleTree_HrGroup"]');
    const grid = page.locator('[data-widget="Grid_HrGroupUser"]');
    async function checkScreen() {
        await tree.locator('[data-oid="deptoid0002"]').filter({hasText:'연구소'}).click();
        await grid.locator('tbody tr[data-oid]').nth(5).waitFor();
        assert.equal(await grid.locator('tbody tr[data-oid]').count(), 6);
        assert.equal(await page.locator('.now-a2ui').count(), 1);
        assert.equal(await page.locator('.now-a2ui [data-surface]').count(), 1);
        assert.equal(await tree.count(), 1);
        assert.equal(await grid.count(), 1);
    }
    for (const key of ['nowJsApp', 'nowJsSample']) {
        step('hr-legacy-' + key + '-get');
        const response = await page.goto(origin + route + '?' + key + '=true');
        assert.equal(response.status(), 200);
        assert.equal(response.request().method(), 'GET');
        await checkScreen();
    }

    // 실제 메뉴는 북마크 옵션 없이 경로만 전송한다. 다른 화면에서 진입해 이전 트리의 재사용을 막는다.
    step('hr-menu-post');
    const home = await page.goto(origin + '/adm');
    assert.equal(home.status(), 200);
    const menu = page.locator('aside nav a[href="/adm/hr-dept-user"]');
    await menu.waitFor({state:'attached'});
    if (!await menu.isVisible()) await menu.locator('..').locator('summary').click();
    const [fragment] = await Promise.all([
        page.waitForResponse(response => {
            const url = new URL(response.url());
            return response.request().method() === 'POST' && url.origin === origin &&
                url.pathname === '/adm/api/a2ui/pageinfo' && url.searchParams.get('path') === route;
        }),
        menu.click()
    ]);
    assert.equal(fragment.status(), 200);
    await page.waitForURL(origin + route);
    await checkScreen();
}

async function cms(admin) {
    step('cms-read');
    const {cmsContent} = await admin.query(
        'query($oid:String!){cmsContent{get(oid:$oid){oid liveRevOid draftRevOid}}}', {oid:'e2eNotice'});
    assert.deepEqual(cmsContent.get, {oid:'e2eNotice',liveRevOid:'e2eLive',draftRevOid:'e2eDraft'});
    step('cms-menu');
    await admin.openMenu('cms-content');
    await admin.grid.getByText('공개 공지',{exact:true}).first().waitFor();
}

async function performanceTest(admin) {
    const report = {warmup:5, iterations:100, concurrency:1, users:20, cacheHits:null, database:"H2", checks:[]};
    for (const [name, limit, query] of [
        ['get',100,'{hrUser{get(oid:"testoid"){oid userName}}}'],
        ['list',300,'{hrUser{list(searchParam:{needPage:false,isAll:true,limit:20,size:20}){oid userName}}}']
    ]) {
        step(name);
        const samples = [];
        for (let i = -report.warmup; i < report.iterations; i++) {
            const start = performance.now();
            const {hrUser} = await admin.query(query);
            const elapsed = performance.now() - start;
            if (name === 'get') assert.equal(hrUser.get.oid, 'testoid');
            else {
                if (i === -report.warmup) step("rows-" + hrUser.list.length);
                assert.equal(hrUser.list.length, 20);
                assert.equal(new Set(hrUser.list.map(row => row.oid)).size, 20);
            }
            if (i >= 0) samples.push(Number(elapsed.toFixed(3)));
        }
        report.checks.push({name,limit_ms:limit,p95_ms:p95(samples),samples_ms:samples});
        write('performance.json', report);
    }
    step('thresholds');
    assert.ok(report.checks.every(c => c.p95_ms <= c.limit_ms));
}

// 캔버스로 PNG를 해독해 헤더나 압축률 차이가 판정에 영향을 주지 않게 한다.
async function compare(page, current, reference) {
    const canvas = await page.evaluateHandle(async encoded => {
        const buffers = [];
        for (const data of encoded) {
            const image = await createImageBitmap(new Blob([Uint8Array.from(atob(data), c => c.charCodeAt(0))]));
            const canvas = document.createElement('canvas');
            canvas.width = image.width;
            canvas.height = image.height;
            const ctx = canvas.getContext('2d');
            ctx.drawImage(image,0,0);
            buffers.push(ctx.getImageData(0,0,image.width,image.height));
            image.close();
        }
        return buffers;
    }, [current, reference].map(buffer => buffer.toString('base64')));
    try {
        const sameSize = await canvas.evaluate(([a,b]) => a.width === b.width && a.height === b.height);
        if (!sameSize) return 1;
        const pixels = await canvas.evaluateHandle(images => images.map(i => i.data));
        return await pixels.evaluate(pixelRatio);
    } finally {
        await canvas.dispose();
    }
}

async function screenshot(admin, name) {
    return admin.grid.screenshot({path:path.join(output,name), animations:'disabled', caret:'hide',
        mask:[admin.grid.locator('input, textarea, tbody tr td')]});
}

async function visual(admin) {
    const directory = path.resolve(__dirname,'../../../build/test-baselines');
    const update = process.env.NOW_UPDATE_BASELINE === 'yes';
    const checks = [];
    for (const width of [1280,390]) {
        step('capture-' + width);
        await admin.page.setViewportSize({width,height:900});
        await admin.page.evaluate(() => document.fonts.ready);
        const name = 'hr-' + width + '.png';
        const baseline = path.join(directory,name);
        const shot = await screenshot(admin,name);
        if (update) checks.push({width,status:'RECORDED'});
        else if (!fs.existsSync(baseline)) checks.push({width,status:'MISSING'});
        else {
            const ratio = await compare(admin.page,shot,fs.readFileSync(baseline));
            checks.push({width,ratio,status:ratio <= 0.01 ? 'PASS' : 'FAIL'});
        }
    }
    if (update) {
        fs.mkdirSync(directory,{recursive:true});
        for (const {width} of checks) {
            const name = 'hr-' + width + '.png';
            fs.copyFileSync(path.join(output,name),path.join(directory,name));
        }
    }
    write('visual.json', checks);
    if (checks.some(c => c.status === 'MISSING')) throw new Error('MISSING');
    assert.ok(checks.every(c => c.status !== 'FAIL'));
}

async function run() {
    step('launch');
    const browser = await chromium.launch({headless:true,executablePath:process.env.CHROME_PATH});
    try {
        const page = await browser.newPage({locale:'ko-KR',timezoneId:'Asia/Seoul',reducedMotion:'reduce'});
        page.setDefaultTimeout(12000);
        const admin = new AdminPage(page, process.env.A2UI_ORIGIN);
        page.on('response', response => {
            const url = new URL(response.url());
            const kind = url.pathname === '/graphql' ? 'graphql' : response.request().resourceType();
            network.push({kind, status:response.status()});
        });
        page.on('console', msg => messages.push(msg.type()));
        page.on('pageerror', () => messages.push('pageerror'));
        try {
            step('login');
            await admin.loginAs(process.env.A2UI_TEST_LOGIN,process.env.A2UI_TEST_PASSWORD);
            if (mode === 'cms') await cms(admin);
            else if (mode === 'perf') await performanceTest(admin);
            else {
                step('hr-read');
                const {hrUser} = await admin.query('query($oid:String!){hrUser{get(oid:$oid){oid}}}', {oid:'testoid'});
                assert.equal(hrUser.get.oid,'testoid');
                await hr(admin);
                if (mode === 'hr') await legacyHrLinks(admin);
                if (mode === 'visual') await visual(admin);
            }
            assert.ok(!messages.includes('pageerror'));
            step('done');
        } catch (error) {
            step(/^(HTTP_\d{3}|GRAPHQL|MISSING)$/.test(error.message) ? error.message :
                error.name === 'TimeoutError' ? 'timeout' : 'failure');
            if (await admin.grid.isVisible()) await screenshot(admin,'failure.png').catch(() => {});
            throw error;
        }
    } finally {
        write('network.json',network);
        fs.writeFileSync(path.join(output,'browser-console.log'),messages.join('\n'));
        await browser.close();
    }
}

run().catch(() => { process.exitCode = 1; });
