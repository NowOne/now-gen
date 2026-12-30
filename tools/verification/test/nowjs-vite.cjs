"use strict";

const assert = require("node:assert/strict");
const fs = require("node:fs/promises");
const path = require("node:path");
const { createHash } = require("node:crypto");
const { chromium } = require("playwright-core");

const [mode, origin, output] = process.argv.slice(2);
assert.ok(["dev", "jar"].includes(mode));
assert.match(origin, /^http:\/\/127\.0\.0\.1:\d+$/);
assert.ok(output, "검증 결과 경로를 지정하세요.");
const variant = process.env.NOWJS_TEST_VARIANT ?? (mode === "jar" ? "admin" : "sample");
const both = process.env.NOWJS_TEST_BOTH === "true";
const loginBaseline = process.env.NOWJS_TEST_LOGIN_BASELINE === "true";
const adminVite = process.env.NOWJS_TEST_ADMIN_VITE === "true";
const contextPath = process.env.NOWJS_TEST_CONTEXT_PATH ?? "";
assert.ok(["admin", "sample", "app", "base"].includes(variant));
assert.match(contextPath, /^(?:\/[a-zA-Z0-9_-]+)?$/);
const baseUrl = origin + contextPath;
const assetPrefix = contextPath + "/webjars/nowjs/2.0.0/" +
  (variant === "app" ? "dist/app/" : "vite/");

async function hashAsset(page, resourcePath) {
  const response = await page.request.get(origin + resourcePath);
  try {
    assert.equal(response.status(), 200);
    return createHash("sha256").update(await response.body()).digest("hex");
  } finally {
    await response.dispose();
  }
}

async function search(frame) {
  const department = frame.locator("select[name=department]");
  await department.locator("option", { hasText: "연구소" }).waitFor({ state: "attached" });
  await department.selectOption({ label: "연구소" });
  await frame.getByText("조회 결과 6명", { exact: true }).waitFor();
  assert.equal(await frame.locator("tbody tr").count(), 6);
  await frame.locator("input[name=job]").fill("joboid05");
  await frame.getByRole("button", { name: "검색" }).click();
  await frame.getByText("조회 결과 1명", { exact: true }).waitFor();
  assert.equal(await frame.locator("tbody tr").count(), 1);
  assert.equal(await frame.locator("tbody tr").last().locator("td").last().textContent(), "joboid05");
}

async function checkExistingRead(page, mode) {
  const tree = page.locator(mode === "a2ui" ? "now-tree" : "#tree-simple-HrGroup-cont-wrap");
  const grid = page.locator("#grid-HrGroupUser-cont-wrap").first();
  const rows = grid.locator("tbody tr:has(.row-edit-btn)");
  await tree.getByText("연구소", { exact: true }).first().click();
  await rows.nth(5).waitFor({ state: "attached" });
  await page.waitForLoadState("networkidle");
  assert.equal(await rows.count(), 6);
  await grid.locator("#filter-HrGroupUser-jobOid").selectOption("joboid05");
  await grid.locator(".item-filter-btn-ok:visible").first().click();
  await rows.nth(1).waitFor({ state: "detached" });
  await rows.first().waitFor({ state: "attached" });
  await page.waitForLoadState("networkidle");
  assert.equal(await rows.count(), 1);
  return [6, 1];
}

async function checkM8Groups(page, evidence) {
  const groups = [];
  const root = page.locator("#nowjs-department-users");
  for (const route of ["hr-group-user", "hr-vugroup-user"]) {
    const proof = page.waitForResponse((response) => {
      const url = new URL(response.url());
      return url.pathname.endsWith("/adm/api/session") && url.searchParams.get("page") === route;
    });
    const response = await page.goto(baseUrl + "/adm/" + route + "?nowJsApp=true");
    assert.equal(response.status(), 200);
    assert.equal((await proof).status(), 200);
    const markup = await response.text();
    assert.ok(markup.includes('href="' + contextPath + '/adm/' + route + '"'));
    const select = root.locator("select[name=department]");
    await select.locator('option[value="e2eTeam"]').waitFor({ state: "attached" });
    const options = await select.locator("option").evaluateAll((nodes) => nodes.map((node) => node.value));
    assert.equal(options.includes("deptoid0002"), route === "hr-group-user");
    assert.equal(await root.locator("input[name=job]").isVisible(), false);
    await select.selectOption("e2eTeam");
    await root.getByText("조회 결과 1명", { exact: true }).waitFor();
    assert.equal(await root.locator("tbody tr[data-oid]").count(), 1);
    assert.equal(await root.locator("thead th").count(), 1);
    groups.push({ route, groupCount: options.length - 1, membership: 1 });
  }

  await root.locator('tbody tr[data-oid="e2eLink10"]').click();
  await root.locator("[data-member-edit]").click();
  const editor = root.locator('dialog[data-nowjs-dialog="membership-editor"]');
  const note = editor.locator('input[name="otherNote"]');
  await note.waitFor({ state: "visible" });
  await note.fill("M8 isolated note");
  const mutation = page.waitForResponse((response) =>
    response.request().method() === "POST" &&
    response.url().endsWith("/graphql") &&
    response.request().postDataJSON()?.query?.startsWith("mutation NowJsEditMembership")
  );
  await editor.locator('button[type="submit"]').click();
  const changed = await mutation;
  assert.equal(changed.status(), 200);
  assert.deepEqual(changed.request().postDataJSON().variables.input, {
    oid: "e2eLink10",
    otherNote: "M8 isolated note",
  });
  const result = (await changed.json()).data.hrGroupUser.edit;
  assert.equal(result.otherNote, "M8 isolated note");
  assert.equal(result.jobOid, "joboid08");
  assert.equal(result.orgYn, "N");
  await editor.waitFor({ state: "hidden" });

  const restored = await page.goto(baseUrl + "/adm/hr-vugroup-user");
  assert.equal(restored.status(), 200);
  await page.locator("#grid-HrGroupUser-cont-wrap").first().waitFor({ state: "attached" });
  assert.equal(await root.count(), 0);
  const menu = page.locator('a.page-push-link[href$="/adm/hr-group-user"]').first();
  await menu.waitFor({ state: "attached" });
  const ajax = page.waitForResponse((response) => new URL(response.url()).pathname === contextPath + "/adm/hr-group-user"
    && response.request().method() === "POST");
  await menu.evaluate((link) => {
    link.setAttribute("href", link.getAttribute("href") + "?nowJsApp=true");
    link.click();
  });
  const fragment = await ajax;
  assert.equal(fragment.status(), 200);
  await root.locator('select[name="department"] option[value="e2eTeam"]').waitFor({ state: "attached" });
  assert.equal(await root.getAttribute("data-nowjs-page"), "hr-group-user");
  evidence.m8Groups = { groups, partialWrite: true, legacyRestore: true, menuPost: true };
}

