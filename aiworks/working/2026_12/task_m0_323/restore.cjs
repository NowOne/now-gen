"use strict";
// 실행 중인 서버를 한 번에 하나로 제한하고 같은 포트와 브라우저를 유지한다.
const fs = require("node:fs");
const path = require("node:path");
const { spawn, execFileSync } = require("node:child_process");
const { once } = require("node:events");
const { createServer } = require("node:net");
const { setTimeout: wait } = require("node:timers/promises");
const assert = require("node:assert/strict");
const { createHash } = require("node:crypto");
const { chromium } = require("playwright-core");
const { AdminPage } = require("../../../../scripts/test/support.cjs");
const spec = require("../../../../now-ui/now-js/test/fixtures/a2ui/hr-dept-user.page.json");
const [tmp, out, java] = process.argv.slice(2);
const builds = require("../../../../build/323/builds.json");
const digest = data => createHash("sha256").update(data).digest("hex");
const read = file => fs.readFileSync(file);
const route = "/adm/hr-dept-user";
const result = [];
const save = () => fs.writeFileSync(path.join(out, "restore.json"), JSON.stringify(result, null, 2));
const store = path.join(tmp, "pages");
const slug = "rollback-team";
const directory = path.join(store, Buffer.from(process.env.TEST_COMPANY).toString("hex"));
const current = path.join(directory, "page-" + slug + ".json");
const history = path.join(directory, "history", "page-" + slug, "1.json");
const pageData = { slug, source: "hr-dept-user", revision: 1, spec };
const latest = { ...pageData, revision: 2, status: "PUBLISHED" };
fs.mkdirSync(path.dirname(history), { recursive: true });
fs.writeFileSync(history, JSON.stringify(pageData));
fs.writeFileSync(current, JSON.stringify(latest));
const originals = [current, history].map(file => digest(read(file)));
const log = step => console.log(new Date().toISOString(), step);

async function checkServer(origin, child) {
  for (let count = 0; count < 240; count++) {
    assert.equal(child.exitCode, null);
    const res = await fetch(origin + "/adm", {
      redirect: "manual", signal: AbortSignal.timeout(2000)
    }).catch(() => null);
    if (res) {
      await res.body?.cancel();
      if ([200, 302].includes(res.status)) return;
    }
    await wait(500);
  }
  throw Error("서버 기동 시간 초과");
}

async function serve(key, port, check) {
  const cwd = path.resolve("build/323", key);
  const jar = path.join(cwd, "app.jar");
  assert.equal(digest(read(jar)), builds[key].jar);
  const db = process.env.TEST_DB;
  assert.ok(db.startsWith("jdbc:h2:file:" + path.join(tmp, "fixture") + ";"));
  const env = { ...process.env };
  for (const name of Object.keys(env)) {
    if (/^(ADMIN_|DENIED_|TEST_|SPRING_|NOW_)/i.test(name)) delete env[name];
  }
  const app = spawn(java, ["-jar", jar, "--spring.profiles.active=test",
    "--server.address=127.0.0.1", "--server.port=" + port, "--spring.datasource.url=" + db,
    "--spring.datasource.hikari.jdbc-url=" + db, "--spring.sql.init.mode=never",
    "--spring.jpa.hibernate.ddl-auto=none", "--spring.jpa.properties.hibernate.hbm2ddl.auto=none",
    "--now.a2ui.directory=" + store, "--logging.level.root=WARN"
  ], { env, cwd, windowsHide: true, stdio: "ignore" });
  const closed = once(app, "close");
  try {
    await checkServer("http://127.0.0.1:" + port, app);
    await check();
    assert.equal(app.exitCode, null);
  } finally {
    if (app.exitCode === null) app.kill();
    await closed;
  }
}

