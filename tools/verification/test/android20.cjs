'use strict'

// 전용 Android 시험 기기에서만 실행한다. 호스트의 Spring Boot 포트는 adb reverse로 연결한다.
const { chromium } = require('playwright-core')
const assert = require('node:assert/strict')
const fs = require('node:fs/promises')
const path = require('node:path')
const { AdminPage } = require('./support.cjs')

const origin = 'http://127.0.0.1:18220'
const output = path.resolve('build/accept20')
const name = (page, label) => page.getByRole('button', { name: label, exact: true })
const result = { checks: [] }

async function observed(page, key) {
  await page.screenshot({ path: path.join(output, key + '.png') })
  result.checks.push(key)
  await fs.writeFile(path.join(output, 'android.json'), JSON.stringify(result, null, 2) + '\n')
}

async function admin(page, accounts) {
  const ui = new AdminPage(page, origin)
  await page.goto(origin + '/adm')
  const form = page.locator('#signin-form')
  await form.locator('[type=text]').fill(accounts.A2UI_REVIEWER)
  await form.locator('[type=password]').fill(accounts.A2UI_REVIEWER_PASSWORD)
  await form.locator('[type=password]').press('Enter')
  await page.waitForURL(url => /^\/adm\/?$/.test(url.pathname))
  await ui.openMenu('cms-content')
  await name(page, '새 글 쓰기').press('Enter')
  const title = page.locator('#edit-cntTitle')
  const body = page.locator('#edit-cntBody')
  const heading = '안드로이드 모바일 공지 ' + Date.now()
  const text = '한글 입력과 공개 공지 확인'
  await name(page, '바로 게시').press('Enter')
  const titleError = page.locator('#title-error')
  await titleError.waitFor()
  assert.equal(await titleError.innerText(), '제목을 입력하세요.')
  assert.equal(await title.getAttribute('aria-invalid'), 'true')
  assert.ok(await titleError.evaluate(el => !el.closest('[role=alert],[aria-live]')))
  assert.equal(await title.getAttribute('aria-describedby'), 'title-error')
  assert.ok(await title.evaluate(el => el === document.activeElement))
  await observed(page, 'admin-error')
  await title.fill(heading)
  await body.focus()
  await page.keyboard.insertText(text)
  assert.ok((await body.innerText()).includes(text))
  await observed(page, 'admin-body')
  await name(page, '미리보기').press('Enter')
  const preview = page.frameLocator('iframe[title="사이트 미리보기"]')
  await preview.getByRole('heading', {name:heading, exact:true}).waitFor()
  await observed(page, 'admin-preview')
  await page.keyboard.press('Escape')
  await page.locator('iframe[title="사이트 미리보기"]').waitFor({state:'detached'})
  await page.locator('.writing :focus').waitFor()
  await name(page, '바로 게시').press('Enter')
  const link = page.getByRole('link', {name:'글 보기'})
  await link.waitFor()
  await observed(page, 'admin-published')
  const published = new URL(await link.getAttribute('href'), origin)
  assert.equal(published.origin, origin)
  await page.goto(published.href)
  assert.equal(await page.locator('h1').innerText(), heading)
  assert.ok((await page.locator('article').innerText()).includes(text))
  await observed(page, 'public')
}

async function employee(page, accounts) {
  await page.goto(origin + '/staff/boards')
  const form = page.locator('#signin-form')
  await form.locator('[type=text]').fill(accounts.PEER)
  await form.locator('[type=password]').fill(accounts.PEER_PASSWORD)
  await form.locator('[type=password]').press('Enter')
  await page.locator('nav a').first().waitFor()
  await page.goto(origin + '/staff/boards?board=free20')
  await page.locator('#compose').press('Enter')
  const title = '직원 모바일 확인 ' + Date.now()
  await page.locator('#title').fill(title)
  await page.locator('#body').fill('안드로이드에서 작성합니다')
  await page.locator('#submit').press('Enter')
  await page.locator('#subject').filter({hasText:title}).waitFor()
  await page.locator('#modify').press('Enter')
  await page.locator('#body').fill('수정한 내용입니다')
  await page.locator('#submit').press('Enter')
  await page.locator('#content').filter({hasText:'수정한 내용입니다'}).waitFor()
  await observed(page, 'staff-edit')
  const row = text => page.locator('.comment').filter({has:page.getByText(text,{exact:true})})
  for (const text of ['안녕하세요', '반갑습니다']) {
    if (text === '반갑습니다') await name(row('안녕하세요 수정'), '답글').press('Enter')
    const box = text === '안녕하세요' ? page.getByLabel('댓글 쓰기',{exact:true}) : page.locator('#inlineComment textarea')
    await box.fill(text)
    await name(page.locator(text === '안녕하세요' ? '#newComment' : '#inlineComment'), '등록').press('Enter')
    await row(text).waitFor()
    await name(row(text), '수정').press('Enter')
    await page.locator('#inlineComment textarea').fill(text + ' 수정')
    await name(page.locator('#inlineComment'), '저장').press('Enter')
    await row(text + ' 수정').waitFor()
    await page.reload()
    await row(text + ' 수정').waitFor()
    assert.equal(await row(text + ' 수정').count(), 1)
  }
  await observed(page, 'staff-reply')
}

async function main() {
  const accounts = JSON.parse(await fs.readFile(process.env.ANDROID20_ACCOUNTS || 'build/mobile20/accounts.json','utf8'))
  const browser = await chromium.connectOverCDP('http://127.0.0.1:19220')
  try {
    const context = browser.contexts()[0]
    // 가상 기기를 다시 열면 첫 번째 탭이 백그라운드에 있어 화면 캡처가 멈출 수 있다.
    const page = await context.newPage()
    await page.bringToFront()
    page.setDefaultTimeout(15000)
    result.version = browser.version()
    result.agent = await page.evaluate(() => navigator.userAgent)
    assert.match(result.agent, /Android/)
    await fs.mkdir(output, {recursive:true})
    await context.clearCookies({ domain:'127.0.0.1' })
    await admin(page, accounts)
    await context.clearCookies({ domain:'127.0.0.1' })
    await employee(page, accounts)
    console.log(result)
  } finally {
    await browser.close()
  }
}

main().catch(error => {
  console.error(error.message.slice(0,300),error.stack.split('\n').filter(line => line.includes('.cjs:')).slice(0,5))
  process.exitCode = 1
})
