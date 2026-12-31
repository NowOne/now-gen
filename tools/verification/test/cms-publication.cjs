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
  return { admin, open, button, text, schedule, page }
}

async function run() {
  const browser = await chromium.launch({ headless: true, executablePath: process.env.CHROME_PATH })
  try {
    const author = await session(browser, process.env.A2UI_TEST_LOGIN, process.env.A2UI_TEST_PASSWORD)
    const { admin, open, button, text, schedule, page } = author
    const notice = page.locator('tr[data-oid="e2eNotice"]')
    const click = (scope,name)=>scope.getByRole('button',{name,exact:true}).click()
    const list = async (view='',title='',board='')=>(await admin.query(operations.listCmsPosts,
      {view,title,board,kind:'',page:0,size:10})).cmsContent.result
    await page.locator('[data-surface=cms-content]').waitFor()
    await notice.getByText('관리자',{exact:true}).waitFor()
    await page.getByRole('button',{name:'새 글 쓰기',exact:true}).press('Enter')
    await page.locator('#edit-cntTitle').waitFor()
    await page.keyboard.press('Escape')
    await admin.openMenu('cms-content')
    await notice.getByText('발행됨 · 수정본 있음').waitFor()
    assert.equal((await list('PUBLISHED','공지')).totalCount,1)
    assert.equal((await list('','%')).totalCount,0)
    assert.equal((await list('','','unknown')).totalCount,0)
    await page.getByRole('searchbox').first().fill('없는 제목')
    await page.getByRole('searchbox').first().press('Enter')
    await click(page,'필터 초기화')
    await notice.locator('.text-link').press('Enter')
    await page.locator('#edit-cntTitle').waitFor()
    await page.keyboard.press('Escape')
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
    await admin.openMenu('cms-content')
    assert.equal((await list('SCHEDULED')).totalCount,1)
    await click(notice,'작업')
    await button('발행 내역').click()
    await page.locator('[data-widget=GridModal_CmsContentPubEvent] tr[data-oid]').first().waitFor()
    await page.keyboard.press('Escape')
    await click(notice,'작업')
    await button('글 복사').click()
    const form = page.getByRole('dialog')
    await form.locator('#edit-cntTitle').fill('별도 사본')
    assert.match(await form.locator('#edit-cntBody').inputValue(),/초안/)
    await form.locator('button[type=submit]').click()
    await form.waitFor({state:'hidden'})
    const draft = (await list('DRAFT','별도 사본')).list[0]
    assert.notEqual(draft.oid,'e2eNotice')
    assert.equal(draft.publication.liveRevOid,null)
    assert.equal(draft.publication.event,null)
    await click(page.locator('tr').filter({hasText:'별도 사본'}),'휴지통으로 이동')
    await button('이동 확정').click()
    await page.getByText(/휴지통으로 이동했습니다/).waitFor()
    assert.equal((await list('TRASH','별도 사본')).totalCount,1)
    assert.equal((await list('','별도 사본')).totalCount,0)
    await click(notice,'예약 취소')
    await page.getByText(/예약을 취소했습니다/).waitFor()
    assert.equal((await list('SCHEDULED')).totalCount,0)
    assert.equal((await list('PUBLISHED')).list[0].publication.liveRevOid,'e2eLive')
    await open('e2eNotice')
    await text('버전 2')
    await button('지금 게시').click()
    await text('지금 게시했습니다.')
    await admin.openMenu('cms-content')
    await click(notice,'게시 중단')
    await button('중단 확정').click()
    await page.getByText(/게시를 중단했습니다/).waitFor()
    assert.equal((await list('PUBLISHED')).totalCount,0)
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