// 비교용 결과에는 시간, 이름, 쿠키, 응답 본문을 남기지 않는다.
async function assets(tab, build) {
  const list = await tab.evaluate(() => performance.getEntriesByType("resource")
    .filter(e => new URL(e.name).pathname.includes("/nowjs/2.0.0/dist/js/") && e.initiatorType === "script")
    .map(e => {
      const u = new URL(e.name);
      return { path: u.pathname, version: u.searchParams.get("_fv"), transfer: e.transferSize,
        size: e.decodedBodySize, status: e.responseStatus };
    }));
  // 관리자 템플릿이 직접 포함하는 번들 두 개만 탭의 성능 기록에 나타난다.
  assert.deepEqual(list.map(e => e.path).sort(), Object.keys(build.assets).filter(p => /\.(infos|locales)\.min\.js$/.test(p)).sort());
  for (const item of list) {
    log(item.path + " " + item.status + " / " + item.transfer + " / " + item.size);
    // 재검증 응답은 전송량과 디코딩 크기가 실제 스크립트 길이와 다를 수 있다.
    // 실제 브라우저 응답 본문은 load에서 JAR의 SHA256과 별도로 대조한다.
    assert.equal(item.status, 200);
    const url = new URL(item.path, tab.url());
    if (item.version !== null) url.searchParams.set("_fv", item.version);
    const res = await tab.request.get(url.href, { maxRedirects: 0 });
    assert.equal(res.status(), 200);
    item.sha256 = digest(await res.body());
    item.cacheControl = res.headers()["cache-control"] ?? null;
    assert.equal(item.sha256, build.assets[item.path]);
    await res.dispose();
  }
  return list;
}

async function probe(tab, origin, build) {
  const responses = {};
  for (const [file, sha] of Object.entries(build.assets)) {
    const res = await tab.request.get(origin + file, { maxRedirects: 0 });
    responses[file] = res.status();
    assert.equal(res.status(), 200);
    assert.equal(digest(await res.body()), sha);
    await res.dispose();
  }
  return responses;
}

async function load(tab, origin, build) {
  const scripts = [];
  const observe = res => {
    if (res.request().resourceType() === 'script' && new URL(res.url()).pathname in build.assets) scripts.push(res);
  };
  tab.on('response', observe);
  const response = await tab.goto(origin + route, { waitUntil: "networkidle" });
  assert.equal(response.status(), 200);
  assert.equal(tab.url(), origin + route);
  await tab.locator("#tree-simple-HrGroup-cont-wrap").getByText("연구소", { exact: true }).first().waitFor();
  assert.equal(await tab.locator("#nowjs-department-users").count(), 0);
  tab.off("response", observe);
  const rows = await assets(tab, build);
  assert.equal(scripts.length, rows.length);
  for (const res of scripts) {
    const file = new URL(res.url()).pathname;
    const item = rows.find(e => e.path === file);
    item.browserStatus = res.status();
    log(file + " browser " + item.browserStatus);
    if (item.browserStatus === 304) {
      // 304에는 본문이 없다. 네트워크로 대체하지 않고 그 탭의 같은 URL 캐시만 확인한다.
      item.browserHash = await tab.evaluate(async url => {
        const cached = await fetch(url, { mode: "same-origin", cache: "only-if-cached" });
        const bytes = await cached.arrayBuffer();
        if (cached.status !== 200 || !bytes.byteLength) throw Error("캐시 본문 없음");
        const hash = await crypto.subtle.digest("SHA-256", bytes);
        return Array.from(new Uint8Array(hash), x => x.toString(16).padStart(2, "0")).join("");
      }, res.url());
    } else {
      assert.equal(item.browserStatus, 200);
      const body = await res.body();
      assert.ok(body.length > 0);
      item.browserHash = digest(body);
    }
    assert.equal(item.browserHash, build.assets[file]);
  }
  return rows;
}

