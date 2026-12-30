"use strict";
const { chromium } = require("playwright-core");
const assert = require("node:assert/strict");
const { inputProbe, dependencies } = require("./input-probe.cjs");
const { themeProbe, languageProbe } = require("./theme-probe.cjs");
const fs = require("node:fs");
const path = require("node:path");
const [base, variant, output] = process.argv.slice(2);
assert.match(base, /^http:\/\/127\.0\.0\.1:\d+(?:\/nowjs-check)?$/);
const result = {};
const save = () =>
  fs.writeFileSync(
    path.join(output, variant + ".json"),
    JSON.stringify(result, null, 2),
  );
const rootSelector = "#nowjs-department-users";
async function login(page) {
  await page.goto(base + "/adm");
  const form = page.locator("#signin-form");
  await form.locator("input[type=text]").fill(process.env.ADMIN_LOGIN);
  await form.locator("input[type=password]").fill(process.env.ADMIN_PASSWORD);
  await form.locator("[type=submit]").first().click();
  await page.waitForURL(
    (url) =>
      url.pathname.replace(/\/$/, "") === new URL(base + "/adm").pathname,
  );
}
async function shell(page) {
  return page.locator(".app-header").evaluate((e) => {
    const s = getComputedStyle(e);
    return [s.color, s.backgroundColor, s.fontFamily, s.padding, s.position];
  });
}
async function fonts(page) {
  const cdp = await page.context().newCDPSession(page);
  await cdp.send("DOM.enable");
  await cdp.send("CSS.enable");
  await page.evaluate(() => {
    const probe = document.createElement("span");
    probe.id = "m3-font-test";
    probe.textContent = "Кириллица ӁѢ";
    document.querySelector("#nowjs-department-users").append(probe);
  });
  await page.evaluate(() => document.fonts.ready);
  const { root } = await cdp.send("DOM.getDocument");
  const { nodeId } = await cdp.send("DOM.querySelector", {
    nodeId: root.nodeId,
    selector: "#m3-font-test",
  });
  const r = await cdp.send("CSS.getPlatformFontsForNode", { nodeId });
  await page.locator("#m3-font-test").evaluate((e) => e.remove());
  await cdp.detach();
  return r.fonts.map(({ familyName, isCustomFont }) => ({
    familyName,
    isCustomFont,
  }));
}
(async () => {
  const browser = await chromium.launch({
    executablePath: process.env.CHROME_PATH,
    headless: true,
  });
  try {
    if (variant === "root") {
      const page = await browser.newPage({
        viewport: { width: 1280, height: 850 },
        locale: "ko-KR",
      });
      page.setDefaultTimeout(12000);
      result.dependencies = await dependencies(page, base, login);
      save();
      await page.close();
      return;
    }
    for (const width of [390, 1280]) {
      const page = await browser.newPage({
        viewport: { width, height: 850 },
        locale: "ko-KR",
        timezoneId: "Asia/Seoul",
      });
      page.setDefaultTimeout(12000);
      const requests = [];
      page.on("response", (r) => {
        const u = new URL(r.url());
        if (
          u.origin === new URL(base).origin &&
          (u.pathname.match(/\.woff2?$/) ||
            u.pathname.includes("datepicker") ||
            u.pathname.includes("flatpickr") ||
            u.pathname.includes("validate"))
        )
          requests.push({ path: u.pathname, status: r.status() });
      });
      await login(page);
      await page.goto(base + "/adm/hr-dept-user");
      await page.waitForLoadState("networkidle");
      const before = await shell(page);
      await page.screenshot({ path: path.join(output, `legacy-${width}.png`) });
      const firstResources = await page.evaluate(() =>
        performance
          .getEntriesByType("resource")
          .filter(
            (e) =>
              e.name.includes("bootstrap-icons") && e.name.includes("woff"),
          )
          .map((e) => ({
            path: new URL(e.name).pathname,
            size: e.transferSize,
          })),
      );
      await page.goto(base + "/adm/hr-dept-user?nowJsApp=true");
      const root = page.locator(rootSelector);
      const select = root.getByLabel("부서", { exact: true });
      await select
        .locator("option", { hasText: "연구소" })
        .waitFor({ state: "attached" });
      await select.selectOption({ label: "연구소" });
      await root.getByText("조회 결과 6명", { exact: true }).waitFor();
      const after = await shell(page);
      assert.deepEqual(after, before);
      const bounds = await root.evaluate((e) => ({
        width: e.clientWidth,
        scroll: e.scrollWidth,
        rect: e.getBoundingClientRect().width,
      }));
      assert.ok(bounds.scroll <= bounds.width + 1);
      const font = await fonts(page);
      const icon = await page.evaluate(async () => {
        const icon = document.querySelector(".bi");
        if (!icon) return null;
        await document.fonts.ready;
        return {
          family: getComputedStyle(icon, "::before").fontFamily,
          resources: performance
            .getEntriesByType("resource")
            .filter(
              (e) =>
                e.name.includes("bootstrap-icons") && e.name.includes("woff"),
            )
            .map((e) => ({
              path: new URL(e.name).pathname,
              size: e.transferSize,
            })),
        };
      });
      await page.screenshot({ path: path.join(output, `app-${width}.png`) });
      result[width] = {
        bounds,
        firstResources,
        font,
        icon,
        requests,
        unchanged: true,
      };
      save();
      const help = root.getByRole("button", { name: "도움말", exact: true });
      assert.equal(await help.count(), 1);
      await help.focus();
      await help.click();
      const dialog = page.locator("dialog[data-nowjs-dialog]");
      await dialog.waitFor({ state: "visible" });
      assert.equal(
        await dialog.evaluate((e) => e.parentElement === document.body),
        true,
      );
      const box = await dialog.boundingBox();
      assert.ok(box.width <= width && box.x >= 0);
      await page.screenshot({ path: path.join(output, `dialog-${width}.png`) });
      await page.keyboard.press("Escape");
      await dialog.waitFor({ state: "hidden" });
      assert.equal(
        await help.evaluate((e) => e === document.activeElement),
        true,
      );
      assert.ok(icon && icon.family.includes("bootstrap-icons"));
      const fallback = await page.request.get(
        base +
          "/webjars/nowjs/2.0.0/base/extlib/css/fonts/bootstrap-icons.woff",
      );
      result[width].fallback = { http: fallback.status() };
      await fallback.dispose();
      assert.equal(
        requests.filter((r) => r.path.includes("source-sans-3-cyrillic"))
          .length,
        0,
      );
      assert.ok(font.every((f) => !f.isCustomFont));
      await help.click();
      await dialog.waitFor({ state: "visible" });
      await page.evaluate(() =>
        window.dispatchEvent(
          new PageTransitionEvent("pagehide", { persisted: true }),
        ),
      );
      await dialog.waitFor({ state: "hidden" });
      assert.equal(
        await dialog.evaluate((e) => e.parentElement?.id),
        "nowjs-department-users",
      );
      await page.evaluate(() =>
        window.dispatchEvent(
          new PageTransitionEvent("pageshow", { persisted: true }),
        ),
      );
      await select
        .locator("option", { hasText: "연구소" })
        .waitFor({ state: "attached" });
      await help.click();
      await dialog.waitFor({ state: "visible" });
      await page.keyboard.press("Escape");
      await dialog.waitFor({ state: "hidden" });
      result[width].dialog = {
        outside: true,
        focusRestored: true,
        withinViewport: true,
        remounted: true,
      };
      save();
      if (process.env.M3_INPUT === "true" && width === 1280) {
        result.theme = await themeProbe(page, root, true);
        result.language = await languageProbe(page, root);
        result.input = await inputProbe(page, root);
        save();
      }
      await page.close();
    }
  } finally {
    await browser.close();
  }
})().catch((e) => {
  console.error(
    e.name,
    e.stack
      ?.split("\n")
      .find((l) => l.includes("probe.cjs"))
      ?.match(/probe.cjs:\d+/)?.[0],
  );
  process.exitCode = 1;
});