async function checkM8HrManagement(page, evidence) {
  const root = page.locator("#nowjs-department-users");
  const groupPage = await page.goto(baseUrl + "/adm/hr-group?nowJsApp=true");
  assert.equal(groupPage.status(), 200);
  const tree = root.locator("[data-admin-navigation]");
  for (const label of ["부서", "연구소"]) {
    const row = tree.locator(".wb-row").filter({ has: page.getByText(label, { exact: true }) });
    await row.locator(".wb-expander").click();
  }
  await tree.getByText("제품개발팀", { exact: true }).click();
  const detail = root.locator("[data-admin-detail]");
  await detail.locator("input[name=oid]").waitFor();
  await page.waitForFunction(() => document.querySelector("[data-admin-detail] input[name=oid]")?.value === "deptoid0003");
  await detail.locator('input[name="name"]').fill("M8 제품개발팀");
  const rename = page.waitForResponse((response) => response.url().endsWith("/graphql") &&
    response.request().postDataJSON()?.query?.startsWith("mutation NowJsEditGroupNote"));
  await detail.locator("button").click();
  const renamed = await rename;
  assert.equal(renamed.status(), 200);
  assert.deepEqual(renamed.request().postDataJSON().variables.input, { oid: "deptoid0003", groupName: "M8 제품개발팀" });
  await root.getByText("소속이 저장되었습니다.", { exact: true }).waitFor();
  for (const label of ["부서", "연구소"]) {
    const row = tree.locator(".wb-row").filter({ has: page.getByText(label, { exact: true }) });
    await row.locator(".wb-expander").click();
  }
  await tree.getByText("M8 제품개발팀", { exact: true }).click();
  await page.waitForFunction(() => document.querySelector("[data-admin-detail] input[name=oid]")?.value === "deptoid0003");
  const move = root.locator("[data-admin-move]");
  const parent = move.locator("select");
  const choices = await parent.locator("option").evaluateAll((nodes) => nodes.map((node) => node.value));
  assert.ok(choices.includes("deptoid0004"));
  assert.ok(!choices.includes("VG") && !choices.includes("e2eTeam") && !choices.includes("deptoid0003"));
  await parent.selectOption("deptoid0004");
  const change = page.waitForResponse((response) => response.url().endsWith("/graphql") &&
    response.request().postDataJSON()?.query?.startsWith("mutation NowJsMoveGroup"));
  await move.locator("button").click();
  const moved = await change;
  assert.equal(moved.status(), 200);
  assert.equal((await moved.json()).data.hrGroup.changeParentOrder.parentOid, "deptoid0004");
  await root.getByText("소속이 저장되었습니다.", { exact: true }).waitFor();
  const groupLinks = await page.evaluate(async () => {
    const csrfName = document.querySelector('meta[name="_csrf_header"]').content;
    const csrf = document.querySelector('meta[name="_csrf"]').content;
    const endpoint = document.querySelector("#nowjs-department-users").dataset.nowjsGraphql;
    const response = await fetch(endpoint, { method: "POST", headers: { "Content-Type": "application/json", [csrfName]: csrf },
      body: JSON.stringify({ query: "query($search: SearchParam){hrGroupUser{listWithPage(searchParam:$search){list{oid groupOid userOid orgYn}}}}",
        variables: { search: { columnList: [{ column: "groupOid", keyword: "deptoid0003", opType: "EQUAL" }, { column: "itemStatus", keyword: "ENABLED", opType: "EQUAL" }], needPage: true, isAll: false, page: 0, size: 20 } } }) });
    return (await response.json()).data.hrGroupUser.listWithPage.list;
  });
  assert.deepEqual(groupLinks, [{ oid: "e2eLink7", groupOid: "deptoid0003", userOid: "e2eMember1", orgYn: "N" }]);

  const vgPage = await page.goto(baseUrl + "/adm/hr-vugroup?nowJsApp=true");
  assert.equal(vgPage.status(), 200);
  await tree.getByText("가상그룹", { exact: true }).waitFor();
  assert.equal(await tree.getByText("부서", { exact: true }).count(), 0);

  const userPage = await page.goto(baseUrl + "/adm/hr-user?nowJsApp=true");
  assert.equal(userPage.status(), 200);
  const search = root.locator("[data-admin-search]");
  await search.locator("input").fill("member4");
  await search.locator("button").click();
  const user = root.locator("tbody tr").filter({ hasText: "member4" });
  await user.waitFor();
  const originalViewport = page.viewportSize();
  await page.setViewportSize({width:390,height:844});
  await page.locator('.lang-btn[data-lang="en"]' ).evaluate(button => button.click());
  await root.getByRole('heading',{name:'Users',exact:true}).waitFor();
  await page.locator('.lang-btn[data-lang="ko"]' ).evaluate(button => button.click());
  await root.getByRole('heading',{name:'사용자',exact:true}).waitFor();
  await user.focus();
  assert.equal(await user.evaluate(node=>document.activeElement===node),true);
  await page.keyboard.press('Enter');
  await page.waitForFunction(() => document.querySelector("[data-admin-detail] input[name=oid]")?.value === "member4");
  assert.equal(await detail.locator("input[name=name]").inputValue(), "연구원 4");
  const relationLabels = await root.locator("[data-admin-memberships] li").allTextContents();
  assert.ok(relationLabels.some((label) => label.includes("deptoid0002") && label.includes("대표 부서")));
  assert.ok(relationLabels.some((label) => label.includes("e2eTeam") && label.includes("일반 소속")));
  await detail.locator("input[name=note]").fill("M8 user isolated note");
  const edited = page.waitForResponse((response) => response.url().endsWith("/graphql") &&
    response.request().postDataJSON()?.query?.startsWith("mutation NowJsEditUserNote"));
  await detail.locator("button").click();
  const saved = await edited;
  assert.equal(saved.status(), 200);
  assert.deepEqual(saved.request().postDataJSON().variables.input, {
    oid: "e2eMember4", userId: "member4", userStatus: "ACTIVE", userName: "연구원 4", userNote: "M8 user isolated note",
  });
  assert.equal((await saved.json()).data.hrUser.edit.userNote, "M8 user isolated note");
  await root.getByText("소속이 저장되었습니다.", { exact: true }).waitFor();
  assert.equal(await detail.locator("input[name=status]").inputValue(), "ACTIVE");
  assert.deepEqual(await root.locator("[data-admin-memberships] li").allTextContents(), relationLabels);
  if (originalViewport) await page.setViewportSize(originalViewport);
  evidence.hrManagement = { crossTypeFiltered: true, moved: true, userNote: true, protectedUserFields: true, keyboard: true, focus: true, viewport:390, ko:true, en:true };
}