async function saved(tab, origin) {
  const api = origin + "/adm/api/a2ui/pages/" + slug + "/history";
  const revisions = await tab.request.get(api);
  assert.equal(revisions.status(), 200);
  assert.deepEqual(await revisions.json(), [2, 1]);
  const old = await tab.request.get(api + "/1");
  assert.equal(old.status(), 200);
  const record = await old.json();
  assert.equal(record.revision, 1);
  assert.deepEqual(record.spec, spec);
  const response = await tab.goto(origin + "/adm/a2ui/" + slug);
  assert.equal(response.status(), 200);
  await tab.locator("a2ui-surface").getByText(spec.title, { exact: true }).waitFor();
  const embedded = JSON.parse(await tab.locator("[data-saved-page]").getAttribute("data-saved-page"));
  assert.equal(embedded.revision, 2);
  assert.deepEqual(embedded.spec, spec);
  assert.deepEqual([current, history].map(file => digest(read(file))), originals);
  return { published: 2, history: 1, unchanged: true };
}

// #322의 기존 단언과 가림 처리를 그대로 실행해 새 시험과 결과를 연결한다.
function compare(origin, folder) {
  fs.mkdirSync(folder);
  execFileSync(process.execPath, [path.join(__dirname, "../task_m0_322/read.cjs"),
    origin, "default", folder], { timeout: 180000, windowsHide: true, stdio: "ignore" });
  const data = JSON.parse(read(path.join(folder, "default.json")));
  for (const mode of ["legacy", "a2ui"]) {
    const row = data[mode + "-1"];
    assert.deepEqual(row.department.ids, [
      "02bd04507fe8", "04a6f035ea77", "0caad0d63cb0", "42b85c2886dc", "6f6b6999ed53", "b18df99c8a86"
    ]);
    assert.deepEqual(row.job.ids, ["b18df99c8a86"]);
    assert.deepEqual([row.department.total, row.job.total, row.empty.total], [6, 1, 0]);
    assert.equal(data["deny-" + mode].http, 500);
    assert.equal(data["deny-" + mode].memberRequests, 0);
  }
  if (result.length > 1) assert.deepEqual(data, JSON.parse(read(path.join(out, "start/default.json"))));
  return { users: 6, job: 1, empty: 0, denied: 500, deniedRequests: 0 };
}

async function main() {
  const socket = createServer();
  socket.listen(0, "127.0.0.1");
  await once(socket, "listening");
  const { port } = socket.address();
  const origin = "http://127.0.0.1:" + port;
  socket.close();
  await once(socket, "close");
  const browser = await chromium.launch({ executablePath: process.env.CHROME_PATH, headless: true });
  try {
    const context = await browser.newContext({ locale: "ko-KR", timezoneId: "Asia/Seoul", reducedMotion: "reduce" });
    context.setDefaultTimeout(15000);
    const kept = await context.newPage();
    for (const [phase, key] of [["start", "current"], ["rollback", "previous"], ["return", "current"]]) {
      const build = builds[key];
      const row = { phase, key, port, jar: build.jar };
      result.push(row);
      log(phase);
      await serve(key, port, async () => {
        row.hr = compare(origin, path.join(out, phase));
        save();
        log("조회와 거부 대조 완료");
        if (phase !== "start") {
          assert.equal(kept.url(), origin + route);
          row.retained = await assets(kept, builds[result.at(-2).key]);
          const prior = result.at(-2).kept.map(({ browserStatus, browserHash, ...entry }) => entry);
          assert.deepEqual(row.retained, prior);
        }
        const fresh = await context.newPage();
        await new AdminPage(fresh, origin).loginAs(process.env.ADMIN_LOGIN, process.env.ADMIN_PASSWORD);
        row.static = await probe(fresh, origin, build);
        row.fresh = await load(fresh, origin, build);
        row.kept = await load(kept, origin, build);
        save();
        log("두 탭 및 정적 자산 대조 완료");
        row.document = await saved(fresh, origin);
        await fresh.close();
        save();
        log("저장 문서와 이력 확인 완료");
      });
    }
  } finally {
    await browser.close();
  }
}
main().catch(error => {
  // 인증 정보, 응답이나 문서 원문은 오류 로그에도 기록하지 않는다.
  console.error(error.name, error.stack?.split("\n").filter(line => line.includes("restore.cjs:"))
    .map(line => line.match(/restore\.cjs:\d+/)?.[0]));
  process.exitCode = 1;
});
