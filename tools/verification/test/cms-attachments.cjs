'use strict'
const assert = require('node:assert/strict')
const { chromium } = require('playwright-core')
const { AdminPage } = require('./support.cjs')

async function run() {
  const enabled = process.env.A2UI_FILES === 'true'
  const browser = await chromium.launch({ headless: true, executablePath: process.env.CHROME_PATH })
  try {
    const page = await browser.newPage({ locale: 'ko-KR' })
    page.setDefaultTimeout(9000)
    const admin = new AdminPage(page, process.env.A2UI_ORIGIN)
    await admin.loginAs(process.env.A2UI_TEST_LOGIN, process.env.A2UI_TEST_PASSWORD)
    await admin.openMenu('cms-content')
    const requests = []
    page.on('response', response => {
      if (response.url().includes('/api/attach')) requests.push(response)
    })
    await page.getByRole('button', { name: /^(새 글 쓰기|New post|등록|추가|Add|Create|New)$/ }).first().click()
    const form = page.getByRole('dialog')
    const title = form.locator('#edit-cntTitle')
    await title.fill('모듈 선택 시험')
    await form.locator('#edit-cntBody').fill('CMS 본문')
    assert.equal(await form.getByRole('button',{name:'본문 이미지',exact:true}).count(),enabled?1:0)
    assert.equal(await form.getByLabel('대표 이미지 참조').count(),0)
    const file = form.locator('input[type=file]:not([accept])')
    assert.equal(await file.count(), enabled ? 1 : 0)
    if(!enabled) {
      assert.equal(await page.getByRole('button',{name:'미디어',exact:true}).count(),0)
      await form.getByRole('button',{name:'HTML 원문'}).click()
      await form.locator('#edit-cntBody').fill('<img src="data:image/png;base64,AAAA">')
      await form.getByText('본문에서 파일 원본을 제거하세요.').waitFor()
      await form.locator('#edit-cntBody').fill('CMS 본문')
    }
    const bytes = Buffer.from('sample UTF-8 한글 파일')
    if (enabled) await file.setInputFiles({ name: 'upload.txt', mimeType: 'text/plain', buffer: bytes })
    if(enabled) await form.getByText(/upload.txt.*업로드 완료/).waitFor().catch(async e=>{throw Error((await form.locator('[role=alert]').allTextContents()).join()+e)})
    await form.locator('button[type=submit]').click()
    try {
      await form.waitFor({ state: 'hidden' })
    } catch (error) {
      throw Error('저장 실패 ' + JSON.stringify({ statuses: requests.map(r => r.status()), errors: await form.locator('[role=alert]').allTextContents() }))
    }
    assert.equal(requests.length, enabled ? 1 : 0)
    const identifiers = enabled ? await requests[0].json() : null
    await page.reload()
    await page.getByText('모듈 선택 시험', { exact: true }).first().waitFor()
    if (enabled) {
      assert.equal(requests[0].status(), 201)
      const { itemOid } = identifiers
      assert.match(itemOid, /^[a-zA-Z0-9_-]+$/)
      const response = await page.request.get(admin.origin + '/api/attach/download/' + itemOid)
      assert.equal(response.status(), 200)
      assert.deepEqual(await response.body(), bytes)
    }
  } finally { await browser.close() }
}
run().catch(error => { console.error(error.message); process.exitCode = 1 })