async function checkM8Am(page, evidence) {
  const root = page.locator('#nowjs-department-users');
  const checks = [];
  for (const route of ['am-menu', 'am-resource', 'am-menu-perm', 'am-resource-perm', 'am-role', 'am-role-subject', 'am-role-perm', 'am-perm', 'am-perm-subject', 'am-entity-hash']) {
    const proof = page.waitForResponse(response => new URL(response.url()).searchParams.get('page') === route && response.url().includes('/adm/api/session'));
    const query = page.waitForResponse(response => response.url().endsWith('/graphql') && response.request().postDataJSON()?.query?.startsWith('query NowJsAmList'));
    assert.equal((await page.goto(baseUrl + '/adm/' + route + '?nowJsApp=true')).status(), 200);
    assert.equal((await proof).status(), 200);
    const body = await (await query).json();
    assert.ok(!body.errors, route + ': ' + JSON.stringify(body.errors));
    const result = Object.values(body.data)[0].listWithPage;
    await root.locator('[data-am-grid]').waitFor();
    if (result.list.length) {
      const row = root.locator('[data-am-grid] tbody tr[data-oid]').first();
      await row.waitFor(); await row.click();
      await root.locator('[data-am-details]').waitFor({state: 'visible'});
      if (['am-role-subject', 'am-role-perm', 'am-perm-subject', 'am-resource-perm', 'am-menu-perm'].includes(route)) {
        await root.locator('[data-am-related] table').waitFor();
      }
    }
    checks.push({ route, total: result.totalCount });
  }
  const permissionChecks = [];
  for (const [route, parent, perm] of [['am-role-perm', 'roleoid0002', 'permoid0004'], ['am-menu-perm', 'res_menu_0033', 'permoid0002'], ['am-resource-perm', 'res_menu_0100', 'permoid0004']]) {
    await page.goto(baseUrl + '/adm/' + route + '?nowJsApp=true');
    if (route === 'am-menu-perm') {
      await root.locator('[data-am-search] input').fill('부서 사용자');
      await root.locator('[data-am-search] button').click();
    }
    await root.locator('[data-am-grid] tbody tr[data-oid="' + parent + '"]').click();
    const assignment = root.locator('[data-am-permission]');
    await assignment.waitFor();
    const before = await root.locator('[data-am-related] tbody tr').count();
    await assignment.locator('input').fill(perm);
    page.once('dialog', dialog => dialog.accept());
    await assignment.locator('button').click();
    const added = root.locator('[data-am-related] tbody tr').filter({hasText: perm});
    await added.waitFor();
    assert.equal(await root.locator('[data-am-related] tbody tr').count(), before + 1);
    page.once('dialog', dialog => dialog.accept());
    await added.locator('[data-am-revoke]').click();
    await added.waitFor({state:'detached'});
    assert.equal(await root.locator('[data-am-related] tbody tr').count(), before);
    permissionChecks.push({route, restored: true});
  }
  evidence.amPermissionLinks = permissionChecks;
  await page.goto(baseUrl + '/adm/am-perm-subject?nowJsApp=true');
  await root.locator('[data-am-grid] tbody tr[data-oid="permoid0001"]').click();
  await root.locator('[data-am-related] tbody tr[data-oid="e2eRead"] [data-am-conditions]').click();
  const condition = root.locator('[data-am-condition]');
  await condition.waitFor();
  await condition.locator('[name=condType]').selectOption('JOB');
  await condition.locator('[name=condOid]').fill('joboid05');
  page.once('dialog', dialog => dialog.accept());
  await condition.locator('button').click();
  const conditionRow = root.locator('[data-am-condition-panel] tbody tr').filter({hasText: 'joboid05'});
  await conditionRow.waitFor();
  await root.getByText('권한 연결 변경을 확인했습니다.', {exact:true}).waitFor();
  page.once('dialog', dialog => dialog.accept());
  await conditionRow.locator('[data-am-remove-condition]').click();
  await conditionRow.waitFor({state:'detached'});
  await root.getByText('권한 연결 변경을 확인했습니다.', {exact:true}).waitFor();
  evidence.amCondition = {added: true, removed:true, restored:true};

  await page.goto(baseUrl + '/adm/am-role-subject?nowJsApp=true');
  await root.locator('[data-am-grid] tbody tr[data-oid="roleoid0002"]').click();
  const grant = root.locator('[data-am-grant]');
  await grant.waitFor();
  await grant.locator('[name=subjectType]').selectOption('USER');
  await grant.locator('[name=subjectOid]').fill('testoid');
  await grant.locator('[name=start]').fill('2020-01-01T00:00');
  await grant.locator('[name=end]').fill('2099-01-01T00:00');
  page.once('dialog', dialog => dialog.accept());
  await grant.locator('button').click();
  const assigned = root.locator('[data-am-related] tbody tr').filter({hasText: 'testoid'});
  await assigned.waitFor();
  assert.equal(await assigned.count(), 1);
  await root.getByText('권한 연결 변경을 확인했습니다.', {exact: true}).waitFor();
  page.once('dialog', dialog => dialog.accept());
  await assigned.locator('[data-am-revoke]').click();
  await assigned.waitFor({state: 'detached'});
  await root.getByText('권한 연결 변경을 확인했습니다.', {exact: true}).waitFor();
  evidence.amRoleSubject = { grant: true, revoke: true, restored: true };
  await root.locator('[data-am-grid] tbody tr[data-oid="roleoid0001"]').click();
  await grant.waitFor();
  await grant.locator('[name=subjectOid]').fill('testoid');
  await grant.locator('[name=start]').fill('2020-01-01T00:00');
  await grant.locator('[name=end]').fill('2099-01-01T00:00');
  page.once('dialog', dialog => dialog.accept());
  await grant.locator('button').click();
  await assigned.waitFor();
  const otherContext = await page.context().browser().newContext();
  try {
    const first = await otherContext.newPage();
    await first.goto(baseUrl + '/adm');
    const login = first.locator('#signin-form');
    await login.locator('input[type=text]').fill(process.env.NOWJS_AM_TEST_LOGIN);
    await login.locator('input[type=password]').fill(process.env.NOWJS_AM_TEST_PASSWORD);
    await login.locator('[type=submit]').first().click();
    await first.waitForURL(url => url.pathname.replace(/\/$/, '') === contextPath + '/adm');
    const second = await otherContext.newPage();
    for (const tab of [first, second]) {
      await tab.goto(baseUrl + '/adm/am-role?nowJsApp=true');
      await tab.locator('#nowjs-department-users [data-am-grid] tbody tr[data-oid]').first().waitFor();
    }
    page.once('dialog', dialog => dialog.accept());
    await assigned.locator('[data-am-revoke]').click();
    await assigned.waitFor({state:'detached'});
    for (const tab of [first, second]) {
      await tab.bringToFront();
      await tab.evaluate(() => window.dispatchEvent(new Event('focus')));
      await tab.locator('#nowjs-department-users[data-nowjs-session]').waitFor();
      assert.equal(await tab.locator('#nowjs-department-users [data-am-grid]').count(), 0);
    }
    const session = await first.request.get(baseUrl + '/adm/api/session?page=am-role');
    assert.equal(session.status(), 200);
    const proof = await session.json();
    const query = await first.request.post(baseUrl + '/graphql', {headers: {[proof.csrfHeader]: proof.csrfToken}, data: {query:'query { amRole { list { oid } } }'}});
    const body = await query.json();
    assert.ok(body.errors?.some(error => error.extensions?.errorId === "ACCESS_DENIED"));
    assert.ok(body.data?.amRole?.list == null);
    const mutation = await first.request.post(baseUrl + '/graphql', {headers: {[proof.csrfHeader]: proof.csrfToken}, data: {query:'mutation { amRoleSubject { remove(oid: "e2eAdmin") { oid } } }'}});
    const rejected = await mutation.json();
    assert.ok(rejected.errors?.some(error => error.extensions?.errorId === "ACCESS_DENIED"));
    assert.ok(rejected.data?.amRoleSubject?.remove == null);
    const legacy = await first.request.get(baseUrl + '/adm/am-role');
    const a2ui = await first.request.get(baseUrl + '/adm/am-role?ui=a2ui');
    const menu = await otherContext.newPage();
    await menu.goto(baseUrl + '/adm');
    await menu.waitForLoadState('networkidle');
    const menuEntry = await menu.locator('a[href$="/adm/am-role"]').count();
    evidence.amAccessComparison = {legacyStatus: legacy.status(), a2uiStatus: a2ui.status(), menuEntry, sessionProofStatus: session.status(), graphReadDenied: true, graphWriteDenied: true};
    await menu.close();
    assert.equal(await root.locator('[data-am-related] tbody tr[data-oid="e2eAdmin"]').count(), 1);
    await grant.locator('[name=subjectOid]').fill('testoid');
    await grant.locator('[name=start]').fill('2020-01-01T00:00');
    await grant.locator('[name=end]').fill('2099-01-01T00:00');
    page.once('dialog', dialog => dialog.accept());
    await grant.locator('button').click();
    await assigned.waitFor();
    for (const tab of [first, second]) {
      await tab.goto(baseUrl + '/adm/am-role?nowJsApp=true');
      await tab.locator('#nowjs-department-users [data-am-grid] tbody tr[data-oid]').first().waitFor();
    }
    page.once('dialog', dialog => dialog.accept());
    await assigned.locator('[data-am-revoke]').click();
    await assigned.waitFor({state:'detached'});
    evidence.amRevocation = { tabsCleared: 2, apiReadDenied: true, apiWriteDenied: true, menuProofStatus: session.status(), restoredAfterGrant: 2, fixtureRestored: true };
  } finally {
    await otherContext.close();
  }
  evidence.am = checks;
  await checkManagementAccessibility(page, evidence, 'am-role', '[data-am-grid]', '역할 관리', 'Roles');
}

async function checkManagementAccessibility(page, evidence, route, gridSelector, koTitle, enTitle) {
  const root = page.locator('#nowjs-department-users');
  const size = page.viewportSize();
  await page.setViewportSize({width:390,height:844});
  try {
    await page.goto(baseUrl + '/adm/' + route + '?nowJsApp=true');
    const row = root.locator(gridSelector + ' tbody tr[data-oid]').first();
    await row.waitFor();
    await page.locator('.lang-btn[data-lang="en"]').evaluate(button => button.click());
    await root.getByRole('heading', {name:enTitle,exact:true}).waitFor();
    await page.locator('.lang-btn[data-lang="ko"]').evaluate(button => button.click());
    await root.getByRole('heading', {name:koTitle,exact:true}).waitFor();
    await row.focus();
    assert.equal(await row.evaluate(node => node === document.activeElement), true);
    await page.keyboard.press('Enter');
    const detail = root.locator('[data-management-detail], [data-am-details]');
    await detail.waitFor({state:'visible'});
    assert.equal(await row.evaluate(node => node === document.activeElement), true);
    const bounds = await root.evaluate(node => ({width:innerWidth, root:node.getBoundingClientRect().width, page:document.documentElement.scrollWidth}));
    assert.ok(bounds.root <= bounds.width + 1, JSON.stringify(bounds));
    assert.ok(bounds.page <= bounds.width + 1, JSON.stringify(bounds));
    await page.keyboard.press('Space');
    await detail.waitFor({state:'hidden'});
    await page.goto(baseUrl + '/adm/' + route + '?nowJsApp=true');
    await row.waitFor();
    await detail.waitFor({state:'hidden'});
    (evidence.managementAccessibility ??= []).push({route,viewport:390,keyboard:true,focus:true,ko:true,en:true,reentry:true});
  } finally {
    if (size) await page.setViewportSize(size);
  }
}

