"use strict";
const assert = require("node:assert/strict");

function luminance(rgb) {
  const [r, g, b] = rgb
    .match(/\d+/g)
    .slice(0, 3)
    .map((value) => {
      const channel = Number(value) / 255;
      return channel <= 0.04045
        ? channel / 12.92
        : ((channel + 0.055) / 1.055) ** 2.4;
    });
  return r * 0.2126 + g * 0.7152 + b * 0.0722;
}
function contrast(a, b) {
  const [light, dark] = [luminance(a), luminance(b)].sort((x, y) => y - x);
  return (light + 0.05) / (dark + 0.05);
}

async function themeProbe(page, root, hosted) {
  const result = [];
  const control = root.locator("select");
  const help = root.locator("button[data-help]");
  const dialog = page.locator("dialog[data-nowjs-dialog]");
  for (const os of ["light", "dark"]) {
    await page.emulateMedia({ colorScheme: os });
    for (const theme of hosted ? ["light", "dark"] : [null]) {
      if (hosted) {
        await page.waitForTimeout(250);
        await page.evaluate((value) => {
          const toggle = document.querySelector("#themeChangerSwitch");
          toggle.checked = value === "dark";
          toggle.dispatchEvent(new Event("change", { bubbles: true }));
        }, theme);
        await page.waitForFunction(
          (value) => document.documentElement.dataset.bsTheme === value,
          theme,
        );
      }
      await page.keyboard.press("Tab");
      await control.focus();
      const entry = await root.evaluate((element) => {
        const field = getComputedStyle(element.querySelector("select"));
        return {
          host: document.documentElement.dataset.bsTheme ?? null,
          os: matchMedia("(prefers-color-scheme: dark)").matches
            ? "dark"
            : "light",
          title: getComputedStyle(element.querySelector("h1")).color,
          background: document.documentElement.dataset.bsTheme
            ? getComputedStyle(document.body).backgroundColor
            : field.backgroundColor,
          outline: field.outlineColor,
          outlineStyle: field.outlineStyle,
        };
      });
      assert.equal(entry.host, theme);
      assert.equal(entry.os, os);
      entry.titleContrast = contrast(entry.title, entry.background);
      entry.outlineContrast = contrast(entry.outline, entry.background);
      await help.click();
      await dialog.waitFor({ state: "visible" });
      await page.keyboard.press("Tab");
      await dialog.locator("button").focus();
      const colors = await dialog.evaluate((element) => ({
        background: getComputedStyle(element).backgroundColor,
        text: getComputedStyle(element.querySelector("h2")).color,
        outline: getComputedStyle(element.querySelector("button")).outlineColor,
        outlineStyle: getComputedStyle(element.querySelector("button"))
          .outlineStyle,
      }));
      entry.dialogContrast = contrast(colors.text, colors.background);
      entry.dialogOutlineContrast = contrast(colors.outline, colors.background);
      await page.keyboard.press("Escape");
      await dialog.waitFor({ state: "hidden" });
      result.push(entry);
      assert.ok(
        entry.titleContrast >= 4.5,
        `title contrast ${theme}/${os}: ${entry.titleContrast}`,
      );
      assert.equal(entry.outlineStyle, "solid");
      assert.ok(
        entry.outlineContrast >= 3,
        `focus contrast ${theme}/${os}: ${entry.outlineContrast}`,
      );
      assert.ok(
        entry.dialogContrast >= 4.5,
        `dialog contrast ${theme}/${os}: ${entry.dialogContrast}`,
      );
      assert.equal(colors.outlineStyle, "solid");
      assert.ok(
        entry.dialogOutlineContrast >= 3,
        `dialog focus contrast ${theme}/${os}: ${entry.dialogOutlineContrast}`,
      );
    }
  }
  if (hosted) {
    await page.emulateMedia({ colorScheme: "light" });
    await page.evaluate(() => {
      const toggle = document.querySelector("#themeChangerSwitch");
      toggle.checked = false;
      toggle.dispatchEvent(new Event("change", { bubbles: true }));
    });
  }
  return result;
}

async function languageProbe(page, root) {
  const selected = await root.locator("select").inputValue();
  const job = await root.locator("input").inputValue();
  const rows = await root.locator("tbody tr").allTextContents();
  assert.equal(
    await page
      .getByRole("region", { name: "부서 사용자 표본", exact: true })
      .count(),
    1,
  );
  await page.evaluate(() => window.i18next.changeLanguage("en"));
  await page
    .getByRole("region", { name: "Department user sample", exact: true })
    .waitFor();
  assert.equal(
    await root
      .getByRole("form", { name: "Department user search", exact: true })
      .count(),
    1,
  );
  assert.equal(
    await root.getByRole("table", { name: "Dept User", exact: true }).count(),
    1,
  );
  assert.equal(await root.locator("select").inputValue(), selected);
  assert.equal(await root.locator("input").inputValue(), job);
  assert.deepEqual(await root.locator("tbody tr").allTextContents(), rows);
  await page.evaluate(() => window.i18next.changeLanguage("ko"));
  await page
    .getByRole("region", { name: "부서 사용자 표본", exact: true })
    .waitFor();
  return { ko: true, en: true, retained: true };
}

module.exports = { themeProbe, languageProbe };
