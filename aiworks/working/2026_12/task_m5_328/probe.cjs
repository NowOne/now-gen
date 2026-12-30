'use strict';
const assert = require('node:assert/strict');

async function checkUserPicker(page, base) {
    await page.goto(`${base}/adm/hr-dept-user?nowJsApp=true`);
    const root = page.locator('#nowjs-department-users');
    const department = root.locator('select[name=department]');
    await department.locator('option[value=deptoid0002]').waitFor({ state: 'attached' });
    await department.selectOption('deptoid0002');
    await page.waitForFunction(() => document.querySelectorAll('#nowjs-department-users tbody tr[data-oid]').length === 6);
    const pick = root.locator('[data-pick]');
    const detail = root.locator('[data-detail]');
    const value = root.locator('[data-value]');
    const dialog = root.locator('dialog[data-nowjs-dialog=membership-user]');
    const list = dialog.locator('select');
    const opened = async () => {
        await pick.click();
        await list.locator('option').first().waitFor({ state: 'attached' });
    };
    await opened();
    const ids = await list.locator('option').evaluateAll((options) => options.map((item) => item.value));
    assert.ok(ids.length >= 2);
    await list.selectOption(ids[0]);
    await page.keyboard.press('Escape');
    await dialog.waitFor({ state: 'hidden' });
    assert.equal(await value.textContent(), '');
    assert.ok(await pick.evaluate((element) => element === document.activeElement));
    await opened();
    await list.selectOption(ids[0]);
    const confirmed = page.waitForRequest((request) => request.postDataJSON()?.query?.startsWith('query NowJsUserDetail('));
    await dialog.locator('[data-confirm]').click();
    assert.equal((await confirmed).postDataJSON().variables.oid, ids[0]);
    await dialog.waitFor({ state: 'hidden' });
    const name = await value.textContent();
    assert.ok(name);
    await opened();
    await list.selectOption(ids[1]);
    await dialog.locator('[data-cancel]').click();
    await dialog.waitFor({ state: 'hidden' });
    assert.equal(await value.textContent(), name);
    assert.ok(await pick.evaluate((element) => element === document.activeElement));
    const details = page.waitForRequest((request) => request.postDataJSON()?.query?.startsWith('query NowJsUserDetail('));
    await detail.click();
    assert.equal((await details).postDataJSON().variables.oid, ids[0]);
    await dialog.locator('[role=status]').getByText(name, { exact: true }).waitFor();
    await page.keyboard.press('Escape');
    await dialog.waitFor({ state: 'hidden' });
    assert.ok(await detail.evaluate((element) => element === document.activeElement));
    await page.setViewportSize({ width: 390, height: 844 });
    await page.evaluate(() => window.i18next.changeLanguage('en'));
    await opened();
    assert.equal(await dialog.locator('h2').textContent(), 'Choose user');
    assert.ok(await dialog.evaluate((element) => element.scrollWidth <= element.clientWidth + 1));
    await page.keyboard.press('Escape');
    await dialog.waitFor({ state: 'hidden' });
    await page.evaluate(() => window.i18next.changeLanguage('ko'));
    assert.equal(await root.locator('tbody tr[data-oid]').count(), 6);
    return { selection: true, cancel: true, focus: true, userDetail: true, narrow: true, locale: true, retainedMemberships: 6 };
}

module.exports = { checkUserPicker };

async function rawGraphql(page, base, query, variables) {
    return page.evaluate(async ({ endpoint, query, variables }) => {
        const header = document.querySelector('meta[name=_csrf_header]')?.content;
        const token = document.querySelector('meta[name=_csrf]')?.content;
        const headers = { 'Content-Type': 'application/json' };
        if (header && token) headers[header] = token;
        const response = await fetch(endpoint, { method: 'POST', headers, body: JSON.stringify({ query, variables }) });
        return response.json();
    }, { endpoint: `${base}/graphql`, query, variables });
}

const fields = 'oid groupOid userOid jobOid orgYn startTime itemStatus insertUser updateUser updateTime';
const member = async (page, base, oid) => {
    const response = await rawGraphql(page, base, `query ($oid: String!) { hrGroupUser { get(oid: $oid) { ${fields} } } }`, { oid });
    assert.equal(response.errors, undefined);
    return response.data.hrGroupUser.get;
};
const account = async (page, base, oid) => {
    const response = await rawGraphql(page, base, 'query ($oid: String!) { hrUser { get(oid: $oid) { oid userId userName deptOid userStatus itemStatus } } }', { oid });
    assert.equal(response.errors, undefined);
    return response.data.hrUser.get;
};
const equal = (column, keyword) => ({ column, keyword, opType: 'EQUAL' });
const links = async (page, base, userOid, groupOid) => {
    const response = await rawGraphql(page, base, `query ($search: SearchParam) { hrGroupUser { list(searchParam: $search) { ${fields} } } }`, { search: { needPage: false, isAll: true, columnList: [equal('userOid', userOid), equal('groupOid', groupOid), equal('itemStatus', 'ENABLED')] } });
    assert.equal(response.errors, undefined);
    return response.data.hrGroupUser.list;
};
const history = async (page, base, userOid) => {
    const response = await rawGraphql(page, base, 'query ($search: SearchParam) { shareHistory { count(searchParam: $search) } }', { search: { columnList: [equal('targetType', 'HrGroupUser'), equal('targetOid', userOid)] } });
    assert.equal(response.errors, undefined);
    return response.data.shareHistory.count;
};

