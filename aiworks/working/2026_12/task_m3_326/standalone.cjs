"use strict";
const { chromium } = require("playwright-core");
const { spawn } = require("node:child_process");
const fs = require("node:fs");
const assert = require("node:assert/strict");
const path = require("node:path");
const { themeProbe } = require("./theme-probe.cjs");
const output = process.argv[2];
const server = spawn(
  process.execPath,
  [
    "node_modules/vite/bin/vite.js",
    "--host",
    "127.0.0.1",
    "--port",
    "5186",
    "--strictPort",
  ],
  { cwd: "now-ui/now-js", stdio: "ignore" },
);
(async () => {
  let browser;
  try {
    for (let i = 0; i < 60; i++) {
      try {
        if ((await fetch("http://127.0.0.1:5186")).ok) break;
      } catch {}
      await new Promise((r) => setTimeout(r, 250));
    }
    browser = await chromium.launch({
      executablePath: process.env.CHROME_PATH,
      headless: true,
    });
    const page = await browser.newPage({
      locale: "ko-KR",
      viewport: { width: 390, height: 844 },
    });
    page.setDefaultTimeout(12000);
    await page.goto("http://127.0.0.1:5186");
    const root = page.locator("#nowjs-department-users"),
      select = root.locator("select"),
      job = root.locator("input"),
      submit = root.locator("button[type=submit]");
    await select
      .locator("option", { hasText: "연구소" })
      .waitFor({ state: "attached" });
    assert.equal(await page.evaluate(() => typeof window.jQuery), "undefined");
    assert.equal(await job.evaluate((e) => e.readOnly), true);
    await submit.click();
    await root.getByText("부서를 선택해 주세요.", { exact: true }).waitFor();
    assert.equal(await select.getAttribute("aria-invalid"), "true");
    await select.selectOption({ label: "연구소" });
    await root.getByText("조회 결과 6명", { exact: true }).waitFor();
    await job.dispatchEvent("compositionstart", { data: "ㅎ" });
    await job.fill("joboid05");
    await root.locator("form").dispatchEvent("submit");
    assert.equal(await root.locator("tbody tr").count(), 6);
    await job.dispatchEvent("compositionend", { data: "한" });
    await submit.click();
    await root.getByText("조회 결과 1명", { exact: true }).waitFor();
    await job.fill("");
    await submit.click();
    await root.getByText("조회 결과 6명", { exact: true }).waitFor();
    await job.focus();
    const cdp = await page.context().newCDPSession(page);
    await cdp.send("Input.imeSetComposition", {
      text: "한",
      selectionStart: 1,
      selectionEnd: 1,
    });
    await page.keyboard.press("Enter");
    assert.equal(await root.locator("tbody tr").count(), 6);
    await cdp.send("Input.insertText", { text: "한" });
    await cdp.detach();
    await job.fill("missing");
    await submit.click();
    await root.getByText("조회 결과가 없습니다.", { exact: true }).waitFor();
    const theme = await themeProbe(page, root, false);
    await page
      .getByRole("main", { name: "부서 사용자 표본", exact: true })
      .waitFor();
    await page.evaluate(() => sessionStorage.setItem("selectedLang", "en"));
    await page.reload();
    await page
      .getByRole("main", { name: "Department user sample", exact: true })
      .waitFor();
    assert.equal(await page.locator("html").getAttribute("lang"), "en");
    fs.writeFileSync(
      path.join(output, "standalone.json"),
      JSON.stringify(
        {
          jquery: false,
          required: true,
          readOnly: true,
          compositionRows: 6,
          cdpImeEnterRows: 6,
          committedRows: 1,
          empty: true,
          theme,
          language: true,
        },
        null,
        2,
      ),
    );
  } finally {
    if (browser) await browser.close();
    server.kill();
  }
})().catch((e) => {
  console.error(
    e.name,
    e.stack
      ?.split("\n")
      .find((l) => l.includes("standalone.cjs"))
      ?.match(/standalone.cjs:\d+/)?.[0],
  );
  process.exitCode = 1;
});
