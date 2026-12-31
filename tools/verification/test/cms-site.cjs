'use strict'
const assert = require('node:assert/strict')
const { chromium } = require('playwright-core')

async function run() {
  const browser = await chromium.launch({ executablePath: process.env.CHROME_PATH })
  try {
    const page = await browser.newPage()
    page.setDefaultTimeout(5000)
    const root = process.env.A2UI_ORIGIN + '/site'
    async function fits() {
      assert.equal(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth), true, page.url())
    }
    for (const width of [1280, 320]) {
      await page.setViewportSize({ width, height: 760 })
      await page.goto(root)
      await fits()
      await page.getByRole('link', {name:'공지사항',exact:true}).click()
      await page.getByText('다음').focus()
      await page.keyboard.press('Enter')
      await page.waitForURL('**/notices?page=2')
      await fits()
      await page.locator('.story').click()
      await fits()
      assert.equal(await page.locator('article td').count(),30)
      assert.equal(await page.locator('article script,article [onerror],article [href^=javascript]').count(),0)
      assert.equal(await page.getByText('참조').getAttribute('href'),'https://example.org')
      await page.getByText('목록으로').click()
      assert.match(page.url(),/page=2#entry-/)
      assert.ok(await page.locator(':target').isVisible())
      await page.getByText('이전').click()
      await page.getByText('공개 공지').click()
      await page.getByText('공개 본문').waitFor()
      await page.goto(root+'/news')
      await fits()
      await page.locator('.news .story').click()
      await fits()
      await page.goto(root+'/pages/story15')
      await fits()
      await page.goto(root+'/faq')
      await page.locator('summary').focus()
      await page.keyboard.press('Enter')
      await page.locator('details[open] table').waitFor()
      await fits()
    }
  } finally { await browser.close() }
}
run().catch(error => {console.error(error); process.exitCode=1})
