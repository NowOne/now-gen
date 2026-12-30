'use strict'
const assert = require('node:assert/strict')
const { chromium } = require('playwright-core')
const { AdminPage } = require('./support.cjs')

async function run() {
  const browser = await chromium.launch({ headless: true, executablePath: process.env.CHROME_PATH })
  try {
    const page = await browser.newPage()
    page.setDefaultTimeout(15000)
    const admin = new AdminPage(page, process.env.A2UI_ORIGIN)
    await admin.loginAs(process.env.A2UI_TEST_LOGIN, process.env.A2UI_TEST_PASSWORD)
    const waitInbox = () => page.waitForResponse(response =>
      response.url().endsWith('/adm/api/notices') && response.status() === 200)
    const first = waitInbox()
    await admin.openMenu('hr-dept-user')
    await first
    const settings = admin.origin + '/adm/api/notices/preferences'
    const readSettings = async () => {
      const response = await page.request.get(settings)
      assert.equal(response.status(), 200)
      return response.json()
    }
    assert.deepEqual(await readSettings(), { NORMAL: true, OPTIONAL: true, CRITICAL: true, REQUIRED: true })
    const response = await page.request.put(settings + '?level=OPTIONAL&enabled=false', {
      headers: { ...admin.headers, "X-Requested-With": "XMLHttpRequest" }
    })
    assert.equal(response.status(), 200)
    assert.equal((await readSettings()).OPTIONAL, false)
    const button = page.getByRole('button', { name: /알림함|Notifications/ })
    await button.click()
    const message = page.getByText('실시간 알림 시험', { exact: true })
    const live = waitInbox()
    console.log('READY')
    await live
    await message.waitFor()
    assert.equal(await message.count(), 1)
    const again = waitInbox()
    await page.reload()
    await again
    assert.equal((await readSettings()).OPTIONAL, false)
    await button.click()
    await message.waitFor()
    assert.equal(await message.count(), 1)
  } finally { await browser.close() }
}
run().catch(error => { console.error(error.message); process.exitCode = 1 })