async function checkLegacyCompanyAndCt(page, evidence) {
  const legacyContext = await page.context().browser().newContext({storageState:await page.context().storageState()});
  const legacy = await legacyContext.newPage();
  const entries = await page.evaluate(() => Object.entries(sessionStorage));
  await legacy.addInitScript(values => {for (const [key,value] of values) sessionStorage.setItem(key,value);}, entries);
  legacy.on('pageerror', error => console.error('legacy page error',error.message));
  try {
    const bundle = '/mustache.min.js';
    const loaded = legacy.waitForResponse(response => response.url().includes(bundle));
    const companyQuery = legacy.waitForResponse(response => response.url().endsWith('/graphql') && response.request().postDataJSON()?.operationName === 'getCorpCompany');
    assert.equal((await legacy.goto(baseUrl + '/adm/corp-company-view?ui=classic')).status(),200);
    const asset = await loaded;
    assert.equal(asset.status(),200);
    await legacy.locator('#item-view-CorpCompany-cont-wrap').waitFor();
    await legacy.waitForFunction(() => typeof window.Mustache?.render === 'function');
    const rendered = await legacy.evaluate(() => window.nowJS.ui.cmhtmlUiTpl.getResultHtmlWithString('<span>{{name}}</span>', {name:'나우원 <회사>'}));
    assert.equal(rendered,'<span>나우원 &lt;회사&gt;</span>');
    const companyResult = await (await companyQuery).json();
    assert.equal(companyResult.data.corpCompany.item.oid,'corpcompany0001');
    assert.equal(companyResult.data.corpCompany.item.compName,'회사 A');
    const companyWrap = legacy.locator('#item-view-CorpCompany-cont-wrap');
    await legacy.waitForFunction(() => {
      const wrap = document.querySelector('#item-view-CorpCompany-cont-wrap');
      return wrap && (wrap.textContent.includes('회사 A') || [...wrap.querySelectorAll('input')].some(input => input.value === '회사 A'));
    });
    assert.ok((await companyWrap.textContent()).includes('회사 A') || await companyWrap.locator('input').evaluateAll(inputs => inputs.some(input => input.value === '회사 A')));
    const direct = legacy.waitForResponse(response => response.url().includes('/base/pagejs/ct/admin.ct.client.js'));
    assert.equal((await legacy.goto(baseUrl + '/adm/ct-client?ui=classic')).status(),200);
    assert.equal((await direct).status(),200);
    await legacy.locator('#grid-CtClient-cont-wrap').waitFor({state:'attached'});
    await legacy.goto(baseUrl + '/adm');
    const menu = legacy.locator('a.page-push-link[href$="/adm/ct-client"]').first();
    await menu.waitFor({state:'attached'});
    const posted = legacy.waitForResponse(response => new URL(response.url()).pathname === contextPath + '/adm/ct-client' && response.request().method() === 'POST');
    const script = legacy.waitForResponse(response => response.url().includes('/base/pagejs/ct/admin.ct.client.js'));
    await menu.evaluate(link => {
      link.search = '?ui=classic';
      link.click();
    });
    const fragment = await posted;
    assert.equal(fragment.status(),200);
    assert.match(await fragment.text(), /data-pagejs="[^"]*admin\.ct\.client\.js/);
    assert.ok([200,304].includes((await script).status()));
    await legacy.locator('#grid-CtClient-cont-wrap').waitFor({state:'attached'});
    const proof = await (await legacy.request.get(baseUrl+'/adm/api/session')).json();
    const individual = [];
    for (const [route,scriptName] of [['ct-clienturi','admin.ct.clienturi.js'],['ct-clientuser','admin.ct.clientuser.js'],['ct-client-uri','admin.ct.clienturi.js'],['ct-client-user','admin.ct.clientuser.js']]) {
      const menuEntries = await legacy.locator('a.page-push-link[href$="/adm/'+route+'"]').count();
      assert.equal(menuEntries,0);
      const get = await legacy.request.get(baseUrl+'/adm/'+route);
      const post = await legacy.request.post(baseUrl+'/adm/'+route,{headers:{[proof.csrfHeader]:proof.csrfToken,'X-Requested-With':'XMLHttpRequest'}});
      assert.ok(!(await get.text()).includes(scriptName));
      assert.ok(!(await post.text()).includes(scriptName));
      individual.push({route,menuEntries,getStatus:get.status(),postStatus:post.status(),scriptLoaded:false});
    }
    evidence.legacyCompanyAndCt = {companyRendered:true,escapedTemplate:true,bundleStatus:200,ctGet:true,ctMenuPost:true,ctLoader:true,individual};
  } finally {
    await legacyContext.close();
  }
}

async function checkM8Company(page, evidence) {
  const root = page.locator('#nowjs-department-users');
  const checks = [];
  for (const route of ['corp-company','corp-company-view','corp-group','corp-schema','ct-client','login-config','login-user-info','login-history','login-inuser','login-alk']) {
    const proof = page.waitForResponse(response => response.url().includes('/adm/api/session') && new URL(response.url()).searchParams.get('page') === route);
    const query = page.waitForResponse(response => response.url().endsWith('/graphql') && response.request().postDataJSON()?.query?.startsWith(route === 'corp-company-view' ? 'query NowJsManagementDetail' : 'query NowJsManagementList'));
    assert.equal((await page.goto(baseUrl + '/adm/' + route + '?nowJsApp=true')).status(), 200);
    assert.equal((await proof).status(), 200);
    const response = await query; const body = await response.json();
    assert.ok(!body.errors, route + ': ' + JSON.stringify(body.errors));
    assert.ok(!/clientSecret|password|sessionId|loginParam|bwsEncValue|configValue/i.test(response.request().postDataJSON().query));
    const result = Object.values(body.data)[0];
    if (route === 'corp-company-view') {assert.equal(result.get.oid,'corpcompany0001');await root.locator('[data-management-detail]').waitFor({state:'visible'});checks.push({route,total:1});continue;}
    if (result.listWithPage.list.length) { await root.locator('[data-management-grid] tbody tr[data-oid]').first().click(); await root.locator('[data-management-detail]').waitFor({state:'visible'}); }
    if (['ct-client','corp-schema','login-user-info','login-history','login-inuser','login-alk'].includes(route)) assert.ok(result.listWithPage.list.every(row => row.compOid === 'corpcompany0001'));
    checks.push({route,total:result.listWithPage.totalCount});
  }
  await page.goto(baseUrl + '/adm/ct-client?nowJsApp=true');
  await root.locator('[data-management-grid] tbody tr[data-oid="client0001"]').click();
  const edit = root.locator('[data-management-edit]'); await edit.waitFor();
  await edit.locator('select').selectOption('clientName');const original=await edit.locator('input').inputValue();
  await edit.locator('input').fill('M8 client isolated');page.once('dialog',dialog=>dialog.accept());await edit.locator('button').click();await root.getByText('변경 확인 완료',{exact:true}).waitFor();
  await edit.locator('input').fill(original);page.once('dialog',dialog=>dialog.accept());await edit.locator('button').click();await root.locator('[data-management-detail] dd').filter({hasText:original}).waitFor();
  const linked = [];
  for (const [index,value] of [[0,'https://example.invalid/m8-redirect'],[1,'testoid']]) {
    const form=root.locator('[data-management-link="'+index+'"]');
    await form.waitFor();
    if(index===0)await form.locator('[name=uriType]').fill('M8_REDIRECT');
    await form.locator('[name=value]').fill(value);
    page.once('dialog',dialog=>dialog.accept());await form.locator('button').click();
    const row=root.locator('[data-management-related] tbody tr').filter({hasText:value});await row.waitFor();
    assert.equal(await row.count(),1);await root.getByText('변경 확인 완료',{exact:true}).waitFor();
    page.once('dialog',dialog=>dialog.accept());await row.locator('[data-management-unlink]').click();await row.waitFor({state:'detached'});
    await root.getByText('변경 확인 완료',{exact:true}).waitFor();linked.push({index,restored:true});
  }
  evidence.companyManagement={checks,clientNameRestored:true,linked};
  await checkManagementAccessibility(page, evidence, 'ct-client', '[data-management-grid]', '클라이언트', 'Clients');
  await checkLegacyCompanyAndCt(page, evidence);
}

