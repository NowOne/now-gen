'use strict'
const assert = require('node:assert/strict')
const { chromium } = require('playwright-core')
const { AdminPage } = require('./support.cjs')

async function run() {
  const browser = await chromium.launch({ headless: true, executablePath: process.env.CHROME_PATH })
  try {
    const page = await browser.newPage({ locale: 'ko-KR' })
    page.setDefaultTimeout(9000)
    const admin = new AdminPage(page, process.env.A2UI_ORIGIN)
    await admin.loginAs(process.env.A2UI_TEST_LOGIN, process.env.A2UI_TEST_PASSWORD)
    const editor = page.getByRole('dialog')
    const title = editor.locator('#edit-cntTitle')
    const body = editor.locator('#edit-cntBody')
    const target = { page: 'cms-content', model: 'CmsContent', schema: '1', oid: 'e2eNotice', version: 'e2eDraft' }
    const saves = []
    const restores = []
    page.on('request', request => {
      if (request.url().endsWith('/adm/api/drafts/save')) saves.push(request.postDataJSON())
      if (request.url().endsWith('/adm/api/drafts/restore')) restores.push(request.postDataJSON())
    })
    const open = async () => {
      await admin.openMenu('cms-content')
      const row = page.locator('.records tbody tr[data-oid="e2eNotice"]')
      await row.getByRole('button', { name: '수정' }).click()
      await title.waitFor()
      await editor.getByRole('button',{name:'HTML 원문'}).click()
      await editor.getByRole('button', { name: '임시 저장', exact: true }).waitFor()
      return { cntTitle: await title.inputValue(), cntBody: await body.inputValue() }
    }
    const close = async () => {
      page.once('dialog', dialog => dialog.accept())
      await page.keyboard.press('Escape')
      await editor.waitFor({ state: 'hidden' })
    }
    const initial = await open()
    const restore = async (revision, values) => {
      // 매번 새 문서에서 편집을 연다. 복원 전에는 DB의 업무 원문만 보여야 한다.
      assert.deepEqual(await open(), initial)
      await editor.getByRole('button', { name: '초안 복원' }).click()
      await editor.getByText('임시 저장됨 · v' + revision, { exact: true }).waitFor()
      assert.deepEqual({ cntTitle: await title.inputValue(), cntBody: await body.inputValue() }, values)
      assert.equal(restores.length, revision)
      assert.deepEqual(restores.at(-1).target, target)
      assert.equal(restores.at(-1).revision, revision)
    }
    const manual = { cntTitle: '수동 임시 제목', cntBody: '수동 임시 본문' }
    await title.fill(manual.cntTitle)
    await body.fill(manual.cntBody)
    await editor.getByRole('button', { name: '임시 저장', exact: true }).click()
    await editor.getByText('임시 저장됨 · v1', { exact: true }).waitFor()
    assert.deepEqual(saves, [{ target, automatic: false, revision: 0, values: manual }])
    await close()
    await restore(1, manual)

    const automatic = { cntTitle: '자동 임시 제목', cntBody: '자동 임시 본문' }
    await title.fill(automatic.cntTitle)
    await body.fill(automatic.cntBody)
    await editor.getByText('임시 저장됨 · v2', { exact: true }).waitFor()
    assert.equal(saves.length, 2)
    assert.ok(restores[0].id)
    assert.deepEqual(saves[1], { target, automatic: true, id: restores[0].id, revision: 1, values: automatic })
    await close()
    await restore(2, automatic)
    assert.equal(restores[1].id, restores[0].id)
    await close()
    assert.equal(saves.length, 2)
  } finally {
    await browser.close()
  }
}
run().catch(error => { console.error(error.message); process.exitCode = 1 })
