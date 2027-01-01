'use strict'
// 시험 원고와 파일은 로그인 전에 준비한다. 저장·게시와 검토, 주소 확인은 브라우저의 사용자 동작만 사용한다.
const assert = require('node:assert/strict')
const fs = require('node:fs/promises')
const path = require('node:path')
const { createHash } = require('node:crypto')
const { chromium } = require('playwright-core')
const { AdminPage } = require('./support.cjs')
const origin = process.env.A2UI_ORIGIN
const directory = process.env.ACCEPT_EVIDENCE
const restored = process.env.ACCEPT_RESTORED === 'true'
const file = name => path.join(directory, name)
const json = (name, value) => fs.writeFile(file(name), JSON.stringify(value, null, 2) + '\n')
const hash = buffer => createHash('sha256').update(buffer).digest('hex')
const button = (scope, name) => scope.getByRole('button', { name, exact: true })
const click = (scope, name) => button(scope, name).click()
const row = (page, text) => page.locator('.records tbody tr').filter({ hasText: text })
const shot = (page, name) => page.screenshot({
  path: file(name + '.png'), animations: 'disabled', fullPage: true,
  mask: [page.locator('input[type=password],#signin-form,.user-menu,.user-panel,[data-account]')]
})
const elapsed = start => Number(((performance.now() - start) / 1000).toFixed(2))
const report = { steps: [] }
const step = async name => {
  report.steps.push({ name, at: new Date().toISOString() })
  await json(restored ? 'restore.json' : 'editor.json', report)
}

async function session(browser, reviewer = false) {
  const context = await browser.newContext({ locale: 'ko-KR', timezoneId: 'Asia/Seoul', viewport: { width: 1440, height: 940 } })
  const page = await context.newPage()
  page.setDefaultTimeout(12000)
  const admin = new AdminPage(page, origin)
  const env = process.env
  await admin.loginAs(reviewer ? env.A2UI_REVIEWER : env.A2UI_TEST_LOGIN,
    reviewer ? env.A2UI_REVIEWER_PASSWORD : env.A2UI_TEST_PASSWORD)
  await admin.openMenu('cms-content')
  await button(page, '새 글 쓰기').waitFor()
  return { page, admin }
}

async function materials(browser) {
  const page = await browser.newPage({ viewport: { width: 640, height: 300 } })
  const make = async (name, label, color) => {
    await page.setContent('<html lang="ko"><meta charset="utf-8"><body style="margin:0;color:white;' +
      'background:linear-gradient(125deg,' + color + ',#16273e);font:32px sans-serif;padding:60px">' +
      '<div style="font-size:18px;letter-spacing:4px">지역 소식</div><p>' + label + '</p></body></html>')
    return { name: name + '.png', mimeType: 'image/png', buffer: await page.screenshot() }
  }
  const cover = await make('hall', '문화관 이용 안내', '#08536c')
  const body = await make('garden', '야외 정원 산책로', '#235347')
  const next = await make('night', '야간 개장 안내', '#503984')
  await page.setContent('<html lang="ko"><meta charset="utf-8"><h1>문화관 안내</h1><p>매주 토요일 야외 정원을 엽니다.</p></html>')
  const attachment = { name: 'guide.pdf', mimeType: 'application/pdf', buffer: await page.pdf() }
  await page.close()
  return { cover, body, next, attachment }
}

async function createBoard({ page, admin }) {
  await admin.openMenu('cms-board')
  const tree = page.locator('[data-widget="Tree_CmsBoard"]')
  await click(tree, '등록')
  const form = page.getByRole('dialog').last()
  await form.locator('#edit-boardName').fill('문화관 소식')
  assert.equal(await form.locator('#edit-boardScope').inputValue(), 'PUBLIC')
  await form.locator('#edit-boardSlug').fill('culture-hall')
  await form.locator('[type=submit]').click()
  await form.waitFor({ state: 'hidden' })
  await button(tree, '문화관 소식').waitFor()
  await shot(page, '01-board')
  await admin.openMenu('cms-content')
}

async function compose(page, text, body, board) {
  await button(page, '새 글 쓰기').press('Enter')
  if (board) await page.locator('#edit-boardOid').selectOption(board)
  else await page.locator('#edit-cntType').selectOption('PAGE')
  await page.locator('#edit-cntTitle').fill(text)
  await page.locator('#edit-cntBody').fill(body)
  await page.getByLabel('대표 주소 경로').waitFor()
}

