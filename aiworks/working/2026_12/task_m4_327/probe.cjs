"use strict";
const { chromium } = require("playwright-core");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const path = require("node:path");
const { createHash } = require("node:crypto");
const [base, variant, output] = process.argv.slice(2);
assert.match(base, /^http:\/\/127\.0\.0\.1:\d+(?:\/nowjs-check)?$/);
const operations = fs
  .readFileSync("now-ui/now-js/src/domains/hr/membership.graphql", "utf8")
  .trim()
  .split(/(?=query NowJs)/)
  .filter(Boolean);
const operation = (name) =>
  operations.find((value) => value.startsWith(`query ${name}(`));
const result = {};
const hash = (value) =>
  createHash("sha256")
    .update("322-fixture/" + value)
    .digest("hex")
    .slice(0, 12);
const ids = (list) => list.map((row) => hash(row.oid)).sort();
const known = [
  "02bd04507fe8",
  "04a6f035ea77",
  "0caad0d63cb0",
  "42b85c2886dc",
  "6f6b6999ed53",
  "b18df99c8a86",
].sort();
const equal = (column, keyword) => ({ column, keyword, opType: "EQUAL" });
async function login(page, limited = false) {
  await page.goto(base + "/adm");
  const form = page.locator("#signin-form");
  await form
    .locator("input[type=text]")
    .fill(process.env[limited ? "DENIED_LOGIN" : "ADMIN_LOGIN"]);
  await form
    .locator("input[type=password]")
    .fill(process.env[limited ? "DENIED_PASSWORD" : "ADMIN_PASSWORD"]);
  await form.locator("[type=submit]").first().click();
  await page.waitForLoadState("networkidle");
}
async function graphql(page, query, search) {
  const payload = await page.evaluate(
    async ({ endpoint, query, search }) => {
      const header = document.querySelector(
        'meta[name="_csrf_header"]',
      )?.content;
      const token = document.querySelector('meta[name="_csrf"]')?.content;
      const headers = { "Content-Type": "application/json" };
      if (header && token) headers[header] = token;
      const response = await fetch(endpoint, {
        method: "POST",
        headers,
        redirect: "manual",
        body: JSON.stringify({ query, variables: { search } }),
      });
      return { status: response.status, body: await response.json() };
    },
    { endpoint: base + "/graphql", query, search },
  );
  assert.equal(payload.status, 200);
  return payload.body;
}
const departmentFilters = [
  equal("groupType", "DEPT"),
  equal("itemStatus", "ENABLED"),
];
const sort = [
  { column: "sortOrder", order: "ASC" },
  { column: "oid", order: "ASC" },
];
async function apiProbe(page) {
  const roots = await graphql(page, operation("NowJsDepartments"), {
    needPage: false,
    isAll: true,
    columnList: [
      ...departmentFilters,
      { column: "parentOid", keyword: "null", opType: "NULL" },
    ],
    sortList: sort,
  });
  assert.equal(roots.errors, undefined);
  assert.ok(roots.data.hrGroup.list.every((row) => row.parentOid === null));
  assert.ok(roots.data.hrGroup.list.some((row) => row.oid === "DEPT"));
  const children = await graphql(page, operation("NowJsDepartmentChildren"), {
    needPage: false,
    isAll: true,
    columnList: [...departmentFilters, equal("parentOid", "DEPT")],
    sortList: sort,
  });
  assert.equal(children.errors, undefined);
  assert.ok(
    children.data.hrGroup.list.every((row) => row.parentOid === "DEPT"),
  );
  const research = children.data.hrGroup.list.find(
    (row) => row.groupName === "연구소",
  );
  assert.equal(research.oid, "deptoid0002");
  const filters = [
    equal("itemStatus", "ENABLED"),
    equal("groupOid", research.oid),
  ];
  const full = await graphql(
    page,
    "query M4Full($search: SearchParam) { hrGroupUser { list(searchParam:$search) { oid groupOid userOid jobOid } } }",
    { needPage: false, isAll: true, columnList: filters, sortList: sort },
  );
  const all = full.data.hrGroupUser.list;
  assert.deepEqual(ids(all), known);
  async function load(pageNumber, size, columnList = filters, sortList = sort) {
    const response = await graphql(page, operation("NowJsDepartmentUsers"), {
      needPage: true,
      isAll: false,
      page: pageNumber,
      size,
      columnList,
      sortList,
    });
    assert.equal(response.errors, undefined);
    const result = response.data.hrGroupUser.listWithPage;
    assert.equal(result.page, pageNumber);
    assert.equal(result.size, size);
    assert.ok(
      result.list.every(
        (row) => row.groupOid === research.oid && row.oid !== row.userOid,
      ),
    );
    return result;
  }
  const first = await load(0, 4),
    last = await load(1, 4);
  assert.deepEqual(
    [first.totalCount, last.totalCount, first.list.length, last.list.length],
    [6, 6, 4, 2],
  );
  assert.deepEqual(
    [...first.list, ...last.list].map((row) => row.oid),
    all.map((row) => row.oid),
  );
  const one = await load(0, 4, [...filters, equal("jobOid", "joboid05")]);
  assert.deepEqual(ids(one.list), ["b18df99c8a86"]);
  assert.equal(one.totalCount, 1);
  const empty = await load(0, 4, [...filters, equal("jobOid", "m4-no-match")]);
  assert.deepEqual([empty.totalCount, empty.list.length], [0, 0]);
  const desc = await load(0, 20, filters, [
    { column: "jobOid", order: "DESC" },
    { column: "oid", order: "ASC" },
  ]);
  assert.deepEqual(ids(desc.list), known);
  assert.deepEqual(
    desc.list.map((row) => row.jobOid),
    desc.list
      .map((row) => row.jobOid)
      .sort()
      .reverse(),
  );
  return {
    root: roots.data.hrGroup.list.length,
    children: children.data.hrGroup.list.length,
    full: ids(all),
    pages: [ids(first.list), ids(last.list)],
    totalCount: first.totalCount,
    filtered: ids(one.list),
    empty: empty.totalCount,
    descending: true,
  };
}
async function treeProbe(page) {
  await page.goto(base);
  return page.evaluate(async () => {
    const { createTree } = await import("/src/ui/tree/index.ts");
    const host = document.createElement("div");
    host.style.height = "260px";
    document.body.append(host);
    const calls = [],
      active = [],
      pending = [];
    const root = { oid: "root", parentOid: null, groupName: "Root" };
    const child = { oid: "child", parentOid: "root", groupName: "Child" };
    const tree = createTree(host, {
      rowKey: (row) => row.oid,
      parentKey: (row) => row.parentOid,
      label: (row) => row.groupName,
      loadChildren(parent, signal) {
        calls.push(parent);
        if (parent === null) return Promise.resolve([root]);
        if (parent === "root") return Promise.resolve([child]);
        return new Promise((resolve) => pending.push({ resolve, signal }));
      },
      onActivate: (row) => active.push(row?.oid ?? null),
      onRows: () => {},
      onError: (error) => {
        throw error;
      },
    });
    const check = (value, message) => {
      if (!value) throw Error(message);
    };
    await tree.ready;
    await tree.expand("root");
    check(calls.join() === ",root", "root and child once");
    check(
      active.length === 0 && tree.getSelected() === null,
      "initial no activation",
    );
    await tree.activate("child");
    await tree.activate("child");
    check(active.join() === "child", "duplicate activation");
    const first = tree.expand("child");
    const second = tree.expand("child");
    await new Promise((resolve) => setTimeout(resolve, 50));
    check(pending.length === 1, "duplicate lazy request");
    tree.clearSelection();
    check(tree.getSelected() === null && active.at(-1) === null, "clear");
    check(pending[0].signal.aborted, "clear aborts child");
    pending[0].resolve([
      { oid: "stale", parentOid: "child", groupName: "Stale" },
    ]);
    await Promise.all([first, second]);
    check(!host.textContent.includes("Stale"), "stale child applied");
    await tree.activate("child");
    check(active.join() === "child,,child", "reselection once");
    const last = tree.expand("child");
    await new Promise((resolve) => setTimeout(resolve, 50));
    check(pending.length === 2, "cancelled node can load again");
    tree.dispose();
    check(pending[1].signal.aborted, "dispose aborts child");
    pending[1].resolve([
      { oid: "too-late", parentOid: "child", groupName: "Too late" },
    ]);
    await last;
    await new Promise((resolve) => setTimeout(resolve, 50));
    check(host.querySelectorAll(".wb-row").length === 0, "dispose");
    return { calls, active, stale: false, disposed: true };
  });
}
async function gridProbe(page) {
  await page.goto(base);
  return page.evaluate(async () => {
    const { createGrid } = await import("/src/ui/grid/index.ts");
    const host = document.createElement("div");
    host.innerHTML =
      "<table><thead><tr><th>name</th><th>job</th></tr></thead><tbody></tbody></table>";
    document.body.append(host);
    const requests = [],
      selected = [],
      results = [];
    const grid = createGrid(host.querySelector("table"), {
      columns: [{ field: "name" }, { field: "job", sortable: true }],
      rowKey: (row) => row.oid,
      pageSize: 4,
      loadPage: (query, signal) =>
        new Promise((resolve) => requests.push({ query, signal, resolve })),
      onResult: (value) => results.push(value.totalCount),
      onBusy: () => {},
      onError: (error) => {
        throw error;
      },
      onSelectionChange: (rows) => selected.push(rows.map((row) => row.oid)),
    });
    const rows = Array.from({ length: 6 }, (_, i) => ({
      oid: "r" + i,
      name: "name" + i,
      job: "job" + i,
    }));
    const check = (value, message) => {
      if (!value) throw new Error(message);
    };
    const wait = async (condition) => {
      for (let i = 0; i < 100; i++) {
        if (condition()) return;
        await new Promise((r) => setTimeout(r, 20));
      }
      throw Error("grid timed out");
    };
    const visible = () =>
      [...host.querySelectorAll("tbody tr[data-oid]")].map(
        (row) => row.dataset.oid,
      );
    check(requests.length === 0, "initial request");
    const first = grid.reload({ resetPage: true });
    await wait(() => requests.length === 1);
    check(
      requests[0].query.page === 0 && requests[0].query.size === 4,
      "initial page",
    );
    requests[0].resolve({ list: rows.slice(0, 4), totalCount: 6 });
    await first;
    await wait(() => visible().length === 4);
    const row = host.querySelector("tbody tr[data-oid]");
    row.cells[0].click();
    await wait(() => selected.length === 1);
    check(selected[0].join() === "r0", "Select plugin selection");
    row.cells[0].click();
    await wait(() => selected.length === 2);
    check(selected[1].length === 0, "Select plugin deselection");
    host.querySelector(".dt-paging-button.next").click();
    await wait(() => requests.length === 2);
    check(requests[1].query.page === 1, "last page");
    requests[1].resolve({ list: rows.slice(4), totalCount: 6 });
    await wait(() => visible().join() === "r4,r5");
    const filter = grid.reload({ resetPage: true });
    await wait(() => requests.length === 3);
    check(requests[2].query.page === 0, "filter resets page");
    grid.setSort("job", "DESC");
    await wait(() => requests.length === 4);
    check(requests[2].signal.aborted, "old draw aborted");
    check(
      requests[3].query.sort[0].column === "job" &&
        requests[3].query.sort[0].order === "DESC",
      "server sort",
    );
    requests[3].resolve({ list: [rows[5]], totalCount: 1 });
    await wait(() => visible().join() === "r5");
    requests[2].resolve({ list: rows.slice(0, 4), totalCount: 6 });
    await filter;
    await new Promise((r) => setTimeout(r, 50));
    check(visible().join() === "r5", "stale response overwrote latest draw");
    const stale = grid.reload({ resetPage: true });
    await wait(() => requests.length === 5);
    grid.clear();
    check(requests[4].signal.aborted, "clear cancels load");
    requests[4].resolve({ list: rows.slice(0, 4), totalCount: 6 });
    await stale;
    await wait(() => visible().length === 0);
    grid.dispose();
    check(
      host.querySelectorAll(".dt-container").length === 0,
      "widget disposed",
    );
    return {
      pages: requests.map((r) => r.query.page),
      results,
      selected,
      stale: false,
      disposed: true,
    };
  });
}
const appPath = "/adm/hr-dept-user?nowJsApp=true";
const memberRequest = (request) =>
  request.url().endsWith("/graphql") &&
  request.postDataJSON()?.query?.startsWith("query NowJsDepartmentUsers(");