async function checkMembershipWrite(page, base) {
    await page.goto(`${base}/adm/hr-dept-user?nowJsApp=true`);
    const root = page.locator('#nowjs-department-users');
    const department = root.locator('select[name=department]');
    await root.locator('.wb-row').filter({ hasText: '연구소' }).locator('.wb-expander').click();
    await department.locator('option[value=deptoid0003]').waitFor({ state: 'attached' });
    await department.selectOption('deptoid0003');
    const ownerOid = 'e2eMember5';
    const groupOid = 'deptoid0003';
    const accountBefore = await account(page, base, ownerOid);
    const previous = await member(page, base, 'e2eLink6');
    const historyBefore = await history(page, base, ownerOid);
    assert.deepEqual(await links(page, base, ownerOid, groupOid), []);
    const picker = root.locator('dialog[data-nowjs-dialog=membership-user]');
    await root.locator('[data-pick]').click();
    await picker.locator('input').fill('member5');
    await picker.locator('form button').click();
    await picker.locator(`select option[value=${ownerOid}]`).waitFor({ state: 'attached' });
    await picker.locator('select').selectOption(ownerOid);
    await picker.locator('[data-confirm]').click();
    await picker.waitFor({ state: 'hidden' });
    const editor = root.locator('dialog[data-nowjs-dialog=membership-editor]');
    const add = root.locator('[data-member-add]');
    const edit = root.locator('[data-member-edit]');
    const save = editor.locator('button[type=submit]');
    const job = editor.locator('input[name=jobOid]');
    let requests = 0;
    let created;
    const intercept = async (route) => {
        const operation = route.request().postDataJSON()?.query;
        if (operation?.startsWith('mutation NowJsAddMembership(')) {
            requests++;
            const response = await route.fetch();
            const body = await response.json();
            assert.equal(body.errors, undefined);
            created = body.data.hrGroupUser.add;
            await route.abort('failed');
        } else await route.continue();
    };
    await page.route('**/graphql', intercept);
    await add.click();
    assert.ok(await editor.locator('[data-member-user]').evaluate((element) => element.readOnly));
    await job.fill('joboid05');
    await save.evaluate((element) => { element.click(); element.click(); });
    await root.locator('[data-member-result]').getByText('소속이 저장되었습니다.', { exact: true }).waitFor();
    await page.unroute('**/graphql', intercept);
    assert.equal(requests, 1);
    assert.ok(created.oid && created.userOid === ownerOid && created.groupOid === groupOid);
    assert.equal(created.orgYn, 'N');
    assert.equal(created.insertUser, 'sysuseroid');
    assert.equal(created.updateUser, 'sysuseroid');
    assert.deepEqual((await links(page, base, ownerOid, groupOid)).map((row) => row.oid), [created.oid]);
    await root.locator(`tbody tr[data-oid="${created.oid}"]`).click();
    await edit.click();
    await job.waitFor({ state: 'visible' });
    await save.waitFor({ state: 'visible' });
    await page.waitForFunction(() => !document.querySelector('dialog[data-nowjs-dialog=membership-editor] button[type=submit]').disabled);
    assert.equal(await job.inputValue(), 'joboid05');
    await job.fill('joboid08');
    await save.click();
    await root.locator('[data-member-result]').getByText('소속이 저장되었습니다.', { exact: true }).waitFor();
    const edited = await member(page, base, created.oid);
    assert.equal(edited.jobOid, 'joboid08');
    assert.equal(edited.insertUser, created.insertUser);
    assert.equal(edited.updateUser, 'sysuseroid');
    assert.ok(edited.updateTime >= created.updateTime);
    await add.click();
    await job.fill('joboid01');
    const duplicate = page.waitForResponse((response) => response.request().postDataJSON()?.query?.startsWith('mutation NowJsAddMembership('));
    await save.click();
    const duplicateBody = await (await duplicate).json();
    assert.ok(duplicateBody.errors?.length);
    await page.waitForFunction(() => !document.querySelector('[data-close-editor]').disabled);
    await editor.locator('[data-close-editor]').click();
    assert.deepEqual((await links(page, base, ownerOid, groupOid)).map((row) => row.oid), [created.oid]);
    assert.deepEqual(await member(page, base, 'e2eLink6'), previous);
    assert.deepEqual(await account(page, base, ownerOid), accountBefore);
    assert.equal(await history(page, base, ownerOid), historyBefore);
    const removal = Number(process.env.M5_STAGE) >= 3 ? await checkMembershipRemoval(page, base, created.oid) : undefined;
    if (!removal) {
        // M5-02a의 독립 실행이 다음 컨텍스트의 읽기 기준을 변경하지 않도록 시험 소속만 복구한다.
        const restored = await rawGraphql(page, base, 'mutation ($oid: String!) { hrGroupUser { remove(oid: $oid) { oid itemStatus } } }', { oid: created.oid });
        assert.equal(restored.errors, undefined);
        assert.equal(restored.data.hrGroupUser.remove.itemStatus, 'DISABLED');
    }
    assert.deepEqual(await links(page, base, ownerOid, groupOid), []);
    assert.deepEqual(await member(page, base, 'e2eLink6'), previous);
    assert.deepEqual(await account(page, base, ownerOid), accountBefore);
    assert.equal(await history(page, base, ownerOid), historyBefore);
    return { added: true, edited: true, duplicateRejected: true, lostResponse: true, mutationRequests: requests, otherMembershipUnchanged: true, accountUnchanged: true, auditActor: true, representativeEvents: 0, restored: true, removal };
}

