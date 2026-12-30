const fs = require("node:fs");
const path = require("node:path");
const { pathToFileURL } = require("node:url");
const root = path.resolve(process.argv[2] || process.cwd());
const app = path.join(root, "now-ui/now-js");
// Playwright의 강제 포커스만 이 프로세스에서 해제해 Chrome 실제 탭 가시성을 관찰한다.
const hook = require("node:module").registerHooks({
  load(url, context, nextLoad) {
    const result = nextLoad(url, context);
    if (!url.endsWith("/chromium/crPage.js")) return result;
    const source = String(result.source).replace(
      /("Emulation\.setFocusEmulationEnabled", \{ enabled: )true/,
      "$1false",
    );
    return { ...result, source };
  },
});
const { chromium } = require(
  require.resolve("playwright-core", {
    paths: [
      path.join(root, "build/a2ui-tools"),
      ...require("node:module").globalPaths,
    ],
  }),
);
hook.deregister();
const { createRequire } = require("node:module");
const local = createRequire(path.join(app, "package.json"));
const read = (file) =>
  JSON.parse(fs.readFileSync(path.join(root, file), "utf8"));
const url = "https://fixture.invalid/adm/hr-dept-user?nowJsApp=true";
const fixture = `<!doctype html><html lang="ko"><meta name="_csrf" content="sample"><meta name="_csrf_header" content="X-TEST"><link href="/style.css" rel="stylesheet"><body><div id="nowjs-department-users" data-nowjs-app="true" data-nowjs-owner="fixture:company:1" data-nowjs-graphql="/graphql"></div><script type="module" src="/app.js"></script></body></html>`;
const account = (oid) => ({
  oid,
  userName: "User" + oid,
  userId: "id" + oid,
  itemStatus: "ENABLED",
});
const pageOf = (list, s) => ({
  list,
  totalCount: list.length,
  page: s.page,
  size: s.size,
});
const problems = [];
const target = process.env.NOWJS_TEST_THROUGH ?? "R5";
function check(id, ok, info) {
  console.log(ok ? "PASS" : "FAIL", id, JSON.stringify(info));
  if (!ok) problems.push(id);
}
async function main() {
  const { build } = await import(pathToFileURL(local.resolve("vite")).href);
  const compiled = await build({
    root: app,
    configFile: false,
    logLevel: "error",
    base: "./",
    mode: "app",
    build: {
      write: false,
      rolldownOptions: { input: path.join(app, "src/app.ts") },
    },
  });
  const files = compiled.output;
  const js = files.find((f) => f.isEntry).code;
  const css = files.find((f) => f.fileName.endsWith(".css")).source;
  console.log("Node", process.version, "app bytes", Buffer.byteLength(js));
  if (target >= "R4") {
    const { createServer } = await import(
      pathToFileURL(local.resolve("vite")).href
    );
    const server = await createServer({
      root: app,
      configFile: false,
      server: { middlewareMode: true, hmr: false, watch: null },
      optimizeDeps: { noDiscovery: true, include: [] },
    });
    try {
      const { validateA2uiDocument: validate } = await server.ssrLoadModule(
        "/src/a2ui/document.ts",
      );
      const cat = read("now-ui/now-js/catalog/a2ui-admin.catalog.json");
      const invalid = { format: "nonsense", widgets: [] };
      check(
        "R4 invalid format normal catalog",
        !validate(invalid, cat).valid,
        "control",
      );
      for (const pageSchema of [{}, { properties: {} }]) {
        let result;
        try {
          result = validate(invalid, {
            entities: {},
            dataSources: {},
            relations: [],
            pageSchema,
          });
        } catch (e) {
          result = { exception: e.message };
        }
        check(
          "R4 malformed catalog",
          result.valid === false &&
            result.errors[0]?.code === "INVALID_CATALOG",
          result,
        );
      }
    } finally {
      await server.close();
    }
  }
  const browser = await chromium.launch({
    headless: true,
    executablePath:
      process.env.CHROME_PATH ||
      "C:/Program Files/Google/Chrome/Application/chrome.exe",
  });
  console.log("Chrome", browser.version());
  try {
    const context = await browser.newContext();
    const p = await context.newPage();
    p.setDefaultTimeout(4500);
    p.on("pageerror", (err) =>
      check("unexpected page error", false, err.message),
    );
    const calls = [],
      writes = [],
      filters = [],
      groups = [],
      studioWrites = [];
    let deptQuery;
    await p.addInitScript(() => {
      let listener;
      window.i18next = {
        language: "ko",
        on: (_event, fn) => (listener = fn),
        off: () => {},
        async changeLanguage(language) {
          this.language = language;
          listener?.(language);
        },
      };
    });
    let delayUser,
      delaySave,
      unknown = false,
      denied = false,
      expired = false,
      holdUser,
      holdSave;
    await p.route("**/*", async (r) => {
      const req = r.request(),
        u = new URL(req.url());
      if (u.origin !== "https://fixture.invalid") return r.abort();
      if (u.pathname === "/adm/api/session") {
        if (
          req.method() !== "GET" ||
          u.searchParams.get("page") !== "hr-dept-user"
        )
          return r.fulfill({ status: 403 });
        calls.push("GET session");
        if (expired) return r.fulfill({ status: 401 });
        return r.fulfill({
          json: {
            owner: "fixture:company:1",
            generation: "same",
            csrfHeader: "X-TEST",
            csrfToken: "sample",
          },
        });
      }
      if (req.url() === url) {
        calls.push("GET HR");
        return r.fulfill({ contentType: "text/html", body: fixture });
      }
      if (u.pathname === "/app.js")
        return r.fulfill({ contentType: "application/javascript", body: js });
      if (u.pathname === "/style.css")
        return r.fulfill({ contentType: "text/css", body: css });
      if (u.pathname === "/adm/api/a2ui/validate" && req.method() === "POST")
        return r.fulfill({ status: 204, body: "" });
      if (u.pathname.startsWith("/adm/api/a2ui/") && req.method() !== "GET")
        studioWrites.push(u.pathname);
      if (u.pathname !== "/graphql")
        return r.fulfill({ status: 404, body: "" });
      const { query, variables: v } = req.postDataJSON();
      const op = query.match(/NowJs(\w+)/)[1];
      calls.push(op);
      const s = v.search;
      let data;
      switch (op) {
        case "Departments":
          deptQuery = s.columnList;
          data = {
            hrGroup: {
              list: [{ oid: "G", parentOid: null, groupName: "DepartmentG" }],
            },
          };
          break;
        case "DepartmentChildren":
          data = { hrGroup: { list: [] } };
          break;
        case "DepartmentUsers":
          if (denied) return r.fulfill({ status: 403, body: "" });
          const job =
            s.columnList.find((x) => x.column === "jobOid")?.keyword || "";
          filters.push(job);
          groups.push(
            s.columnList.find((x) => x.column === "groupOid")?.keyword,
          );
          data = {
            hrGroupUser: {
              listWithPage: pageOf(
                [
                  {
                    oid: "R",
                    userOid: "C",
                    groupOid: "G",
                    userName: "UserC",
                    jobOid: job || "J1",
                    jobName: "Job",
                  },
                ],
                s,
              ),
            },
          };
          break;
        case "SelectableUsers":
          data = {
            hrUser: { listWithPage: pageOf(["A", "B"].map(account), s) },
          };
          break;
        case "UserDetail":
          if (delayUser) {
            holdUser();
            await delayUser;
          }
          data = { hrUser: { get: account(v.oid) } };
          break;
        case "AddMembership":
          writes.push(v.input.oid);
          if (delaySave) {
            holdSave();
            await delaySave;
          }
          if (unknown) return r.fulfill({ status: 500, body: "" });
          data = {
            hrGroupUser: {
              add: {
                ...v.input,
                insertUser: null,
                updateUser: null,
                updateTime: null,
              },
            },
          };
          break;
        case "MembershipDetail":
          data = { hrGroupUser: { get: null } };
          break;
        default:
          throw Error(op);
      }
      return r.fulfill({ json: { data } }).catch(() => {});
    });
    async function settle() {
      await p.waitForTimeout(150);
      await p.waitForLoadState("networkidle");
    }
    const q = (sel) => p.locator(sel);
    const row = 'tbody tr[data-oid="R"]';
    const pick = 'dialog[data-nowjs-dialog="membership-user"]';
    const edit = 'dialog[data-nowjs-dialog="membership-editor"]';
    async function chooseA() {
      await q("[data-pick]").click();
      await q(pick + " select").selectOption("A");
      await q("[data-confirm]").click();
    }
    async function add() {
      await chooseA();
      await q("[data-member-add]").click();
      await q(edit + " input[name=jobOid]").fill("newJob");
    }
    async function focus() {
      await p.evaluate(() => {
        window.dispatchEvent(new Event("focus"));
        document.dispatchEvent(new Event("visibilitychange"));
      });
      await settle();
      await q(row).waitFor();
    }
    await p.goto(url);
    await q("select[name=department] option[value=G]").waitFor({
      state: "attached",
    });
    await settle();
    check(
      "R1 direct URL no member lookup",
      !calls.includes("DepartmentUsers"),
      calls,
    );
    if (target >= "R5") {
      const tree = q(".nowjs-tree .wunderbaum").first();
      for (const [locale, label] of [
        ["en", "Department tree"],
        ["ko", "부서 트리"],
      ]) {
        await p.evaluate(
          (locale) => window.i18next.changeLanguage(locale),
          locale,
        );
        await settle();
        check(
          "R5 tree name " + locale,
          (await tree.getAttribute("aria-label")) === label,
          await tree.getAttribute("aria-label"),
        );
      }
    }
    const start = calls.length;
    const listStart = performance.now();
    await q("select[name=department]").selectOption("G");
    await q(row).waitFor();
    console.log(
      "R3 single list fetch ms",
      Math.round(performance.now() - listStart),
      calls.slice(start),
    );
    if (target >= "R3")
      check(
        "R3 no HR HTML session requests",
        !calls.slice(start).includes("GET HR") &&
          calls.slice(start).includes("GET session"),
        calls.slice(start),
      );
    await add();
    check(
      "R1 control",
      (await q(edit + "[open]").count()) === 1 &&
        (await q(edit + " input[name=jobOid]").inputValue()) === "newJob",
      "draft typed",
    );
    const focusIndex = calls.length;
    const focusStart = performance.now();
    await focus();
    console.log(
      "R3 focus incl. settle (ms)",
      Math.round(performance.now() - focusStart),
      calls.slice(focusIndex),
    );
    if (target >= "R3")
      check(
        "R3 no duplicate or HR page on focus",
        !calls.slice(focusIndex).includes("GET HR") &&
          calls.slice(focusIndex).filter((op) => op === "DepartmentUsers")
            .length === 1 &&
          calls.slice(focusIndex).filter((op) => op === "GET session")
            .length === 2,
        calls.slice(focusIndex),
      );
    check(
      "R1 draft survives focus",
      !!(await q(edit + "[open]").count()) &&
        (await q(edit + " input[name=jobOid]").inputValue()) === "newJob",
      await q(edit + " input[name=jobOid]").inputValue(),
    );
    if (target >= "R3") {
      const other = await context.newPage();
      await other.bringToFront();
      await other.waitForTimeout(150);
      const hidden = await p.evaluate(() => document.hidden);
      await p.bringToFront();
      await settle();
      check(
        "R1 tab return draft",
        hidden &&
          (await q(edit + " input[name=jobOid]").inputValue()) === "newJob",
        { hidden },
      );
      await other.close();
    }
    if (await q(edit + "[open]").count())
      await q("[data-close-editor]").click();
    await add();
    const saved = Promise.withResolvers(),
      seen = Promise.withResolvers();
    delaySave = saved.promise;
    holdSave = seen.resolve;
    await q(edit + " button[type=submit]").click();
    await seen.promise;
    const before = calls.length;
    await p.evaluate(() => window.dispatchEvent(new Event("focus")));
    await p.waitForTimeout(250);
    saved.resolve();
    delaySave = null;
    await settle();
    await q(row).waitFor();
    const pendingCalls = calls.slice(before);
    check(
      "R1 confirmation after focus",
      writes.length === 1 &&
        !!(await q("[data-member-result]").textContent()) &&
        !(await q(edit + "[open]").count()),
      { pendingCalls, writes: writes.length },
    );
    unknown = true;
    await add();
    await q(edit + " button[type=submit]").click();
    await q("[data-close-editor]:enabled").waitFor();
    await q("[data-close-editor]").click();
    await settle();
    check(
      "R1 unknown locked before focus",
      (await q("[data-pick]").isEnabled()) &&
        (await q("[data-member-add]").isDisabled()),
      await q("[data-member-result]").textContent(),
    );
    await focus();
    await chooseA();
    await q(pick).waitFor({ state: "hidden" });
    check(
      "R1 unknown locked after focus",
      (await q("[data-member-add]").isDisabled()) &&
        writes.length === 2 &&
        calls.includes("MembershipDetail"),
      {
        autoResent: writes.length > 2,
        mutations: writes.length,
        detailReads: calls.filter((x) => x === "MembershipDetail").length,
      },
    );
    if (target >= "R2") {
      unknown = false;
      await p.reload();
      await q(row).waitFor();
      const resumed = Promise.withResolvers(),
        requested = Promise.withResolvers();
      delayUser = resumed.promise;
      holdUser = requested.resolve;
      await q("[data-pick]").click();
      await q(pick + " select").selectOption("B");
      await q("[data-confirm]").click();
      await requested.promise;
      await q(pick + " select").selectOption("A");
      const enabled = await q("[data-confirm]").isEnabled();

      resumed.resolve();
      delayUser = null;

      await settle();
      check(
        "R2 selection change during confirmation",
        enabled &&
          !!(await q(pick + "[open]").count()) &&
          !(await q("[data-value]").textContent()),
        { enabled, value: await q("[data-value]").textContent() },
      );
      if (await q(pick + "[open]").count()) {
        await q("[data-confirm]").click();
        await q(pick).waitFor({ state: "hidden" });
        await settle();
        check(
          "R2 explicit confirmation A",
          (await q("[data-value]").textContent()) === "UserA (idA)" &&
            (await q("[data-pick]").evaluate(
              (e) => e === document.activeElement,
            )),
          await q("[data-value]").textContent(),
        );
        await q(row).click();
        await q("[data-detail]").click();
        await q(pick + " [role=status]")
          .getByText("UserC (idC)", { exact: true })
          .waitFor();
        await q(pick + " [data-cancel]").click();
        await settle();
        check(
          "R2 detail follows row C and returns focus",
          !(await q("[data-value]").textContent()) &&
            (await q("[data-detail]").evaluate(
              (e) => e === document.activeElement,
            )),
          await q("[data-value]").textContent(),
        );
      }
      await q("input[name=job]").fill("J1");
      await q("input[name=job]").press("Enter");
      await settle();
      await q("input[name=job]").fill("J2");
      const previous = filters.at(-1);
      await add();
      await q(edit + " button[type=submit]").click();
      await q(edit).waitFor({ state: "hidden" });
      await settle();
      check(
        "R2 refresh keeps submitted filter",
        previous === "J1" &&
          filters.at(-1) === previous &&
          (await q("input[name=job]").inputValue()) === "J2",
        {
          previous,
          afterSave: filters.at(-1),
          typed: await q("input[name=job]").inputValue(),
          writes: writes.length,
        },
      );
      await q("input[name=job]").press("Enter");
      await settle();
      check("R2 next submit", filters.at(-1) === "J2", filters.at(-1));
    }
    if (target >= "R4") {
      await q("[data-nowjs-studio] summary").click();
      await q("[name=studio-slug]").fill("demo");
      await q("[data-studio-action=new]").click();
      if (target >= "R5") {
        const count = await p.evaluate(() => {
          const store = Storage.prototype.setItem,
            keys = [];
          Storage.prototype.setItem = function (k, v) {
            keys.push(k);
            return store.call(this, k, v);
          };
          try {
            const input = document.querySelector("[name=studio-document]");
            input.value += " ";
            input.dispatchEvent(new Event("input", { bubbles: true }));
            return keys.filter((k) => k.endsWith(":draft")).length;
          } finally {
            Storage.prototype.setItem = store;
          }
        });
        check("R5 draft writes per input", count === 1, count);
      }
      if (target >= "R5") {
        const restored = await p.evaluate(() => {
          const input = document.querySelector("[name=studio-document]");
          const key = Object.keys(sessionStorage).find((k) =>
            k.endsWith(":draft"),
          );
          const { text, revision } = JSON.parse(sessionStorage.getItem(key));
          const same = text === input.value && revision === 0;
          const setItem = Storage.prototype.setItem;
          Storage.prototype.setItem = () => {
            throw new DOMException("quota", "QuotaExceededError");
          };
          try {
            input.value += " ";
            input.dispatchEvent(new Event("input", { bubbles: true }));
            return {
              same,
              revision,
              kept: input.value === text + " " && !input.disabled,
            };
          } finally {
            Storage.prototype.setItem = setItem;
          }
        });
        check(
          "R5 latest draft, quota error",
          restored.same && restored.kept,
          restored,
        );
      }
      const doc = read("now-ui/now-js/test/fixtures/a2ui/independent.page.json");
      const beforePreview = writes.length;
      const beforeQueries = groups.length;
      await q("[name=studio-document]").fill(JSON.stringify(doc));
      await q("[data-studio-action=validate]").click();
      await settle();
      check(
        "R4 unsupported actions blocked",
        (await q("[data-studio-action=preview]").isDisabled()) &&
          (await q("[data-studio-action=publish]").isDisabled()) &&
          groups.length === beforeQueries &&
          studioWrites.length === 0 &&
          writes.length === beforePreview,
        { studioWrites },
      );
      doc.widgets[0] = {
        id: "departments",
        component: "A2GridUI",
        dataSource: "departments",
        columns: ["groupName"],
      };
      await q("[name=studio-document]").fill(JSON.stringify(doc));
      await q("[data-studio-action=validate]").click();
      await settle();
      const preview = q("[data-studio-action=preview]");
      if (await preview.isEnabled()) {
        await preview.click();
        await q("[data-studio-preview] h3").waitFor();
        await settle();
        const trees = await q("[data-studio-preview] .nowjs-tree").count();
        const tables = await q("[data-studio-preview] table").count();
        check(
          "R4 Grid declaration preserved in preview",
          trees === 0 && tables === 2,
          { trees, tables },
        );
        if (tables === 2) {
          const grids = q("[data-studio-preview] table");
          const dept = grids.first(),
            member = grids.last();
          const fields = await grids.locator("thead th").allTextContents();
          const initial = groups.length === beforeQueries;
          await dept.locator('tbody tr[data-oid="G"]').click();
          await member.locator('tbody tr[data-oid="R"]').waitFor();
          const values = await member.locator("tbody td").allTextContents();
          check(
            "R4 columns, flat active departments and binding",
            initial &&
              fields.join(",") === "groupName,userName,jobName" &&
              values.join(",") === "UserC,Job" &&
              groups.at(-1) === "G" &&
              groups.length === beforeQueries + 1 &&
              deptQuery.length === 2 &&
              deptQuery.every(
                (x) =>
                  x.opType === "EQUAL" &&
                  { groupType: "DEPT", itemStatus: "ENABLED" }[x.column] ===
                    x.keyword,
              ) &&
              writes.length === beforePreview &&
              studioWrites.length === 0,
            { fields, values, deptQuery, group: groups.at(-1) },
          );
        }
      } else
        check(
          "R4 supported Grid enabled",
          false,
          await q("[data-studio-status]").textContent(),
        );
      await p.evaluate(() => {
        for (let k of Object.keys(sessionStorage))
          if (k.endsWith(":draft")) sessionStorage.removeItem(k);
      });
    }
    const prior = calls.length;
    denied = true;
    await p.evaluate(() => window.dispatchEvent(new Event("focus")));
    await settle();
    check(
      "R1 control denied clears rows",
      calls.slice(prior).includes("DepartmentUsers") &&
        (await q(row).count()) === 0,
      {
        rows: await q(row).count(),
        deniedRequest: calls.slice(prior).includes("DepartmentUsers"),
      },
    );
    if (target >= "R3") {
      denied = false;
      await p.goto(url);
      await q("select[name=department] option[value=G]").waitFor({
        state: "attached",
      });
      await q("select[name=department]").selectOption("G");
      await q(row).waitFor();
      await add();
      const expected = writes.length;
      expired = true;
      await p.evaluate(() => window.dispatchEvent(new Event("focus")));
      await settle();
      check(
        "R1 expired session closes draft",
        (await q(edit).count()) === 0 &&
          (await q(row).count()) === 0 &&
          writes.length === expected &&
          (await q('[data-nowjs-session="session"]').count()) === 1,
        {
          rows: await q(row).count(),
          dialogs: await q(edit).count(),
          writes: writes.length - expected,
        },
      );
    }
  } finally {
    await browser.close();
  }
}
main()
  .then(() => {
    console.log("Findings", problems.length);
    process.exitCode = problems.length ? 1 : 0;
  })
  .catch((e) => {
    console.error(e);
    process.exitCode = 2;
  });
