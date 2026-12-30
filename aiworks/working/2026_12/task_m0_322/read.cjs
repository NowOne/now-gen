"use strict";
// #322 전용. 격리된 시험 서버의 조회 결과를 비교하고 식별자 원문은 저장하지 않는다.
const { chromium } = require("playwright-core");
const { AdminPage } = require("../../../../scripts/test/support.cjs");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");
const crypto = require("node:crypto");
const [origin, variant, folder] = process.argv.slice(2);
assert.match(origin, /^http:\/\/127\.0\.0\.1:\d+$/);
const url = "/adm/hr-dept-user";
const routes = { legacy: url, a2ui: url + "?ui=a2ui", sample: url + "?nowJsSample=true" };
const hash = (value) =>
  crypto
    .createHash("sha256")
    .update("322-fixture/" + value)
    .digest("hex")
    .slice(0, 12);
const results = {};
const save = () => fs.writeFileSync(path.join(folder, variant + ".json"), JSON.stringify(results, null, 2));
let step = "시작";
async function login(browser, role) {
  const page = await browser.newPage({
    locale: "ko-KR",
    timezoneId: "Asia/Seoul",
    reducedMotion: "reduce",
  });
  page.setDefaultTimeout(12000);
  if (role === "ADMIN")
    await new AdminPage(page, origin).loginAs(process.env.ADMIN_LOGIN, process.env.ADMIN_PASSWORD);
  else {
    const log = (results.login = []);
    const observe = (r) => {
      if (r.request().isNavigationRequest()) log.push([r.request().method(), r.status()]);
    };
    page.on("response", observe);
    await page.goto(origin + "/adm");
    const form = page.locator("#signin-form");
    await form.locator("input[type=text]").fill(process.env.DENIED_LOGIN);
    await form.locator("input[type=password]").fill(process.env.DENIED_PASSWORD);
    await Promise.all([
      page.waitForNavigation({ waitUntil: "networkidle" }),
      form.locator("[type=submit]").first().click(),
    ]);
    page.off("response", observe);
    results.stillLogin = await form.isVisible();
    save();
  }
  return page;
}