async function checkMembershipRemoval(page, base, oid) {
    const before = await member(page, base, oid);
    await page.goto(`${base}/adm/hr-dept-user?nowJsApp=true`);
    const root = page.locator('#nowjs-department-users');
    const department = root.locator('select[name=department]');
    await root.locator('.wb-row').filter({ hasText: '연구소' }).locator('.wb-expander').click();
    await department.locator('option[value=deptoid0003]').waitFor({ state: 'attached' });
    await department.selectOption('deptoid0003');
    await root.locator(`tbody tr[data-oid="${oid}"]`).click();
    const remove = root.locator('[data-member-remove]');
    const dialog = root.locator('dialog[data-nowjs-dialog=membership-editor]');
    const confirm = dialog.locator('button[type=submit]');
    let count = 0;
    const intercept = async (route) => {
        if (route.request().postDataJSON()?.query?.startsWith('mutation NowJsRemoveMembership(')) {
            count++;
            assert.deepEqual(route.request().postDataJSON().variables, { oid });
            const response = await route.fetch();
            const body = await response.json();
            assert.equal(body.errors, undefined);
            assert.equal(body.data.hrGroupUser.remove.oid, oid);
            assert.equal(body.data.hrGroupUser.remove.itemStatus, 'DISABLED');
            await route.abort('failed');
        } else await route.continue();
    };
    await page.route('**/graphql', intercept);
    const open = async () => {
        await remove.click();
        await page.waitForFunction(() => !document.querySelector('dialog[data-nowjs-dialog=membership-editor] button[type=submit]').disabled);
        assert.equal(await dialog.locator('[data-member-oid]').inputValue(), oid);
        assert.ok(await dialog.locator('[data-remove-confirm]').isVisible());
    };
    await open();
    await dialog.locator('[data-close-editor]').click();
    await dialog.waitFor({ state: 'hidden' });
    assert.equal(count, 0);
    assert.deepEqual(await member(page, base, oid), before);
    await open();
    await confirm.evaluate((element) => { element.click(); element.click(); });
    await root.locator('[data-member-result]').getByText('소속이 해제되었습니다.', { exact: true }).waitFor();
    await page.unroute('**/graphql', intercept);
    assert.equal(count, 1);
    const after = await member(page, base, oid);
    assert.equal(after.itemStatus, 'DISABLED');
    assert.equal(after.oid, before.oid);
    assert.equal(after.groupOid, before.groupOid);
    assert.equal(after.userOid, before.userOid);
    assert.equal(after.jobOid, before.jobOid);
    assert.equal(after.insertUser, before.insertUser);
    assert.equal(after.updateUser, 'sysuseroid');
    assert.ok(after.updateTime >= before.updateTime);
    await root.locator(`tbody tr[data-oid="${oid}"]`).waitFor({ state: 'detached' });
    assert.ok(await remove.isDisabled());
    return { cancelled: true, lostResponse: true, mutationRequests: count, relationOnly: true, disabled: true, auditActor: true };
}

module.exports.checkMembershipWrite = checkMembershipWrite;

async function checkWriteDenied(denied, administrator, base) {
    const oid = 'm5-denied-relation';
    const deniedResult = await rawGraphql(denied, base, 'mutation ($input: HrGroupUserInput!) { hrGroupUser { add(input: $input) { oid } } }', { input: { oid, groupOid: 'deptoid0003', userOid: 'e2eMember5', jobOid: 'joboid01', orgYn: 'N', startTime: Date.now(), itemStatus: 'ENABLED' } });
    assert.ok(deniedResult.errors?.some((error) => error.extensions?.errorId === 'ACCESS_DENIED'));
    assert.equal(await member(administrator, base, oid), null);
    if (Number(process.env.M5_STAGE) >= 3) {
        const before = await member(administrator, base, 'e2eLink6');
        const deniedRemoval = await rawGraphql(denied, base, 'mutation ($oid: String!) { hrGroupUser { remove(oid: $oid) { oid } } }', { oid: before.oid });
        assert.ok(deniedRemoval.errors?.some((error) => error.extensions?.errorId === 'ACCESS_DENIED'));
        assert.deepEqual(await member(administrator, base, before.oid), before);
    }
    return true;
}

module.exports.checkWriteDenied = checkWriteDenied;