async function checkM8Share(page,evidence) {
  const root=page.locator('#nowjs-department-users');const checks=[];
  for(const route of ['share-code','share-group','share-config','share-ipfilter','share-history','share-dbcache','share-solidcache','share-serverkey','share-authcode']){
    const query=page.waitForResponse(response=>response.url().endsWith('/graphql')&&response.request().postDataJSON()?.query?.startsWith(route==='share-authcode'?'query NowJsManagementCount':'query NowJsManagementList'));
    assert.equal((await page.goto(baseUrl+'/adm/'+route+'?nowJsApp=true')).status(),200);
    const response=await query;const body=await response.json();assert.ok(!body.errors,route+': '+JSON.stringify(body.errors));
    assert.ok(!/privateKey|cacheValue|sessionId|histBefore|histAfter|queryString|customInfo|configValue/i.test(response.request().postDataJSON().query));
    const result=Object.values(body.data)[0];
    if(route==='share-authcode'){assert.ok(Number(result.count)>=0);checks.push({route,total:Number(result.count),aggregate:true});continue;}
    if(result.listWithPage.list.length){await root.locator('[data-management-grid] tbody tr[data-oid]').first().click(); await root.locator('[data-management-detail]').waitFor({state:'visible'});}
    checks.push({route,total:result.listWithPage.totalCount});
  }
  const changes=[];
  for(const [route,oid,field,value,search] of [['share-code','joboid05','codeName','M8 code title','품질관리'],['share-config','config0006','configValue','12345','최대 용량'],['share-ipfilter','e2eM8Ip','ipTitle','M8 IP metadata','']]){
    await page.goto(baseUrl+'/adm/'+route+'?nowJsApp=true');
    if(search){await root.locator('[data-management-search] input').fill(search);await root.locator('[data-management-search] button').click();}
    await root.locator('[data-management-grid] tbody tr[data-oid="'+oid+'"]').click();const edit=root.locator('[data-management-edit]');await edit.waitFor();await edit.locator('select').selectOption(field);const original=await edit.locator('input').inputValue();
    await edit.locator('input').fill(value);page.once('dialog',d=>d.accept());await edit.locator('button').click();await root.getByText('변경 확인 완료',{exact:true}).waitFor();
    await edit.locator('input').fill(original);page.once('dialog',d=>d.accept());await edit.locator('button').click();await root.getByText('변경 확인 완료',{exact:true}).waitFor();
    changes.push({route,field,restored:true});
  }
  evidence.shareManagement={checks,changes};
  await checkManagementAccessibility(page, evidence, 'share-code', '[data-management-grid]', '공통 코드', 'Common codes');
}

async function checkM8Cms(page,evidence) {
  const root=page.locator('#nowjs-department-users');const checks=[];
  for(const route of ['cms-content','cms-board','cms-content-board','cms-content-media-ref','cms-content-pub-event','cms-content-review','cms-content-revision','cms-preview-token','cms-content-taxon','cms-route','cms-taxon','cms-webhook','cms-webhook-event']){
    const query=page.waitForResponse(response=>response.url().endsWith('/graphql')&&response.request().postDataJSON()?.query?.startsWith('query NowJsManagementList'));
    assert.equal((await page.goto(baseUrl+'/adm/'+route+'?nowJsApp=true')).status(),200);
    const response=await query;const body=await response.json();assert.ok(!body.errors,route+': '+JSON.stringify(body.errors));
    assert.ok(!/tokenHash|webhookSecret|payload|responseBody|cntBody/i.test(response.request().postDataJSON().query));
    const result=Object.values(body.data)[0].listWithPage;if(result.list.length){await root.locator('[data-management-grid] tbody tr[data-oid]').first().click();await root.locator('[data-management-detail]').waitFor({state:'visible'});}checks.push({route,total:result.totalCount});
  }
  await page.goto(baseUrl+'/adm/cms-content?nowJsApp=true');await root.locator('[data-management-grid] tbody tr[data-oid="e2eNotice"]').click();const actions=root.locator('[data-management-cms-action]');await actions.waitFor();
  assert.ok(await root.locator('[data-management-detail] dd').filter({hasText:'e2eLive'}).count());
  assert.ok(await root.locator('[data-management-detail] dd').filter({hasText:'e2eDraft'}).count());
  await actions.locator('[name=action]').selectOption('restore');await actions.locator('[name=revision]').selectOption('e2ePrevious');page.once('dialog',d=>d.accept());await actions.locator('button').click();await root.getByText('변경 확인 완료',{exact:true}).waitFor();
  assert.ok(await root.locator('[data-management-detail] dd').filter({hasText:'e2eLive'}).count());
  await actions.locator('[name=action]').selectOption('preview');await actions.locator('[name=locale]').fill('ko');await actions.locator('[name=path]').fill('/e2e/notice');page.once('dialog',d=>d.accept());await actions.locator('button').click();await root.locator('[data-cms-preview-token]').waitFor();assert.ok((await root.locator('[data-cms-preview-token]').textContent()).length>10);
  const proof=await (await page.request.get(baseUrl+'/adm/api/session?page=cms-content')).json();
  const resolve=await page.request.post(baseUrl+'/graphql',{headers:{[proof.csrfHeader]:proof.csrfToken},data:{query:'query {cmsRoute{resolve(locale:"ko",path:"/e2e/notice"){content{oid liveRevOid cntBody}}}}'}});
  const live=(await resolve.json()).data.cmsRoute.resolve.content;assert.equal(live.liveRevOid,'e2eLive');assert.match(live.cntBody,/공개 본문/);assert.doesNotMatch(live.cntBody,/이전 본문/);
  await page.goto(baseUrl+'/adm/cms-preview-token?nowJsApp=true');await root.locator('[data-management-grid] tbody tr[data-oid]').first().click();await actions.waitFor();await actions.locator('[name=action]').selectOption('revoke');page.once('dialog',d=>d.accept());await actions.locator('button').click();await root.getByText('변경 확인 완료',{exact:true}).waitFor();
  await page.goto(baseUrl+'/adm/cms-content?nowJsApp=true');await root.locator('[data-management-grid] tbody tr[data-oid="e2eReview"]').click();await actions.waitFor();await actions.locator('[name=action]').selectOption('schedule');page.once('dialog',d=>d.accept());await actions.locator('button').click();await root.getByText('변경 확인 완료',{exact:true}).waitFor();
  await page.goto(baseUrl+'/adm/cms-content-pub-event?nowJsApp=true');await root.locator('[data-management-grid] tbody tr[data-oid]').first().click();await actions.waitFor();await actions.locator('[name=action]').selectOption('publishNow');page.once('dialog',d=>d.accept());await actions.locator('button').click();await root.getByText('변경 확인 완료',{exact:true}).waitFor();
  assert.equal(await root.locator('[data-management-detail] dd').filter({hasText:'PUBLISHED'}).count(),1);
  await page.goto(baseUrl+'/adm/cms-content?nowJsApp=true');await root.locator('[data-management-grid] tbody tr[data-oid="e2eNotice"]').click();await actions.waitFor();await actions.locator('[name=action]').selectOption('submitReview');page.once('dialog',d=>d.accept());await actions.locator('button').click();await root.getByText('변경 확인 완료',{exact:true}).waitFor();
  const regularContext = await page.context().browser().newContext();
  try {
    const regular = await regularContext.newPage();
    await regular.goto(baseUrl+'/adm');
    const login = regular.locator('#signin-form');
    await login.locator('input[type=text]').fill(process.env.NOWJS_CMS_REGULAR_LOGIN);
    await login.locator('input[type=password]').fill(process.env.NOWJS_CMS_REGULAR_PASSWORD);
    await login.locator('[type=submit]').first().click();
    await regular.waitForURL(url => url.pathname.replace(/\/$/, '') === contextPath+'/adm');
    const proofResponse = await regular.request.get(baseUrl+'/adm/api/session?page=cms-content');
    assert.ok([200,403].includes(proofResponse.status()));
    const genericProof = await regular.request.get(baseUrl+'/adm/api/session');
    assert.equal(genericProof.status(),200);
    const regularProof = await genericProof.json();
    const denied = await regular.request.post(baseUrl+'/graphql', {headers:{[regularProof.csrfHeader]:regularProof.csrfToken}, data:{query:'query { cmsContent { get(oid:"e2eNotice") { oid draftRevOid cntBody } } cmsContentRevision { get(oid:"e2ePrevious") { oid cntBody } } }'}});
    const deniedBody = await denied.json();
    assert.ok(deniedBody.errors?.some(error => error.extensions?.errorId === 'ACCESS_DENIED'));
    assert.ok(deniedBody.data?.cmsContent?.get == null);
    assert.ok(deniedBody.data?.cmsContentRevision?.get == null);
    assert.doesNotMatch(JSON.stringify(deniedBody), /이전 본문|비공개 본문/);
    const selected = await regular.goto(baseUrl+'/adm/cms-content?nowJsApp=true');
    await regular.waitForLoadState('networkidle');
    assert.equal(await regular.locator('#nowjs-department-users [data-management-grid] tbody tr[data-oid="e2eNotice"]').count(),0);
    evidence.cmsRegularAccess={proofStatus:proofResponse.status(),selectedStatus:selected.status(),contentDenied:true,revisionDenied:true,privateRows:0};
  } finally {
    await regularContext.close();
  }
  const reviewerContext=await page.context().browser().newContext();
  try{
    const reviewer=await reviewerContext.newPage();await reviewer.goto(baseUrl+'/adm');const login=reviewer.locator('#signin-form');await login.locator('input[type=text]').fill(process.env.NOWJS_AM_TEST_LOGIN);await login.locator('input[type=password]').fill(process.env.NOWJS_AM_TEST_PASSWORD);await login.locator('[type=submit]').first().click();await reviewer.waitForURL(url=>url.pathname.replace(/\/$/,'')===contextPath+'/adm');
    const reviewerProof = await (await reviewer.request.get(baseUrl+'/adm/api/session?page=cms-content')).json();
    const reviewerRead = await reviewer.request.post(baseUrl+'/graphql',{headers:{[reviewerProof.csrfHeader]:reviewerProof.csrfToken},data:{query:'query { cmsContent { get(oid:"e2eNotice") { oid draftRevOid } } cmsContentRevision { get(oid:"e2ePrevious") { oid cntBody } } }'}});
    const reviewerBody = await reviewerRead.json();
    assert.ok(!reviewerBody.errors, JSON.stringify(reviewerBody.errors));
    assert.equal(reviewerBody.data.cmsContent.get.oid,'e2eNotice');
    assert.equal(reviewerBody.data.cmsContentRevision.get.oid,'e2ePrevious');
    assert.match(reviewerBody.data.cmsContentRevision.get.cntBody,/이전 본문/);
    evidence.cmsReviewerRead = {content:true,priorRevision:true};
    await reviewer.goto(baseUrl+'/adm/cms-content?nowJsApp=true');const reviewerRoot=reviewer.locator('#nowjs-department-users');await reviewerRoot.locator('[data-management-grid] tbody tr[data-oid="e2eNotice"]').click();const reviewerActions=reviewerRoot.locator('[data-management-cms-action]');await reviewerActions.waitFor();await reviewerActions.locator('[name=action]').selectOption('approveReview');await reviewerActions.locator('[name=feedback]').fill('M8 isolated review');reviewer.once('dialog',d=>d.accept());await reviewerActions.locator('button').click();await reviewerRoot.getByText('변경 확인 완료',{exact:true}).waitFor();
    const publicResolve=await page.request.post(baseUrl+'/graphql',{headers:{[proof.csrfHeader]:proof.csrfToken},data:{query:'query {cmsRoute{resolve(locale:"ko",path:"/e2e/notice"){content{oid cntBody}}}}'}});const restored=(await publicResolve.json()).data.cmsRoute.resolve.content;assert.match(restored.cntBody,/이전 본문/);
  }finally{await reviewerContext.close();}
  evidence.cmsManagement={checks,priorRevisionRestoredAsDraft:true,liveRevisionUnchanged:true,previewIssuedAndRevoked:true,publicationScheduledAndPublished:true,separateReviewerApproved:true,restoredRevisionPublished:true};
  await checkManagementAccessibility(page, evidence, 'cms-content', '[data-management-grid]', '콘텐츠', 'Content');
}

