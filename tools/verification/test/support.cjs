'use strict';

const assert = require('node:assert/strict');

// 브라우저 없이 APIRequestContext와 인증 헤더만으로 호출할 수도 있다.
async function graphql(request, origin, query, variables = {}, headers = {}) {
    assert.match(origin, /^http:\/\/127\.0\.0\.1:\d+$/);
    const response = await request.post(origin + '/graphql', {
        data: {query, variables}, headers, maxRedirects: 0, timeout: 10000
    });
    try {
        if (response.status() !== 200) throw new Error('HTTP_' + response.status());
        const result = await response.json();
        if (result.errors?.length || !result.data) throw new Error('GRAPHQL');
        return result.data;
    } finally {
        await response.dispose();
    }
}

async function checkDepartmentUsers(page, step = () => {}) {
    step('department');
    const tree = page.locator('[data-widget="SimpleTree_HrGroup"]');
    const grid = page.locator('[data-widget="Grid_HrGroupUser"]');
    await tree.locator('[data-oid="deptoid0002"]').filter({hasText:'연구소'}).click();
    const rows = grid.locator('tbody tr[data-oid]');
    await rows.nth(5).waitFor();
    assert.equal(await rows.count(), 6);
    step('job-filter');
    const form = grid.locator('form.filters');
    await form.locator('[name="jobOid"]').fill('joboid05');
    await form.locator('[type=submit]').click();
    await page.waitForFunction(() =>
        document.querySelectorAll('[data-widget="Grid_HrGroupUser"][aria-busy=false] tbody tr[data-oid]').length === 1);
    assert.equal(await rows.count(), 1);
}

class AdminPage {
    constructor(page, origin) {
        assert.match(origin, /^http:\/\/127\.0\.0\.1:\d+$/);
        this.page = page;
        this.origin = origin;
        this.grid = page.locator('[data-widget^="Grid_"]').first();
    }

    async loginAs(login, password) {
        await this.page.goto(this.origin + '/adm');
        const form = this.page.locator('#signin-form');
        await form.locator('input[type=text]').fill(login);
        await form.locator('input[type=password]').fill(password);
        await form.locator('[type=submit]').first().click();
        await this.page.waitForURL(url => /^\/adm\/?$/.test(url.pathname));
        this.headers = await this.page.evaluate(() => ({
            [document.querySelector('meta[name=_csrf_header]').content]: document.querySelector('meta[name=_csrf]').content
        }));
    }

    query(query, variables) {
        return graphql(this.page.request, this.origin, query, variables, this.headers);
    }

    async openMenu(name) {
        assert.match(name, /^[a-z-]+$/);
        const response = await this.page.goto(this.origin + '/adm/' + name + '?ui=a2ui');
        assert.equal(response.status(), 200);
        await this.page.locator('.now-a2ui [data-surface]').waitFor();
    }

    async fill(form, fields) {
        for (const [selector, value] of Object.entries(fields)) {
            const input = form.locator(selector);
            if (await input.evaluate(element => element.tagName === 'SELECT')) await input.selectOption(value);
            else await input.fill(value);
        }
    }
}

function p95(samples) {
    assert.ok(samples.length);
    return [...samples].sort((a,b) => a - b)[Math.ceil(samples.length * 0.95) - 1];
}

// 브라우저와 Node 단위 시험에서 같은 RGBA 차이 계산을 쓴다.
function pixelRatio([a, b]) {
    let changed = 0;
    for (let i = 0; i < a.length; i += 4) {
        for (let c = i; c < i + 4; c++) {
            if (Math.abs(a[c] - b[c]) > 16) {
                changed++;
                break;
            }
        }
    }
    return changed * 4 / a.length;
}

module.exports = {graphql, AdminPage, checkDepartmentUsers, p95, pixelRatio};