async function pick(page, label, image) {
  const picker = page.waitForEvent('filechooser')
  await click(page, label)
  await (await picker).setFiles(image)
}

async function attach(page, assets) {
  await page.getByLabel('소식', { exact: true }).check()
  await pick(page, '본문 이미지', assets.body)
  await page.getByLabel('대체 텍스트').fill('정원 산책로')
  await pick(page, '대표 이미지 선택', assets.cover)
  await page.getByText(/hall.png.*업로드 완료/).waitFor()
  await page.getByLabel('첨부 파일').setInputFiles(assets.attachment)
  await page.getByText(/guide.pdf.*업로드 완료/).waitFor()
  await page.getByLabel(/게시 시 이미지/).check()
}

async function draft(page, title, content) {
  await page.getByText(/임시 저장됨 · v\d+/).waitFor({ timeout: 24000 })
  page.once('dialog', dialog => dialog.accept())
  await click(page, '목록')
  await click(page, '새 글 쓰기')
  await page.getByRole('button', { name: /초안 복원/ }).first().click()
  await page.getByText(/guide.pdf.*업로드 완료/).waitFor()
  await page.getByText(/hall.png.*업로드 완료/).waitFor()
  assert.equal(await page.locator('#edit-cntTitle').inputValue(), title)
  assert.ok((await page.locator('#edit-cntBody').innerText()).includes(content))
  assert.equal(await page.getByLabel('대체 텍스트').inputValue(), '정원 산책로')
  assert.ok(await page.getByLabel('소식', { exact: true }).isChecked())
  assert.ok(await page.getByLabel(/게시 시 이미지/).isChecked())
  await shot(page, '02-draft')
}

async function preview(page, title) {
  await click(page, '미리보기')
  const frame = page.frameLocator('iframe[title="사이트 미리보기"]')
  await frame.getByRole('heading', { name: title, exact: true }).waitFor()
  await frame.locator('article img').nth(1).waitFor()
  await frame.locator('article a[download]').waitFor()
  for (const [name, width] of [['PC', 1280], ['모바일', 320]]) {
    await click(page, name)
    const html = frame.locator('html')
    assert.equal(await html.evaluate(el => el.clientWidth), width)
    assert.ok(await html.evaluate(el => el.scrollWidth <= el.clientWidth))
    await shot(page, '03-preview-' + width)
  }
  await click(page, '편집으로 돌아가기')
}

async function publish(page) {
  await button(page, '바로 게시').press('Enter')
  await page.getByText('게시했습니다.', { exact: true }).waitFor()
  const url = await page.getByRole('link', { name: '글 보기' }).getAttribute('href')
  await click(page, '목록')
  return url
}

// 서버 API로 별도 요청하지 않고 방문자 페이지가 받은 원본과 다운로드한 첨부를 비교한다.
async function visit(page, post, name) {
  const images = new Map()
  const collect = response => {
    if (response.request().resourceType() === 'image' && response.status() === 200)
      images.set(response.url(), response.body().then(hash).catch(() => null))
  }
  page.on('response', collect)
  try {
    assert.equal((await page.goto(post.url)).status(), 200)
    assert.equal(await page.locator('h1').innerText(), post.title)
    assert.ok((await page.locator('article').innerText()).includes(post.body))
    assert.equal(await page.locator('meta[property="og:title"]').getAttribute('content'), post.share || post.title)
    const pics = page.locator('article img')
    assert.equal(await pics.count(), 2)
    for (const i of [0, 1]) {
      await pics.nth(i).scrollIntoViewIfNeeded()
      await pics.nth(i).evaluate(img => img.decode())
      const src = await pics.nth(i).evaluate(img => img.src)
      if (!i) assert.equal(await page.locator('meta[property="og:image"]').getAttribute('content'), src)
      assert.equal(await images.get(src), post.sha256[i])
    }
    const pending = page.waitForEvent('download')
    await page.locator('article a[download]').click()
    const download = await pending
    assert.equal(hash(await fs.readFile(await download.path())), post.sha256[2])
    await shot(page, name)
  } finally {
    page.off('response', collect)
  }
}