async function checkAdminStyles(page, evidence) {
  await page.waitForFunction(() => window.nowJS?.cmIndexDb?.isInit);
  evidence.indexedDB = await page.evaluate(async () => {
    const store = window.nowJS.cmIndexDb;
    const key = "nowjs-test-" + crypto.randomUUID();
    const read = () => new Promise((resolve, reject) => store.get(key, resolve, reject));
    await new Promise((resolve, reject) => store.put(key, "ok", resolve, reject));
    const saved = await read();
    await new Promise((resolve, reject) => store.remove(key, resolve, reject));
    return { saved, removed: (await read()) === undefined, stores: Array.from(store.db.objectStoreNames) };
  });
  assert.equal(evidence.indexedDB.saved, "ok");
  assert.equal(evidence.indexedDB.removed, true);
  const styles = await page.evaluate(async () => {
    const sheets = Array.from(document.styleSheets).filter(sheet => sheet.href);
    const names = sheets.map(sheet => new URL(sheet.href).pathname.split("/").pop());
    const fontLoads = await Promise.all([
      document.fonts.load('900 16px "Font Awesome 7 Free"'),
      document.fonts.load('16px "bootstrap-icons"'),
    ]);
    const vendor = sheets.find(sheet => sheet.href.includes("/vendor.min.css"));
    const common = sheets.find(sheet => sheet.href.includes("/nowjs.min.css"));
    const selectors = sheet => Array.from(sheet.cssRules, rule => rule.selectorText || "").join(" ");
    const vendorRules = selectors(vendor);
    const layoutRules = selectors(sheets.find(sheet => sheet.href.includes("/adminlte.min.css")));
    const commonRules = selectors(common);
    return {
      names,
      fonts: fontLoads.every(faces => faces.length > 0),
      layout: typeof window.adminlte?.PushMenu === "function" && layoutRules.includes(".app-sidebar")
        && layoutRules.includes(".btn-primary") && !vendorRules.includes(".btn-primary"),
      vendor: [".uppy-Dashboard", ".tabulator", ".flatpickr-calendar", ".tagify", ".dt-container", ".wb-row"]
        .every(selector => vendorRules.includes(selector)),
      common: [".spinner-style", ".autoComplete_wrapper", ".cmtree"]
        .every(selector => commonRules.includes(selector) && !vendorRules.includes(selector)),
      bootstrap: window.bootstrap.Modal === window.jQuery.fn.modal.Constructor,
      splitRemoved: !('Split' in window) && !commonRules.includes(".split-container"),
    };
  });
  evidence.styles = styles;
  assert.deepEqual(styles.names, ["vendor.min.css", "adminlte.min.css", "nowjs.min.css", "site.custom.css", "a2ui-admin.min.css"]);
  for (const [name, value] of Object.entries(styles)) assert.ok(value, name);
}

async function checkAdminVite(page, evidence) {
  evidence.adminPages = [];
  for (const [route, selector] of [
    ["share-code", "#grid-ShareCode-cont-wrap tbody tr"],
    ["hr-user", "#grid-HrUser-cont-wrap tbody tr .row-edit-btn"],
    ["hr-dept", "#tree-HrGroup-cont-wrap .tree-node-edit-btn"],
  ]) {
    const response = await page.goto(baseUrl + "/adm/" + route + "?ui=classic");
    assert.equal(response.status(), 200);
    await page.locator(selector).first().waitFor({ state: "attached" });
    await page.waitForLoadState("networkidle");
    assert.equal(await page.locator("script[data-runtime-pagejs]").count(), 0);
    const chunk = new RegExp("/dist/vite/assets/a2ui-page-" + route + "-[\\w-]+\\.js$");
    assert.ok(evidence.pageScripts.some(({ path }) => chunk.test(path)), route);
    if (route === "hr-user") {
      await page.locator("#grid-HrUser-cont-wrap .row-add-btn:visible").first().click();
      const form = page.locator("#grid-HrUser-cont-wrap .item-input-form:visible").first();
      await form.waitFor();
      assert.ok(await form.locator("input").count() > 0);
      evidence.hrUserAddForm = true;
    }
    evidence.adminPages.push(route);
  }
}