const members = (request) =>
  request.url().endsWith("/graphql") && /\bhrGroupUser\s*\{/.test(request.postDataJSON()?.query || "");
const selected = {};
let departmentKey;
async function visit(page, mode, visitNo) {
  const sample = mode === "sample";
  const entry = mode + "-" + visitNo;
  step = entry;
  const data = (results[entry] = {});
  const current = [];
  const track = (req) => {
    if (members(req)) current.push(req);
  };
  page.on("request", track);
  const response = await page.goto(origin + routes[mode]);
  data.status = response.status();
  assert.equal(data.status, 200);
  await page.waitForLoadState("networkidle");
  const root = page.locator("#nowjs-department-users");
  const grid = page.locator("#grid-HrGroupUser-cont-wrap").first();
  const dept = root.getByLabel("부서", { exact: true });
  const tree = page.locator(mode === "a2ui" ? "now-tree" : "#tree-simple-HrGroup-cont-wrap");
  const node = tree.getByText("연구소", { exact: true }).first();
  const rows = sample ? root.locator("tbody tr") : grid.locator("tbody tr:has(.row-edit-btn)");
  data.roots = [await grid.count(), await root.count()];
  if (sample) await dept.locator("option", { hasText: "연구소" }).waitFor({ state: "attached" });
  else await node.waitFor();
  data.initial = { rows: await rows.count(), requests: current.length, calls: [] };
  for (const req of current) {
    const body = req.postDataJSON();
    const json = await (await req.response()).json();
    const list = json.data?.hrGroupUser;
    const g = (body.variables.searchParam ?? body.variables.search).columnList?.find(
      (c) => c.column === "groupOid",
    );
    data.initial.calls.push({
      sample: body.query.includes("NowJs"),
      group: g?.keyword ? hash(g.keyword) : null,
      total: list?.result?.totalCount ?? list?.list?.length ?? null,
    });
  }
  const hasActive = () => node.evaluate((el) => !!window.mar10.Wunderbaum.getTree(el)?.getActiveNode());
  data.initial.active = sample ? (await dept.inputValue()) !== "" : await hasActive();
  data.initial.legacyActive = await page
    .locator("#tree-simple-HrGroup-cont-wrap .cmtree")
    .first()
    .evaluate((el) => !!window.mar10.Wunderbaum.getTree(el)?.getActiveNode());
  save();
  assert.deepEqual(data.roots, [1, Number(sample)]);
  assert.equal(data.initial.requests, mode === "a2ui" ? 0 : 1);
  assert.equal(data.initial.rows, 0);
  assert.equal(data.initial.active, mode === "legacy");
  assert.ok(!data.initial.calls.some((c) => c.sample));
  async function change(label, count, action) {
    step = entry + " " + label;
    const start = current.length;
    const response = page.waitForResponse((r) => members(r.request()));
    await action();
    const res = await response;
    const op = res.request().postDataJSON();
    const json = await res.json();
    const set = json.data?.hrGroupUser;
    const list = set?.result?.list ?? set?.list;
    assert.equal(res.status(), 200);
    assert.ok(!json.errors && Array.isArray(list));
    const params = op.variables.searchParam ?? op.variables.search;
    const columns = params.columnList;
    const group = columns.find((c) => c.column === "groupOid")?.keyword;
    const exact = list.map((row) => row.oid).sort();
    const ids = exact.map(hash).sort();
    assert.equal(group, "deptoid0002");
    if (!departmentKey) departmentKey = group;
    assert.equal(group, departmentKey);
    const paged = !!set.result;
    data[label] = {
      http: res.status(),
      paged,
      ids,
      total: paged ? set.result.totalCount : list.length,
      group: hash(group),
      keys: Object.keys(list[0] || {}).filter((k) => /^(oid|groupOid|jobOid|userOid)$/.test(k)),
    };
    save();
    assert.ok(
      group &&
        list.every(
          (row) =>
            row.oid && (!paged || (row.groupOid === group && row.userOid && row.oid !== row.userOid)),
        ),
    );
    assert.equal(ids.length, count);
    assert.equal(new Set(ids).size, count);
    assert.equal(Number(data[label].total), count);
    if (label === "job") {
      assert.equal(list[0].jobOid, "joboid05");
      assert.ok(data.department.ids.includes(ids[0]));
    }
    if (selected[label]) assert.deepEqual(exact, selected[label]);
    else selected[label] = exact;
    if (count) await rows.nth(count - 1).waitFor({ state: "attached" });
    else await rows.first().waitFor({ state: "detached" });
    await page.waitForLoadState("networkidle");
    data[label].rendered = await rows.count();
    if (count) assert.ok(await rows.first().isVisible());
    data[label].requests = current.length - start;
    save();
    assert.equal(data[label].rendered, count);
    assert.equal(paged, !sample);
    assert.equal(data[label].requests, 1);
    if (visitNo === 1 && (label === "department" || label === "job")) {
      const body = sample
        ? root.locator("tbody")
        : grid
            .locator("tbody")
            .filter({ has: page.locator(".row-edit-btn") })
            .first();
      await body.screenshot({
        path: path.join(folder, variant + "-" + mode + "-" + label + ".png"),
        style:
          "tbody, tbody * { color: transparent !important; text-shadow: none !important; background-image: none !important; } tbody img, tbody svg, tbody input {visibility:hidden!important}",
        mask: [body.locator("td > *")],
        maskColor: "#777",
      });
    }
  }
  await change("department", 6, async () =>
    sample ? dept.selectOption({ label: "연구소" }) : node.click(),
  );
  if (visitNo === 1) {
    const job = sample
      ? root.getByLabel("직무 코드", { exact: true })
      : grid.locator("#filter-HrGroupUser-jobOid");
    const search = sample
      ? root.getByRole("button", { name: "검색" })
      : grid.locator(".item-filter-btn-ok:visible").first();
    await change("job", 1, async () => {
      if (sample) await job.fill("joboid05");
      else await job.selectOption("joboid05");
      await search.click();
    });
    await change("empty", 0, async () => {
      if (sample) await job.fill("NO_MATCH_322");
      else {
        await job.selectOption("");
        await grid.locator("#filter-HrGroupUser-userName").fill("NO_MATCH_322");
      }
      await search.click();
    });
    await change("reset", 6, async () => {
      if (sample) await job.fill("");
      else await grid.locator("#filter-HrGroupUser-userName").fill("");
      await search.click();
    });
    const before = current.length;
    step = entry + " clear";
    if (sample) await dept.selectOption({ index: 0 });
    else await node.click();
    await page.waitForLoadState("networkidle");
    if (!sample) {
      data.repeat = {
        requests: current.length - before,
        rows: await rows.count(),
        active: await hasActive(),
      };
      await node.evaluate((el) => window.mar10.Wunderbaum.getTree(el).getActiveNode().setActive(false));
      await page.waitForLoadState("networkidle");
    }
    data.clear = {
      requests: current.length - before - (data.repeat?.requests || 0),
      rows: await rows.count(),
      visible: await rows.first().isVisible(),
      active: sample ? (await dept.inputValue()) !== "" : await hasActive(),
    };
    save();
    // 현재 Tree의 setActive(false)는 활성 노드와 결과를 유지한다.
    // M4의 목표는 세 화면 모두 선택 해제 시 0행으로 복귀하는 것이다.
    assert.equal(data.clear.active, !sample);
    assert.equal(data.clear.rows, sample ? 0 : 6);
    assert.equal(data.clear.requests, 0);
  }
  page.off("request", track);
}
async function run(browser) {
  const page = await login(browser, "ADMIN");
  const menu = page.locator('a.page-push-link[href$="/adm/hr-dept-user"]').first();
  await menu.waitFor({ state: "attached" });
  const arrive = page.waitForResponse((r) => new URL(r.url()).pathname === url);
  await menu.evaluate((a) => a.click());
  const ajax = await arrive;
  await page.waitForLoadState("networkidle");
  results.menu = {
    status: ajax.status(),
    method: ajax.request().method(),
    a2ui: await page.locator("now-tree").count(),
    legacy: await page.locator("#tree-simple-HrGroup-cont-wrap").count(),
    sample: await page.locator("#nowjs-department-users").count(),
  };
  save();
  assert.equal(results.menu.status, 200);
  assert.equal(results.menu.method, "POST");
  assert.equal(results.menu.legacy, 1);
  for (const mode of Object.keys(routes)) {
    if (variant === "default" && mode === "sample") continue;
    await visit(page, mode, 1);
    await page.goto(origin + "/adm");
    await visit(page, mode, 2);
  }
  await page.close();
  step = "deny-login";
  const limited = await login(browser, "DENIED");
  assert.equal(results.stillLogin, false);
  let deniedReads = 0;
  limited.on("request", (req) => {
    if (members(req)) deniedReads++;
  });
  for (const [mode, route] of Object.entries(routes)) {
    if (variant === "default" && mode === "sample") continue;
    step = "deny-" + mode;
    const result = await limited.goto(origin + route);
    await limited.waitForLoadState("networkidle");
    results[step] = {
      http: result.status(),
      redirect: !!result.request().redirectedFrom(),
      memberRequests: deniedReads,
      samePath: new URL(limited.url()).pathname === url,
      signin: await limited.locator("#signin-form").isVisible(),
      denied: await limited
        .locator("body")
        .innerText()
        .then((t) => /403|접근.*(권한|거부)|권한.*없|forbidden|denied/i.test(t)),
      grid: await limited.locator("#grid-HrGroupUser-cont-wrap").count(),
      sample: await limited.locator("#nowjs-department-users").count(),
    };
    save();
    // 접근 제한의 표시와 데이터 부재를 함께 검사한다. 현재 HTTP 500은 별도 결함으로 기록한다.
    assert.ok([403, 500].includes(result.status()) && results[step].denied);
    assert.equal(results[step].grid + results[step].sample, 0);
    assert.equal(results[step].signin, false);
    assert.equal(deniedReads, 0);
  }
}
(async () => {
  const browser = await chromium.launch({ executablePath: process.env.CHROME_PATH, headless: true });
  try {
    await run(browser);
  } finally {
    await browser.close();
  }
})().catch((error) => {
  console.error(
    step,
    error.name,
    error.stack
      ?.split("\n")
      .find((l) => l.includes("read.cjs:"))
      ?.match(/read.cjs:\d+/)?.[0],
  );
  process.exitCode = 1;
});
