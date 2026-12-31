'use strict'
const assert = require('node:assert/strict')
const { chromium } = require('playwright-core')
const { AdminPage } = require('./support.cjs')
const operations = require('../../../ui/runtime/src/data/operations.json')

async function session(browser, login, password) {
  const page = await browser.newPage({ locale: 'ko-KR', timezoneId: 'Asia/Seoul' })
  page.setDefaultTimeout(7000)
  const admin = new AdminPage(page, process.env.A2UI_ORIGIN)
  await admin.loginAs(login, password)
  const dialog = page.getByRole('dialog')
  const button = name => dialog.getByRole('button', { name, exact: true })
  const text = value => dialog.getByText(value, { exact: true }).waitFor()
  async function open(id) {
    await admin.openMenu('cms-content')
    const row = page.locator('.records tbody tr[data-oid="' + id + '"]')
    await row.getByRole('button', { name: '작업' }).click()
    await button('발행 관리').click()
    await text('현재 공개본')
  }
  async function schedule(version) {
    const input = dialog.getByLabel('예약 일시 (Asia/Seoul)')
    await input.fill('2099-01-01T10:30')
    await button('예약하기').click()
    await dialog.getByText(new RegExp('버전 ' + version + ' · .*2099.*Asia/Seoul')).waitFor()
    await button('예약 확정').click()
    await text('발행을 예약했습니다.')
    await text('예약 대상 · 버전 ' + version)
  }
  return { admin, open, button, text, schedule }
}

async function run() {
  const browser = await chromium.launch({ headless: true, executablePath: process.env.CHROME_PATH })
  try {
    const author = await session(browser, process.env.A2UI_TEST_LOGIN, process.env.A2UI_TEST_PASSWORD)
    const { admin, open, button, text, schedule } = author
    await open('e2eNotice')
    if (!process.env.A2UI_REVIEWER) {
      await text('이 회사는 예약 처리가 꺼져 있어 발행을 예약할 수 없습니다.')
      assert.equal(await button('예약하기').count(), 0)
      await assert.rejects(admin.query(operations.scheduleCmsContentPubEvent, {
        cntOid: 'e2eNotice', draftRevOid: 'e2eDraft', scheduledTime: Date.parse('2099-01-01T10:30:00+09:00')
      }), /GRAPHQL/)
      return
    }

    await text('버전 2')
    await text('버전 3 · 수정본 있음')
    assert.equal(await button('검토 요청').count(), 0)
    await schedule(3)
    await open('e2eNotice')
    await button('예약 취소').click()
    await text('예약을 취소했습니다. 현재 공개본은 유지됩니다.')
    await text('버전 2')
    await button('지금 게시').click()
    await text('지금 게시했습니다.')
    await open('e2eNotice')
    await button('게시 중단').click()
    await text('버전 3의 공개를 중단합니다. 이력과 작업본은 유지됩니다.')
    await button('중단 확정').click()
    await text('게시를 중단했습니다.')
    await open('e2eNotice')
    await text('없음')
    assert.equal(await button('게시 중단').count(), 0)

    await open('e2eReview')
    assert.equal(await button('지금 게시').count(), 0)
    await schedule(1)
    await text('검토 요청이 필요합니다. 다른 담당자가 승인해야 예약한 버전이 공개됩니다.')
    await button('검토 요청').click()
    await text('검토를 요청했습니다.')
    await open('e2eReview')
    await text('검토 승인을 기다리고 있어 공개되지 않습니다.')
    assert.equal(await button('승인').count(), 0)
    await assert.rejects(admin.query(operations.approveReviewCmsContent, {
      request: { cntOid: 'e2eReview' }
    }), /GRAPHQL/)

    const reviewer = await session(browser, process.env.A2UI_REVIEWER, process.env.A2UI_REVIEWER_PASSWORD)
    await reviewer.open('e2eReview')
    await reviewer.button('승인').click()
    await reviewer.text('승인했습니다.')
    await open('e2eReview')
    await text('승인 완료 · 예약 발행 대기')
    await text('없음')
  } finally { await browser.close() }
}
run().catch(error => { console.error(error.message); process.exitCode = 1 })
