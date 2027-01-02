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
    const current = async () => (await (await page.request.get(admin.origin + '/adm/api/notices')).json()).find(item => item.eventId === 'live')
    assert.equal((await current()).receipt.readAt ?? null, null)
    await message.click()
    await page.getByText('본문', { exact: true }).waitFor()
    const opened = await current()
    assert.ok(opened.receipt.readAt)
    assert.equal(opened.receipt.ackAt ?? null, null)
    await page.getByRole('button', { name: /^(확인|Confirm)$/ }).click()
    await page.getByText(/기한 내 확인|Confirmed on time/).waitFor()
    const ack = await current()
    assert.ok(ack.receipt.ackAt && ack.receipt.ackAt <= ack.receipt.ackDueAt)
    assert.equal(ack.receipt.readAt, opened.receipt.readAt)
    const again = waitInbox()
    await page.reload()
    await again
    assert.equal((await readSettings()).OPTIONAL, false)
    assert.equal((await current()).receipt.ackAt, ack.receipt.ackAt)
    await button.click()
    await page.getByRole('button', { name: /확인 대기|Awaiting confirmation/ }).click()
    await page.getByText(/확인 대기 중인 알림이 없습니다|No pending confirmations/).waitFor()
    await page.getByRole('button', { name: /최근 알림|Recent/ }).click()
    await message.waitFor()
    assert.equal(await message.count(), 1)
  } finally { await browser.close() }
}
run().catch(error => { console.error(error.message); process.exitCode = 1 })
