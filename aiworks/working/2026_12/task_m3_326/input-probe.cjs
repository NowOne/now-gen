"use strict";
const assert = require("node:assert/strict");
async function inputProbe(page, root) {
  const select = root.locator("select");
  const job = root.locator("input");
  const submit = root.locator("button[type=submit]");
  const cancel = root.locator("button[data-cancel]");
  const results = root.locator(".result-scroll");
  assert.equal(await select.evaluate((e) => e.required), true);
  assert.equal(await job.evaluate((e) => e.readOnly), true);
  assert.equal(await submit.isEnabled(), true);
  await submit.click();
  await root.getByText("부서를 선택해 주세요.", { exact: true }).waitFor();
  assert.equal(await select.getAttribute("aria-invalid"), "true");
  assert.equal(
    await select.evaluate((e) => e === document.activeElement),
    true,
  );
  await select.selectOption({ label: "연구소" });
  await root.getByText("조회 결과 6명", { exact: true }).waitFor();
  assert.equal(await job.evaluate((e) => e.readOnly), false);
  assert.equal(await select.getAttribute("aria-invalid"), null);
  await page.evaluate(() => {
    const original = window.fetch.bind(window);
    window.m3Pending = [];
    window.fetch = (url, options) =>
      !String(url).endsWith("/graphql") ||
      !String(options?.body).includes("NowJsDepartmentUsers")
        ? original(url, options)
        : new Promise((resolve) => window.m3Pending.push(resolve));
  });
  await job.dispatchEvent("compositionstart", { data: "ㅎ" });
  await job.fill("한");
  await root.locator("form").dispatchEvent("submit");
  assert.equal(await page.evaluate(() => window.m3Pending.length), 0);
  await job.dispatchEvent("compositionend", { data: "한" });
  await submit.click();
  await page.waitForFunction(() => window.m3Pending.length === 1);
  assert.equal(await results.getAttribute("aria-busy"), "true");
  await cancel.click();
  await root.getByText("조회가 취소되었습니다.", { exact: true }).waitFor();
  assert.equal(await results.getAttribute("aria-busy"), "false");
  await page.evaluate(() =>
    window.m3Pending[0](
      new Response(
        JSON.stringify({
          data: {
            hrGroupUser: {
              list: [
                {
                  oid: "stale",
                  userName: "stale",
                  jobName: null,
                  jobOid: "stale",
                },
              ],
            },
          },
        }),
      ),
    ),
  );
  await page.waitForTimeout(100);
  assert.equal(await root.locator("tbody tr").count(), 0);
  assert.equal(await cancel.isDisabled(), true);
  await job.fill("bad");
  await submit.click();
  await page.waitForFunction(() => window.m3Pending.length === 2);
  await page.evaluate(() =>
    window.m3Pending[1](new Response("{}", { status: 500 })),
  );
  await root.getByText("서버 요청이 실패했습니다.", { exact: true }).waitFor();
  assert.equal(await results.getAttribute("aria-busy"), "false");
  await job.fill("retry");
  await root.getByText("검색 조건을 확인해 주세요.", { exact: true }).waitFor();
  await submit.click();
  await page.waitForFunction(() => window.m3Pending.length === 3);
  await page.evaluate(() =>
    window.m3Pending[2](
      new Response(JSON.stringify({ data: { hrGroupUser: { list: [] } } })),
    ),
  );
  await root.getByText("조회 결과가 없습니다.", { exact: true }).waitFor();
  assert.equal(await results.getAttribute("aria-busy"), "false");
  assert.equal(await job.inputValue(), "retry");
  return {
    required: true,
    readOnly: true,
    compositionRequests: 0,
    explicitRequests: 3,
    cancelledStaleRows: 0,
    errorRetry: true,
    empty: true,
    busyCleared: true,
  };
}
async function dependencies(page, base, login) {
  const result = {};
  for (const [name, route] of [
    ["generalLogin", "/cm/login"],
    ["adminLogin", "/adm"],
  ]) {
    await page.goto(base + route);
    const form = page.locator("#signin-form");
    await form.waitFor();
    await form.evaluate((e) => {
      window.m3Invalid = 0;
      e.addEventListener("invalid", () => window.m3Invalid++, true);
    });
    await form.locator("[type=submit]").first().click();
    result[name] = await form.evaluate((e) => ({
      invalid: window.m3Invalid,
      valid: e.checkValidity(),
      nativeRequired: e.querySelectorAll("[required]").length,
      resources: performance
        .getEntriesByType("resource")
        .filter(
          (x) =>
            x.name.includes("validate") || x.name.includes("admin.sign.form"),
        )
        .map((x) => new URL(x.name).pathname),
    }));
    assert.ok(result[name].invalid > 0 && !result[name].valid);
  }
  await login(page);
  for (const mode of ["legacy", "a2ui"]) {
    await page.goto(
      base + "/adm/hr-dept-user" + (mode === "a2ui" ? "?ui=a2ui" : ""),
    );
    const tree = page.locator(
      mode === "a2ui" ? "now-tree" : "#tree-simple-HrGroup-cont-wrap",
    );
    await tree.getByText("연구소", { exact: true }).first().click();
    const grid = page.locator("#grid-HrGroupUser-cont-wrap").first();
    await grid
      .locator("tbody tr:has(.row-edit-btn)")
      .nth(5)
      .waitFor({ state: "attached" });
    await grid.locator(".row-add-btn:visible").first().click();
    const form = grid.locator("form.item-input-form:visible");
    await form.waitFor();
    await page.evaluate(() => {
      window.m3Valid = [];
      const valid = window.jQuery.fn.valid;
      window.jQuery.fn.valid = function (...args) {
        const passed = valid.apply(this, args);
        window.m3Valid.push(passed);
        return passed;
      };
    });
    let mutations = 0;
    const protect = async (r) => {
      if (/\bmutation\b/.test(r.request().postData() || "")) {
        mutations++;
        await r.abort();
      } else await r.continue();
    };
    await page.route("**/graphql", protect);
    await grid.locator(".item-input-btn-ok:visible").first().click();
    await page.waitForFunction(() => window.m3Valid.length > 0);
    await page.unroute("**/graphql", protect);
    result[mode] = await page.evaluate(() => ({
      validResults: window.m3Valid,
      resources: performance
        .getEntriesByType("resource")
        .filter((x) => x.name.includes("validate"))
        .map((x) => new URL(x.name).pathname),
    }));
    result[mode].mutations = mutations;
    assert.ok(result[mode].validResults.includes(false));
    assert.equal(mutations, 0);
  }
  for (const mode of ["legacy", "a2ui"]) {
    await page.goto(
      base + "/adm/share-history" + (mode === "a2ui" ? "?ui=a2ui" : ""),
    );
    const field = page.locator("input.flatpickr-input:visible").first();
    await field.waitFor();
    await field.click();
    const calendar = page.locator(".flatpickr-calendar.open");
    await calendar.waitFor();
    result[mode + "Date"] = await calendar.evaluate((e) => ({
      className: e.className,
      bootstrapDatepicker: e.matches(".datepicker.dropdown-menu"),
      stylesheet: [...document.styleSheets]
        .map((s) => s.href)
        .filter(Boolean)
        .filter((u) => u.includes("flatpickr") || u.includes("datepicker"))
        .map((u) => new URL(u).pathname),
      position: getComputedStyle(e).position,
    }));
    assert.equal(result[mode + "Date"].bootstrapDatepicker, false);
    assert.ok(
      result[mode + "Date"].stylesheet.some((x) => x.includes("flatpickr")),
    );
  }
  return result;
}
module.exports = { inputProbe, dependencies };