// 현재 관리자 번들은 화면별 JS 대신 공통 진입점과 화면 등록부를 사용한다.
async function checkPackagedAdmin(page, evidence) {
  const {checkDepartmentUsers} = require("./support.cjs");
  const dist = contextPath + "/webjars/nowjs/2.0.0/dist/vite/";
  await page.locator("[data-surface=index]").waitFor();
  evidence.variant = variant;
  evidence.contextPath = contextPath;
  evidence.assetHashes = {};
  for (const [element, attr, name] of [
    ["script[type=module]", "src", "nowjs.min.js"],
    ["link[rel=stylesheet]", "href", "nowjs.min.css"],
  ]) {
    const asset = dist + name;
    assert.equal(await page.locator(`${element}[${attr}^="${asset}"]`).count(), 1);
    evidence.assetHashes[asset] = await hashAsset(page, asset);
  }
  evidence.styles = await page.evaluate(async () => {
    await document.fonts.ready;
    return {
      loaded: document.fonts.status === "loaded",
      styled: [...document.styleSheets].some(sheet => sheet.href?.includes("/nowjs.min.css") && sheet.cssRules.length > 0),
      fits: document.body.scrollWidth <= innerWidth,
    };
  });
  for (const [name, ok] of Object.entries(evidence.styles)) assert.ok(ok, name);
  const menu = page.locator('aside nav a[href$="/adm/hr-dept-user"]');
  evidence.menu = await page.evaluate(() => ({
    allowed: [...document.querySelectorAll('#allowed a[href$="/adm/hr-dept-user"]')].map(a => a.pathname),
    admin: document.querySelector('.now-a2ui').dataset.admin,
    links: document.querySelectorAll('aside nav a').length,
  }));
  assert.equal(await menu.count(), 1);
  if (!await menu.isVisible()) await menu.locator("..").locator("summary").click();
  const arrival = page.waitForResponse(response => {
    const url = new URL(response.url());
    return response.request().method() === "POST" && url.origin === origin &&
      url.pathname === contextPath + "/adm/api/a2ui/pageinfo" &&
      url.searchParams.get("path") === "/adm/hr-dept-user";
  });
  await menu.click();
  assert.equal((await arrival).status(), 200);
  await checkDepartmentUsers(page);
  evidence.adminPages = ["hr-dept-user"];
  for (const [route, selector] of [
    ["hr-user", "[data-widget=Grid_HrUser] tbody tr[data-oid]"],
    ["hr-dept", "[data-widget=Tree_HrGroup] [data-oid=deptoid0002]"],
  ]) {
    const response = await page.goto(baseUrl + "/adm/" + route);
    assert.equal(response.status(), 200);
    await page.locator(selector).first().waitFor();
    if (route === "hr-user") {
      await page.locator("[data-widget=Grid_HrUser]").getByRole("button", {name: /등록|New/}).click();
      await page.getByRole("dialog").locator("input").first().waitFor({state: "attached"});
      evidence.hrUserAddForm = true;
    }
    evidence.adminPages.push(route);
  }
}

async function checkJar(page, evidence) {
  await page.goto(baseUrl + "/adm");
  const form = page.locator("#signin-form");
  await form.locator("input[type=text]").fill(process.env.A2UI_TEST_LOGIN);
  await form.locator("input[type=password]").fill(process.env.A2UI_TEST_PASSWORD);
  await form.locator("[type=submit]").first().click();
  await page.waitForURL((url) =>
    url.pathname.replace(/\/$/, "") === contextPath + "/adm",
  );
  await page.waitForLoadState("networkidle");
  if (contextPath) {
    // 로그인 페이지의 기존 브라우저 favicon 404를 앱 진입 전 기준선으로 보존한다.
    evidence.loginErrors = evidence.errors.slice();
    evidence.loginConsoleLocations = evidence.consoleLocations.slice();
    evidence.loginNetworkErrors = evidence.networkErrors.slice();
    evidence.loginFailedResources = evidence.failedResources.slice();
  }
  if (variant === "admin") return checkPackagedAdmin(page, evidence);
  if (loginBaseline) {
    assert.ok(contextPath && variant === "base");
    evidence.variant = variant;
    evidence.contextPath = contextPath;
    return;
  }
  if (variant === "base") {
    if (adminVite) {
      const dist = contextPath + "/webjars/nowjs/2.0.0/dist/vite/nowjs.min.";
      assert.equal(await page.locator(`script[type=module][src^="${dist}js"]`).count(), 1);
      assert.equal(await page.locator(`link[rel=stylesheet][href^="${dist}css"]`).count(), 1);
      assert.equal(await page.evaluate(() => typeof window.jQuery.fn.modal), "function");
      await page.locator('[data-upload-demo] .uppy-Dashboard').waitFor();
      await page.goto(baseUrl + "/adm?ui=classic");
      await page.waitForLoadState("networkidle");
      await checkAdminStyles(page, evidence);
      assert.equal(await page.locator('script[src*="/base/ui/cm/cm.ui.common.js"], script[src*="/dist/js/nowjs."]').count(), 0);
      assert.equal(await page.locator('script[src*="/webjars/jquery/"]').count(), 1);
      const dashboard = page.locator("[data-upload-demo]");
      await dashboard.locator('input[type="file"]').first().setInputFiles({
        name: "jar.txt", mimeType: "text/plain", buffer: Buffer.from("jar"),
      });
      await dashboard.locator(".uppy-Dashboard-Item-action--remove").first().click();
      await dashboard.locator(".uppy-Dashboard-Item").waitFor({ state: "detached" });
      evidence.uploadDashboard = true;
    }
    const menu = page.locator('a.page-push-link[href$="/adm/hr-dept-user"]').first();
    await menu.waitFor({ state: "attached" });
    const arrival = page.waitForResponse((response) => {
      const url = new URL(response.url());
      return response.request().method() === "POST" && (adminVite
        ? url.pathname === contextPath + "/adm/api/a2ui/pageinfo" && url.searchParams.get("path") === "/adm/hr-dept-user"
        : url.pathname === contextPath + "/adm/hr-dept-user");
    });
    await menu.evaluate((link) => link.click());
    const response = await arrival;
    assert.equal(response.status(), 200);
    if (adminVite) {
      await page.locator("#tree-simple-HrGroup-cont-wrap").getByText("연구소", { exact: true }).first().waitFor();
      assert.equal(await page.locator(".uppy-Dashboard").count(), 0);
    }
    await page.waitForLoadState("networkidle");
    assert.equal(await page.locator("#nowjs-department-users").count(), 0);
    evidence.menu = { method: "POST", status: 200 };
  }
  await page.goto(baseUrl + "/adm/hr-dept-user?ui=classic");
  await page.locator("#grid-HrGroupUser-cont-wrap").first().waitFor({ state: "attached" });
  assert.equal(await page.locator("#nowjs-department-users").count(), 0);
  if (variant === "base") evidence.legacyRead = await checkExistingRead(page, "legacy");
  if (adminVite && variant === "base") {
    await checkAdminVite(page, evidence);
    if (contextPath) return;
  }
  // 루트 경로 회귀와 Context Path 신규 앱 검사를 구분한다.
  // 기존 A2UI는 두 JAR의 비루트 검사에서 동일한 Grid 타임아웃/404를 보였다.
  if (!contextPath) {
    const a2ui = await page.goto(baseUrl + "/adm/hr-dept-user?ui=a2ui");
    assert.equal(a2ui.status(), 200);
    await page.locator("now-grid").first().waitFor();
    assert.equal(await page.locator("#nowjs-department-users").count(), 0);
  }

  evidence.variant = variant;
  evidence.contextPath = contextPath;
  evidence.legacyAssets = {};
  for (const name of ["base", "infos", "locales", "ui"]) {
    const asset = contextPath + "/webjars/nowjs/2.0.0/dist/js/nowjs." + name + ".min.js";
    evidence.legacyAssets[asset] = await hashAsset(page, asset);
  }
  if (variant === "base") {
    assert.equal(contextPath, "", "기본 복귀의 A2UI 회귀는 루트 경로에서 실행한다.");
    evidence.a2uiRead = await checkExistingRead(page, "a2ui");
    if (adminVite) {
      await page.waitForFunction(() => window.nowJS?.cmIndexDb?.isInit);
      const stores = await page.evaluate(() => Array.from(window.nowJS.cmIndexDb.db.objectStoreNames));
      assert.deepEqual(stores, evidence.indexedDB.stores);
    }
    return;
  }

  const assets = [];
  const gqlOperations = [];
  evidence.assets = assets;
  evidence.graphql = gqlOperations;
  evidence.visits = [];
  page.on("response", (response) => {
    const url = new URL(response.url());
    if (url.pathname.startsWith(assetPrefix) || response.status() >= 400) assets.push({ path: url.pathname, origin: url.origin, status: response.status() });
  });
  page.on("request", (request) => {
    if (!request.url().endsWith("/graphql") || !request.postData()) return;
    const body = request.postDataJSON();
    if (typeof body?.query === "string" && body.query.startsWith("query NowJs")) {
      gqlOperations.push(body.query.split("(")[0]);
    }
  });

  const query = variant === "app" ? "nowJsApp=true" : "nowJsSample=true";
  const sampleUrl = baseUrl + "/adm/hr-dept-user?" + query + (both ? "&nowJsSample=true" : "");
  for (let visit = 0; visit < 2; visit += 1) {
    const response = await page.goto(sampleUrl);
    const markup = (await response?.text()) ?? "";
    evidence.visits.push({
      path: new URL(page.url()).pathname,
      status: response?.status(),
      sampleMarkup: markup.includes('id="nowjs-department-users"'),
      sampleNodes: await page.locator("#nowjs-department-users").count(),
      statusText: await page.locator("#nowjs-department-users [role=status]").allTextContents(),
    });
    assert.ok(evidence.visits.at(-1).sampleMarkup, "표본 Thymeleaf 조각이 응답에 있어야 합니다.");
    assert.equal(evidence.visits.at(-1).sampleNodes, 1);
    const sample = page.locator("#nowjs-department-users");
    await search(sample);
    if (visit === 0) await sample.screenshot({ path: path.join(output, "jar-sample.png"), mask: [sample.locator("tbody td")] });
    await page.goto(baseUrl + "/adm/hr-dept-user");
  }
  const requested = assets.filter((asset) => asset.path.startsWith(assetPrefix));
  for (const suffix of ["js", "css"]) {
    assert.ok(requested.some(({ path }) => path.endsWith("." + suffix)));
  }
  assert.ok(requested.every((asset) => asset.status === 200 && asset.origin === origin));
  evidence.assetHashes = {};
  for (const resourcePath of new Set(requested.map(({ path }) => path))) {
    evidence.assetHashes[resourcePath] = await hashAsset(page, resourcePath);
  }
  assert.equal(gqlOperations.filter((name) => name === "query NowJsDepartments").length, 2);
  assert.equal(gqlOperations.filter((name) => name === "query NowJsDepartmentUsers").length, 4);
}