async function review({ admin, page }, title, reject) {
  await admin.openMenu('cms-content')
  await click(row(page, title), '작업')
  const dialog = page.getByRole('dialog')
  await click(dialog, '발행 관리')
  await dialog.getByText('현재 공개본', { exact: true }).waitFor()
  if (reject) {
    await dialog.locator('textarea[name=request]').fill('운영 시간을 알려주세요.')
    await click(dialog, '반려')
    await dialog.getByText('반려했습니다.', { exact: true }).waitFor()
    await shot(page, '06-rejected')
  } else {
    await click(dialog, '승인')
    await dialog.getByText('승인했습니다.', { exact: true }).waitFor()
  }
}

async function linkMenu({ admin, page }, title, visitor) {
  await admin.openMenu('cms-route')
  await click(page, '사이트 메뉴')
  await click(page, '메뉴 추가')
  await page.getByLabel('메뉴명').last().fill('관람 안내')
  await page.getByLabel('연결 대상').last().selectOption({ label: '페이지 · ' + title })
  const visible = page.getByLabel('메뉴 노출').last()
  assert.equal(await visible.isChecked(), false)
  await click(page, '메뉴 미리보기')
  const hidden = page.getByRole('dialog').getByRole('status').filter({ hasText: '숨긴 메뉴: 관람 안내' })
  await hidden.waitFor()
  assert.equal(await page.getByRole('dialog').getByRole('link', {name:'관람 안내'}).count(), 0)
  await visible.check()
  await hidden.waitFor({state:'detached'})
  await click(page, '메뉴 미리보기')
  await page.getByRole('dialog').getByRole('link', { name: '관람 안내' }).waitFor()
  await click(page, '메뉴 적용')
  await page.getByText('메뉴를 적용했습니다.').waitFor()
  await visitor.goto(origin + '/site')
  await visitor.getByRole('navigation', { name: '주 메뉴' }).getByRole('link', { name: '관람 안내' }).click()
  await visitor.getByRole('heading', { name: title, exact: true }).waitFor()
  return visitor.url()
}

async function official(author, reviewer, visitors, assets) {
  const { admin, page } = author
  const title = '문화관 이용 방법'
  const body = '토요일 열 시에 문을 엽니다.'
  await admin.openMenu('cms-content')
  await compose(page, title, '토요일에 문을 엽니다.', null)
  await attach(page, assets)
  const submit = async () => {
    await click(page, '검토 요청')
    await page.getByRole('dialog').waitFor({ state: 'hidden' })
  }
  await submit()
  await review(reviewer, title, true)
  await admin.openMenu('cms-content')
  await click(row(page, title), '수정')
  await page.getByText(/반려 의견.*운영 시간을 알려주세요/).waitFor()
  const editor = page.locator('#edit-cntBody')
  // 이미지가 있던 본문을 유지한 채 첫 줄만 고친다.
  const change = async value => {
    await editor.focus()
    await editor.press('Control+Home')
    await editor.press('Shift+End')
    await page.keyboard.insertText(value)
    await editor.locator('img').waitFor()
  }
  await change(body)
  await submit()
  await review(reviewer, title, false)
  const url = await linkMenu(author, title, visitors[0])
  const first = { url, title, body, sha256: [assets.cover, assets.body, assets.attachment].map(item => hash(item.buffer)) }
  const compare = async (post, name) => {
    for (const [i, client] of visitors.entries()) await visit(client, post, name + '-' + i)
  }
  await compare(first, '07-before')
  await step('공식 페이지 반려·수정·승인 및 방문자 메뉴 이동')
  await admin.openMenu('cms-content')
  await click(row(page, title), '수정')
  const next = { url, title: '문화관 야간 이용 방법', body: '토요일 밤 아홉 시까지 관람할 수 있습니다.',
    sha256: [hash(assets.next.buffer), ...first.sha256.slice(1)] }
  await page.locator('#edit-cntTitle').fill(next.title)
  await change(next.body)
  await pick(page, '대표 이미지 교체', assets.next)
  await page.getByText(/night.png.*업로드 완료/).waitFor()
  await submit()
  await compare(first, '08-pending')
  await review(reviewer, next.title, false)
  await compare(next, '09-approved')
  if (process.env.NOW_CMS_ASSEMBLY) await json('official15.json', next)
  await step('두 방문자 세션에서 동일 주소의 수정 전·검토 중·승인 후 제목과 본문 및 이미지 대조')
}

