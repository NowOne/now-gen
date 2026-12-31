'use strict'
const assert = require('node:assert/strict')
const { chromium } = require('playwright-core')
const { AdminPage } = require('./support.cjs')

async function run() {
  const browser = await chromium.launch({ executablePath: process.env.CHROME_PATH })
  const page = await browser.newPage({ locale: 'ko-KR', viewport: { width: 1440, height: 920 } })
  const admin = new AdminPage(page, process.env.A2UI_ORIGIN)
  const panel = page.locator('[data-widget="Tree_CmsBoard"]')
  const dialog = page.getByRole('dialog').last()
  const button = (parent, name) => parent.getByRole('button', { name, exact: true })
  const scope = dialog.getByLabel('게시판 유형', { exact: true })
  const department = dialog.getByLabel('읽는 사람', { exact: true })
  const posts = dialog.getByLabel('글쓰기 허용')
  const replies = dialog.getByLabel('댓글·답글 허용')
  const save = dialog.locator('[type=submit]')
  const title = '사내 시험 ' + Date.now()
  const edit = async () => {
    await button(button(panel, title).locator('..'), '작업').click()
    await button(dialog, '수정').click()
    await scope.waitFor()
    assert.equal(await scope.locator('option[value=PUBLIC]').count(), 0)
  }
  const submit = async () => {
    await save.click()
    await dialog.waitFor({ state: 'hidden' })
    assert.deepEqual(await page.getByRole('alert').allTextContents(), [])
  }
  page.setDefaultTimeout(10000)
  try {
    await admin.loginAs(process.env.A2UI_TEST_LOGIN, process.env.A2UI_TEST_PASSWORD)
    await admin.openMenu('cms-board')
    await button(panel, '등록').click()
    assert.equal(await scope.inputValue(), 'PUBLIC')
    await dialog.locator('#edit-boardName').fill(title)
    await scope.selectOption('STAFF_DEPT')
    assert.equal(await save.isDisabled(), true)
    await department.selectOption({ index: 1 })
    const name = await department.locator('option:checked').innerText()
    assert.ok(name.trim())
    await posts.check()
    await dialog.getByText(name + '만 읽기 · 글쓰기 가능 · 댓글과 답글 불가', { exact: true }).waitFor()
    await submit()
    await edit()
    assert.equal(await scope.inputValue(), 'STAFF_DEPT')
    await dialog.getByText(name + '만 읽기 · 글쓰기 가능 · 댓글과 답글 불가', { exact: true }).waitFor()
    assert.equal(await department.locator('option:checked').innerText(), name)
    assert.equal(await posts.isChecked(), true)
    assert.equal(await replies.isChecked(), false)
    await scope.selectOption('STAFF')
    await posts.uncheck()
    await replies.check()
    await dialog.getByText('같은 회사 재직 직원만 읽기 · 글쓰기 불가 · 댓글과 답글 가능', { exact: true }).waitFor()
    await submit()
    await edit()
    assert.equal(await scope.inputValue(), 'STAFF')
    assert.equal(await department.count(), 0)
    assert.equal(await posts.isChecked(), false)
    assert.equal(await replies.isChecked(), true)
    console.log('PASS CMS staff board permissions and preview after reopening')
  } catch (error) {
    console.error(await page.getByRole('alert').allTextContents())
    throw error
  } finally {
    await browser.close()
  }
}

run().catch(error => { console.error(error); process.exitCode = 1 })
