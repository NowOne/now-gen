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
const loginBaseline = process.env.NOWJS_TEST_LOGIN_BASELINE === "true";
const adminVite = process.env.NOWJS_TEST_ADMIN_VITE === "true";
const contextPath = process.env.NOWJS_TEST_CONTEXT_PATH ?? "";
assert.ok(["admin", "sample", "base"].includes(variant));
assert.match(contextPath, /^(?:\/[a-zA-Z0-9_-]+)?$/);
const baseUrl = origin + contextPath;
const assetPrefix = contextPath + "/webjars/nowjs/2.0.0/vite/";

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
  // 서버가 허용한 메뉴로 첫 화면을 판정한다. 하위 경로 배포에서도 내부 메뉴 주소를 허용한다.
  const hasPosts = await page.locator("#allowed a[href]").evaluateAll((links, prefix) =>
    links.some(link => link.origin === location.origin &&
      ["/adm/cms-content", prefix + "/adm/cms-content"].includes(link.pathname)), contextPath);
  evidence.landing = hasPosts ? "cms-content" : "index";
  await page.locator(`[data-surface="${evidence.landing}"]`).waitFor();
  if (hasPosts) {
    // 글 목록으로 진입해도 전용 업로드 주소에서는 기존 시작 화면을 제공한다.
    const response = await page.goto(baseUrl + "/adm?upload");
    assert.equal(response.status(), 200);
    await page.locator("[data-surface=index]").waitFor();
  }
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

  const sampleUrl = baseUrl + "/adm/hr-dept-user?nowJsSample=true";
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
      if (process.env.NOWJS_M9_FLM === "true") {
        assert.equal(variant, "admin");
        evidence.files = await require("./admin-files.cjs")(page, baseUrl);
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
  console.error(error.stack ?? error.message);
  process.exitCode = 1;
});