async function search(page, post) {
  await page.goto(origin + '/site')
  const searchbox = page.getByRole('searchbox', { name: '사이트 검색' })
  await searchbox.fill(post.title)
  await searchbox.press('Enter')
  const match = page.locator('.story').filter({ hasText: post.title })
  await match.waitFor()
  await shot(page, '05-search')
  await match.click()
  assert.equal(page.url(), post.url)
}

async function run() {
  await fs.mkdir(directory, { recursive: true })
  const browser = await chromium.launch({ executablePath: process.env.CHROME_PATH })
  report.browser = browser.version()
  try {
    const assets = restored ? null : await materials(browser)
    const author = await session(browser)
    const { page, admin } = author
    const visitors = []
    for (const width of [1366, 360]) {
      const client = await browser.newPage({ locale: 'ko-KR', viewport: { width, height: 820 } })
      client.setDefaultTimeout(11000)
      visitors.push(client)
    }
    const visitor = visitors[0]
    await step('작성자 로그인')
    if (restored) {
      const post = JSON.parse(await fs.readFile(file('public.json'), 'utf8'))
      assert.equal(new URL(post.url).origin, origin)
      await row(page, post.title).waitFor()
      await visit(visitor, post, '10-restored')
      await step('복구 후 로그인·원래 주소 및 이미지·첨부 바이트 대조')
      if (process.env.NOW_CMS_ASSEMBLY === 'true') {
        const title = '포털 조립 후 공지'
        await compose(page, title, '정상 운영합니다.', 'notice')
        const url = await publish(page)
        assert.equal((await visitor.goto(url)).status(), 200)
        assert.equal(await visitor.locator('h1').innerText(), title)
        await click(row(page, title), '게시 중단')
        await click(page.getByRole('dialog'), '중단 확정')
        await page.getByText(/게시를 중단했습니다/).waitFor()
        assert.equal((await visitor.goto(url)).status(), 404)
        await step('포털 조립 후 새 글 게시 200, 중단 뒤 404')
      }
      return
    }
    const reviewer = await session(browser, true)
    await createBoard(author)
    await step('별도 검토자 로그인·공개 게시판 등록')
    const title = '문화관 토요일 개장'
    const body = '토요일에 정원을 무료로 엽니다.'
    let start = performance.now()
    await compose(page, title, body, 'notice')
    await attach(page, assets)
    await draft(page, title, body)
    await preview(page, title)
    await page.getByText(/검색·공유 고급 설정/).click()
    const share = '토요일의 문화관'
    await page.getByLabel('SEO 제목').fill(share)
    const url = await publish(page)
    report.noticeSeconds = elapsed(start)
    const post = { url, title, body, share, sha256: [assets.cover, assets.body, assets.attachment].map(item => hash(item.buffer)) }
    await visit(visitor, post, '04-notice')
    await json('public.json', post)
    await search(visitor, post)
    await step('분류와 미디어가 포함된 공지의 초안 복원·미리보기·즉시 게시·검색·공유·다운로드')
    const news = '야외 정원 산책'
    await admin.openMenu('cms-content')
    start = performance.now()
    await compose(page, news, '정원 산책로가 열렸습니다.', 'news')
    await attach(page, assets)
    const newsUrl = await publish(page)
    report.newsSeconds = elapsed(start)
    assert.equal((await visitor.goto(newsUrl)).status(), 200)
    assert.equal(await visitor.locator('h1').innerText(), news)
    await click(row(page, news), '게시 중단')
    await click(page.getByRole('dialog'), '중단 확정')
    await page.getByText(/게시를 중단했습니다/).waitFor()
    report.stopActions = 2
    assert.equal((await visitor.goto(newsUrl)).status(), 404)
    report.stoppedUrl = newsUrl
    await step('이미지 뉴스 게시·중단 후 주소 차단')
    await official(author, reviewer, visitors, assets)
  } catch (error) {
    for (const [i, context] of browser.contexts().entries()) {
      const page = context.pages()[0]
      if (page && !page.isClosed()) {
        await shot(page, 'debug-' + i).catch(() => {})
        console.error(i, new URL(page.url()).pathname, await page.getByRole('alert').allTextContents().catch(() => []))
      }
    }
    throw error
  } finally {
    await browser.close()
  }
}

module.exports = { materials, visit }
if (require.main === module) run().catch(error => {
  console.error(error.message.slice(0, 560), error.stack.split('\n').filter(line => line.includes('accept-editor.cjs')).slice(0, 5))
  process.exitCode = 1
})