async function appProbe(page) {
  const requests = [];
  page.on("request", (request) => {
    if (memberRequest(request))
      requests.push(request.postDataJSON().variables.search);
  });
  const response = await page.goto(base + appPath);
  assert.equal(response.status(), 200);
  const root = page.locator("#nowjs-department-users");
  const tree = root.locator(".nowjs-tree");
  const department = root.locator("select[name=department]");
  await tree.getByText("연구소", { exact: true }).waitFor({ timeout: 5000 });
  const rows = root.locator("tbody tr[data-oid]");
  const displayed = async () =>
    (await rows.evaluateAll((list) => list.map((row) => row.dataset.oid)))
      .map(hash)
      .sort();
  const status = root.locator("#nowjs-search-status");
  const job = root.locator("input[name=job]");
  const search = root.getByRole("button", { name: "검색", exact: true });
  const waitText = async (text) => {
    await status.getByText(text, { exact: true }).waitFor();
  };
  async function change(action, expected, text) {
    const before = requests.length;
    await action();
    await waitText(text);
    await page.waitForLoadState("networkidle");
    assert.equal(requests.length, before + 1);
    assert.deepEqual(await displayed(), expected);
  }
  assert.equal(requests.length, 0);
  assert.equal(await page.locator("#grid-HrGroupUser-cont-wrap").count(), 0);
  assert.equal(await department.inputValue(), "");
  assert.equal(await rows.count(), 0);
  assert.ok(await job.evaluate((el) => el.readOnly));
  await search.click();
  assert.equal(await department.getAttribute("aria-invalid"), "true");
  assert.equal(requests.length, 0);
  await change(
    () => tree.getByText("연구소", { exact: true }).click(),
    known,
    "조회 결과 6명",
  );
  assert.equal(await department.inputValue(), "deptoid0002");
  await tree.getByText("연구소", { exact: true }).click();
  await page.waitForLoadState("networkidle");
  assert.equal(requests.length, 1);
  assert.equal(await job.evaluate((el) => el.readOnly), false);
  await job.fill("joboid05");
  await job.dispatchEvent("compositionstart");
  await search.click();
  assert.equal(requests.length, 1);
  await job.dispatchEvent("compositionend");
  await change(() => search.click(), ["b18df99c8a86"], "조회 결과 1명");
  await job.fill("m4-no-match");
  await change(() => search.click(), [], "조회 결과가 없습니다.");
  await job.fill("");
  await change(() => search.click(), known, "조회 결과 6명");
  const sort = root.locator("thead th").last().locator(".dt-column-order");
  for (const order of ["ASC", "DESC"]) {
    const before = requests.length;
    const draw = page.waitForResponse((response) =>
      memberRequest(response.request()),
    );
    await sort.click();
    assert.equal((await draw).status(), 200);
    await page.waitForLoadState("networkidle");
    assert.equal(requests.length, before + 1);
    assert.deepEqual(requests.at(-1).sortList[0], { column: "jobOid", order });
    const values = await rows.locator("td:last-child").allTextContents();
    assert.deepEqual(
      values,
      order === "ASC" ? [...values].sort() : [...values].sort().reverse(),
    );
    assert.deepEqual(await displayed(), known);
  }
  const size = root.locator("[data-m4-page-size]");
  await size.selectOption("4");
  await page.waitForFunction(
    () =>
      document.querySelectorAll("#nowjs-department-users tbody tr[data-oid]")
        .length === 4,
  );
  const first = await displayed();
  await root.locator(".dt-paging-button.next").click();
  await page.waitForFunction(
    () =>
      document.querySelectorAll("#nowjs-department-users tbody tr[data-oid]")
        .length === 2,
  );
  assert.deepEqual([...first, ...(await displayed())].sort(), known);
  assert.equal(requests.at(-1).page, 1);
  await job.fill("joboid05");
  await change(() => search.click(), ["b18df99c8a86"], "조회 결과 1명");
  assert.equal(requests.at(-1).page, 0);
  const beforeClear = requests.length;
  await department.selectOption("");
  await waitText("부서를 선택해 주세요.");
  assert.equal(await rows.count(), 0);
  assert.equal(requests.length, beforeClear);
  await size.selectOption("20");
  assert.ok(await job.evaluate((el) => el.readOnly));
  await change(
    () => department.selectOption("deptoid0002"),
    ["b18df99c8a86"],
    "조회 결과 1명",
  );
  await job.fill("");
  await change(() => search.click(), known, "조회 결과 6명");
  const help = root.getByRole("button", { name: "도움말", exact: true });
  await help.focus();
  await help.click();
  const dialog = page.locator("dialog[data-nowjs-dialog=department-search]");
  await dialog.waitFor({ state: "visible" });
  assert.ok(await dialog.evaluate((el) => el.parentElement === document.body));
  await page.keyboard.press("Escape");
  await dialog.waitFor({ state: "hidden" });
  assert.ok(await help.evaluate((el) => el === document.activeElement));
  await page.setViewportSize({ width: 390, height: 844 });
  assert.ok(await root.evaluate((el) => el.scrollWidth <= el.clientWidth + 1));
  const beforeLanguage = requests.length;
  await page.evaluate(() => window.i18next.changeLanguage("en"));
  await status.getByText("Users found: 6", { exact: true }).waitFor();
  assert.equal(requests.length, beforeLanguage);
  assert.match(await sort.getAttribute("aria-label"), /^Job code/);
  const englishDraw = page.waitForResponse((response) =>
    memberRequest(response.request()),
  );
  await root
    .getByRole("button", { name: "Search", exact: true })
    .press("Enter");
  assert.equal((await englishDraw).status(), 200);
  await page.waitForLoadState("networkidle");
  assert.equal(requests.length, beforeLanguage + 1);
  assert.match(await sort.getAttribute("aria-label"), /^Job code/);
  await page.evaluate(() => window.i18next.changeLanguage("ko"));
  await page.setViewportSize({ width: 1280, height: 850 });
  await page.evaluate(() =>
    document.documentElement.setAttribute("data-bs-theme", "dark"),
  );
  assert.equal(
    await root.evaluate((el) => getComputedStyle(el).colorScheme),
    "dark",
  );
  await page.evaluate(() =>
    document.documentElement.setAttribute("data-bs-theme", "light"),
  );
  assert.equal(
    await root.evaluate((el) => getComputedStyle(el).colorScheme),
    "light",
  );
  await help.click();
  await dialog.waitFor({ state: "visible" });
  const beforeHide = requests.length;
  await page.evaluate(() =>
    window.dispatchEvent(
      new PageTransitionEvent("pagehide", { persisted: true }),
    ),
  );
  await dialog.waitFor({ state: "hidden" });
  assert.ok(
    await dialog.evaluate(
      (el) => el.parentElement?.id === "nowjs-department-users",
    ),
  );
  await page.evaluate(() =>
    window.dispatchEvent(
      new PageTransitionEvent("pageshow", { persisted: true }),
    ),
  );
  await tree.getByText("연구소", { exact: true }).waitFor();
  assert.equal(requests.length, beforeHide);
  await change(
    () => department.selectOption("deptoid0002"),
    known,
    "조회 결과 6명",
  );
  const mockError = async (errorId, text) => {
    const handler = async (route) =>
      memberRequest(route.request())
        ? route.fulfill({
            status: 200,
            contentType: "application/json",
            body: JSON.stringify({
              errors: [{ message: "fixture", extensions: { errorId } }],
            }),
          })
        : route.continue();
    await page.route("**/graphql", handler);
    try {
      await search.click();
      await waitText(text);
      assert.equal(await rows.count(), 0);
    } finally {
      await page.unroute("**/graphql", handler);
    }
  };
  await mockError("ACCESS_DENIED", "접근이 거부되었습니다.");
  await job.fill("joboid05");
  await waitText("검색 조건을 확인해 주세요.");
  await change(() => search.click(), ["b18df99c8a86"], "조회 결과 1명");
  await job.fill("");
  await change(() => search.click(), known, "조회 결과 6명");
  async function delayNext(action, check) {
    let release, started;
    const hold = new Promise((resolve) => {
      release = resolve;
    });
    const arrival = new Promise((resolve) => {
      started = resolve;
    });
    let held = false,
      failure;
    const handler = async (route) => {
      if (held || !memberRequest(route.request())) return route.continue();
      held = true;
      try {
        const real = await route.fetch();
        assert.equal(real.status(), 200);
        started();
        await hold;
        await route.fulfill({ response: real }).catch(() => {});
      } catch (error) {
        failure = error;
        started();
      }
    };
    await page.route("**/graphql", handler);
    try {
      await action();
      await Promise.race([
        arrival,
        new Promise((_, reject) =>
          setTimeout(() => reject(new Error("held response timeout")), 10000),
        ),
      ]);
      if (failure) throw failure;
      await check();
    } finally {
      release();
      await page.unroute("**/graphql", handler);
    }
    await page.waitForLoadState("networkidle");
  }
  await delayNext(
    () => search.click(),
    async () => {
      await department.selectOption("DEPT");
      await waitText("조회 결과가 없습니다.");
      assert.equal(await rows.count(), 0);
    },
  );
  assert.equal(await rows.count(), 0);
  await waitText("조회 결과가 없습니다.");
  await change(
    () => department.selectOption("deptoid0002"),
    known,
    "조회 결과 6명",
  );
  await delayNext(
    () => search.click(),
    async () => {
      await root.getByRole("button", { name: "취소", exact: true }).click();
      await waitText("조회가 취소되었습니다.");
      assert.equal(await rows.count(), 0);
    },
  );
  await waitText("조회가 취소되었습니다.");
  await delayNext(
    () => search.click(),
    async () => {
      await root.evaluate((el) => {
        el.dataset.nowjsOwner = "changed-fixture-owner";
      });
      await waitText("로그인 세션을 확인해 주세요.");
      assert.equal(await rows.count(), 0);
      assert.ok(await department.isDisabled());
    },
  );
  await waitText("로그인 세션을 확인해 주세요.");
  const menu = page
    .locator('a.page-push-link[href$="/adm/hr-dept-user"]')
    .first();
  const legacyPost = page.waitForResponse(
    (r) =>
      r.request().method() === "POST" && r.url().endsWith("/adm/hr-dept-user"),
  );
  await menu.evaluate((link) => link.click());
  assert.equal((await legacyPost).status(), 200);
  await root.waitFor({ state: "detached" });
  await page.locator("#tree-simple-HrGroup-cont-wrap").waitFor();
  const post = page.waitForResponse(
    (r) => r.request().method() === "POST" && r.url().endsWith(appPath),
  );
  await menu.evaluate((link) => {
    const href = link.getAttribute("href");
    link.setAttribute("href", href + "?nowJsApp=true");
    link.click();
    link.setAttribute("href", href);
  });
  assert.equal((await post).status(), 200);
  await tree.getByText("연구소", { exact: true }).waitFor();
  await waitText("부서를 선택해 주세요.");
  const beforeReentry = requests.length;
  await change(
    () => department.selectOption("deptoid0002"),
    known,
    "조회 결과 6명",
  );
  assert.equal(requests.length, beforeReentry + 1);
  await page.goBack();
  await root.waitFor({ state: "detached" });
  await page.locator("#tree-simple-HrGroup-cont-wrap").waitFor();
  await page.goForward();
  await tree.getByText("연구소", { exact: true }).waitFor();
  await waitText("부서를 선택해 주세요.");
  assert.equal(await rows.count(), 0);
  return {
    races: true,
    cancel: true,
    owner: true,
    backForward: true,
    sorting: true,
    theme: true,
    bfcache: true,
    errorRecovery: true,
    initial: 0,
    full: known,
    filtered: ["b18df99c8a86"],
    empty: 0,
    pages: [4, 2],
    reentry: true,
    focus: true,
    narrow: true,
    locale: true,
  };
}
(async () => {
  const browser = await chromium.launch({
    executablePath: process.env.CHROME_PATH,
    headless: true,
  });
  try {
    const page = await browser.newPage({
      locale: "ko-KR",
      viewport: { width: 1280, height: 850 },
    });
    page.setDefaultTimeout(20000);
    if (variant === "grid") {
      const errors = [];
      page.on("pageerror", (error) => errors.push(error.message));
      result.grid = await gridProbe(page);
      assert.deepEqual(errors, []);
      fs.writeFileSync(path.join(output, "grid.json"), JSON.stringify(result));
      return;
    }
    if (variant === "tree") {
      const errors = [];
      page.on("pageerror", (error) => errors.push(error.message));
      result.tree = await treeProbe(page);
      assert.deepEqual(errors, []);
      fs.writeFileSync(path.join(output, "tree.json"), JSON.stringify(result));
      return;
    }
    await login(page);
    result.api = await apiProbe(page);
    if (process.env.M4_STAGE === "tree") {
      await page.goto(base + "/adm/hr-dept-user");
      const tree = page
        .locator("#tree-simple-HrGroup-cont-wrap .cmtree")
        .first();
      await tree.getByText("연구소", { exact: true }).click();
      await page
        .locator("#grid-HrGroupUser-cont-wrap tbody tr:has(.row-edit-btn)")
        .nth(5)
        .waitFor();
      const evidence = await tree.evaluate((el) => ({
        active: Boolean(window.mar10.Wunderbaum.getTree(el)?.getActiveNode()),
        theme: [...document.styleSheets]
          .map((sheet) => sheet.href ?? "")
          .filter((href) => /wunderbaum|jstree/i.test(href))
          .map((href) => new URL(href).pathname),
        obsoleteRequests: performance
          .getEntriesByType("resource")
          .filter((entry) =>
            /jstree|30px\.png|32px\.png|40px\.png|throbber\.gif/i.test(
              entry.name,
            ),
          ).length,
        color: getComputedStyle(el.querySelector(".wb-row")).color,
        selectVersion:
          window.DataTable?.select?.version ??
          window.jQuery?.fn?.dataTable?.select?.version,
        selectScripts: performance
          .getEntriesByType("resource")
          .filter((entry) =>
            /dataTables\.select|select\.dataTables/i.test(entry.name),
          )
          .map((entry) => new URL(entry.name).pathname),
      }));
      assert.ok(
        evidence.active &&
          evidence.theme.some((name) => name.includes("wunderbaum")),
      );
      assert.ok(!evidence.theme.some((name) => name.includes("jstree")));
      assert.equal(evidence.obsoleteRequests, 0);
      assert.equal(evidence.selectVersion, "4.1.1");
      assert.ok(
        evidence.selectScripts.some((name) =>
          name.endsWith("dataTables.select.min.js"),
        ),
      );
      assert.ok(
        !evidence.selectScripts.some((name) =>
          name.endsWith("select.dataTables.js"),
        ),
      );
      result.legacyTree = evidence;
    }
    if (process.env.M4_STAGE === "app") result.app = await appProbe(page);
    if (process.env.M5_STAGE) {
      const { checkUserPicker, checkMembershipWrite } = require("../task_m5_328/probe.cjs");
      result.m5 = await checkUserPicker(page, base);
      if (Number(process.env.M5_STAGE) >= 2) result.m5.write = await checkMembershipWrite(page, base);
    }
    const denied = await browser.newPage({ locale: "ko-KR" });
    await login(denied, true);
    if (process.env.M4_STAGE === "app") {
      let requested = 0;
      denied.on("request", (request) => {
        if (memberRequest(request)) requested++;
      });
      await denied.goto(base + appPath);
      await denied.waitForLoadState("networkidle");
      assert.equal(await denied.locator("#nowjs-department-users").count(), 0);
      assert.equal(requested, 0);
    }
    const response = await graphql(denied, operation("NowJsDepartmentUsers"), {
      needPage: true,
      isAll: false,
      page: 0,
      size: 20,
      columnList: [
        equal("itemStatus", "ENABLED"),
        equal("groupOid", "deptoid0002"),
      ],
      sortList: sort,
    });
    assert.ok(
      response.errors.some(
        (error) => error.extensions?.errorId === "ACCESS_DENIED",
      ),
    );
    assert.equal(response.data?.hrGroupUser?.listWithPage ?? null, null);
    if (process.env.M5_STAGE) {
      const userDenied = await graphql(denied, `query NowJsDeniedUsers($search: SearchParam) { hrUser { listWithPage(searchParam: $search) { list { oid } } } }`, {
        needPage: true, isAll: false, page: 0, size: 20,
        columnList: [equal("itemStatus", "ENABLED")],
        sortList: [{ column: "userId", order: "ASC" }],
      });
      assert.ok(userDenied.errors.some((error) => error.extensions?.errorId === "ACCESS_DENIED"));
      assert.equal(userDenied.data?.hrUser?.listWithPage ?? null, null);
      result.m5.userDenied = true;
      if (Number(process.env.M5_STAGE) >= 2) {
        const { checkWriteDenied } = require("../task_m5_328/probe.cjs");
        result.m5.write.denied = await checkWriteDenied(denied, page, base);
        if (Number(process.env.M5_STAGE) >= 3) result.m5.write.removal.denied = true;
      }
    }
    result.denied = true;
    fs.writeFileSync(
      path.join(output, `${variant}.json`),
      JSON.stringify(result, null, 2),
    );
  } finally {
    await browser.close();
  }
})().catch((error) => {
  console.error(
    error.name,
    error.message,
    error.stack?.split("\n").find((line) => line.includes("probe.cjs")),
  );
  process.exitCode = 1;
});