async function run() {
  await fs.mkdir(output, { recursive: true });
  const browser = await chromium.launch({ executablePath: process.env.CHROME_PATH, headless: true });
  const evidence = { mode, browser: browser.version(), errors: [], failedResources: [], consoleLocations: [], networkErrors: [], pageScripts: [] };
  try {
    const page = await browser.newPage({ colorScheme: "light", locale: "ko-KR" });
    page.setDefaultTimeout(12000);
    page.on("pageerror", (error) => evidence.errors.push(adminVite ? error.message.slice(0, 150) : "pageerror"));
    page.on("response", (response) => {
      const resourcePath = new URL(response.url()).pathname;
      if (response.status() >= 400) evidence.failedResources.push({ path: resourcePath, status: response.status() });
      if (variant === "admin" ? resourcePath.endsWith("/dist/vite/nowjs.min.js")
                    : adminVite ? /\/dist\/vite\/assets\/a2ui-page-[\w-]+\.js$/.test(resourcePath)
                    : resourcePath.endsWith("/base/pagejs/hr/admin.hr.dept.user.js")) {
        evidence.pageScripts.push({ path: resourcePath, status: response.status() });
      }
    });
    const client = await page.context().newCDPSession(page);
    await client.send("Network.enable");
    await client.send("Log.enable");
    client.on("Network.responseReceived", ({ response }) => {
      if (response.status >= 400) evidence.networkErrors.push({
        path: new URL(response.url).pathname, status: response.status,
      });
    });
    client.on("Log.entryAdded", ({ entry }) => {
      if (entry.level === "error" && entry.url) evidence.consoleLocations.push(new URL(entry.url).pathname);
    });
    page.on("console", (message) => {
      if (message.type() === "error") {
        evidence.errors.push(message.text().slice(0, 150));
        const url = message.location().url;
        if (url.startsWith("http")) evidence.consoleLocations.push(new URL(url).pathname);
      }
    });
    if (mode === "dev") {
      await page.goto(origin);
      await search(page);
      await page.locator("#nowjs-department-users").screenshot({ path: path.join(output, "dev-sample.png") });
    } else {
      await checkJar(page, evidence);
      if (variant === "app" && process.env.NOWJS_M8_GROUPS === "true") {
        await checkM8Groups(page, evidence);
        await checkM8HrManagement(page, evidence);
        if (process.env.NOWJS_M8_AM === "true") await checkM8Am(page, evidence);
        if (process.env.NOWJS_M8_COMPANY === "true") await checkM8Company(page, evidence);
        if (process.env.NOWJS_M8_SHARE === "true") await checkM8Share(page, evidence);
        if (process.env.NOWJS_M8_CMS === "true") await checkM8Cms(page, evidence);
      }
    }
    if (mode === "jar" && !loginBaseline) {
      assert.ok(evidence.pageScripts.length > 0);
      assert.ok(evidence.pageScripts.every(({ path, status }) =>
        path.startsWith(contextPath + "/webjars/") && [200, 304].includes(status),
      ));
      const hrScript = adminVite && variant !== "admin"
        ? evidence.pageScripts.find(({ path }) => /\/a2ui-page-hr-dept-user-[\w-]+\.js$/.test(path))
        : evidence.pageScripts[0];
      assert.ok(hrScript, "인사 소속 화면 모듈이 로드되어야 합니다.");
      evidence.hrPageScriptHash = await hashAsset(page, hrScript.path);
    }
    if (mode === "jar" && contextPath) {
      assert.ok(evidence.loginErrors.every((error) => error.includes("status of 404")));
      assert.ok(evidence.loginConsoleLocations.every((path) => path === "/favicon.ico"));
      assert.ok(evidence.loginNetworkErrors.every(({ path, status }) =>
        path === "/favicon.ico" && status === 404));
      assert.ok(evidence.loginErrors.length === 0 || evidence.loginNetworkErrors.length > 0);
      assert.deepEqual(evidence.loginFailedResources, []);
      assert.deepEqual(evidence.errors, evidence.loginErrors);
      assert.deepEqual(evidence.networkErrors, evidence.loginNetworkErrors);
      assert.deepEqual(evidence.failedResources, evidence.loginFailedResources);
    } else {
      assert.deepEqual(evidence.errors, []);
      assert.deepEqual(evidence.networkErrors, []);
      assert.deepEqual(evidence.failedResources, []);
    }
    evidence.result = "PASS";
  } catch (error) {
    evidence.result = "FAIL";
    evidence.failure = error.name;
    throw error;
  } finally {
    await fs.writeFile(path.join(output, mode + ".json"), JSON.stringify(evidence, null, 2) + "\n");
    await browser.close();
  }
}

run().catch((error) => {
  console.error(error.message);
  process.exitCode = 1;
});
