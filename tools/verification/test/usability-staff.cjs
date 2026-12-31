'use strict'

// 클릭 수와 키보드 경로는 자동 관찰이다. 실제 직원의 독자 설명·무도움 성공률과 구분한다.
const {chromium} = require('playwright-core')
const {login, assert} = require('./staff-support.cjs')
const {adminBoards, button, row, edit, cleanup, free, team} = require('./accept-staff.cjs')
const fs = require('node:fs/promises')
const path = require('node:path')
const evidence = path.join(process.env.ACCEPT_EVIDENCE, 'staff')
const note = '언제 시작하나요?'
const reply = '오후 두 시에 시작합니다.'
const focused = locator => locator.evaluate(el => el === document.activeElement)

async function capture(page, name) {
  await page.screenshot({path:path.join(evidence, name + '.png'), fullPage:true})
  assert.ok(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth), name)
}

// locator.press의 강제 초점을 피하고 실제 Tab 순서와 화면에서의 가림 여부를 검사한다.
async function tab(page, target) {
  await target.waitFor()
  for (let i = 0; i < 32 && !(await focused(target)); i++) await page.keyboard.press('Tab')
  assert.ok(await focused(target), 'Tab으로 도달할 수 없음 ' + target)
  const hit = await target.evaluate(async el => {
    await new Promise(resolve => requestAnimationFrame(() => requestAnimationFrame(resolve)))
    const r = el.getBoundingClientRect()
    // 빈 여러 줄 입력란은 첫 줄 커서, 버튼과 링크는 중앙을 확인한다.
    const style = getComputedStyle(el)
    const field = el instanceof HTMLTextAreaElement && !el.value
    const x = r.x + (field ? parseFloat(style.paddingLeft) + 4 : r.width / 2)
    const y = r.y + (field ? parseFloat(style.paddingTop) + parseFloat(style.fontSize) : r.height / 2)
    return {visible:el.contains(document.elementFromPoint(x, y)), x, y, height:innerHeight}
  })
  if (!hit.visible) await page.screenshot({path:path.join(evidence, 'focus-error.png')})
  assert.ok(hit.visible, '초점 요소가 가려짐 ' + target + JSON.stringify(hit))
}

async function enter(page, target) {
  await tab(page, target)
  await page.keyboard.press('Enter')
}

async function board(page, name, audience) {
  await enter(page, page.getByRole('link', {name, exact:true}))
  await page.locator('h1').filter({hasText:name}).waitFor()
  await page.locator('#list').waitFor()
  assert.equal(await page.locator('#audience').innerText(), audience)
}

async function cancelDelete(page, trigger, expected) {
  await enter(page, trigger)
  await page.locator('dialog').waitFor()
  assert.equal(await page.locator('#target').innerText(), expected)
  assert.ok(await focused(page.locator('#keep')))
  await page.keyboard.press('Enter')
  await page.locator('dialog').waitFor({state:'hidden'})
  assert.ok(await focused(trigger))
}

async function post(page, name, title, audience, prefix) {
  await board(page, name, audience)
  await page.locator('#empty').waitFor()
  await capture(page, prefix + '-empty')
  await enter(page, page.locator('#compose'))
  await page.locator('#title').waitFor()
  assert.ok(await focused(page.locator('#title')))
  await page.keyboard.insertText(title)
  await tab(page, page.locator('#body'))
  await page.keyboard.insertText('공유할 일정')
  assert.equal(await page.locator('#audience').innerText(), audience)
  await capture(page, prefix + '-draft')
  await enter(page, page.locator('#submit'))
  await page.locator('#subject').filter({hasText:title}).waitFor()
  await page.locator('#newComment').waitFor()
  assert.equal(await page.locator('#audience').innerText(), audience)
  const afterPost = await page.evaluate(() => ({
    focus:document.activeElement.id || document.activeElement.tagName,
    subjectVisible:document.querySelector('#subject').getBoundingClientRect().top < innerHeight
  }))
  await cancelDelete(page, page.locator('#remove'), title)
  await enter(page, page.locator('#modify'))
  await page.locator('#editor').waitFor()
  await tab(page, page.locator('#body'))
  await page.keyboard.press('Control+a')
  await page.keyboard.insertText('최종 일정 안내')
  await enter(page, page.locator('#submit'))
  await page.locator('#content').filter({hasText:'최종 일정 안내'}).waitFor()
  return afterPost
}

async function sent(page, text, url) {
  const item = row(page, text)
  await item.waitFor()
  assert.ok(await focused(item))
  assert.ok(await item.evaluate(el => {
    const r = el.getBoundingClientRect()
    return r.top < innerHeight && r.bottom > 0
  }))
  assert.equal(page.url(), url)
  assert.equal(await item.count(), 1)
}

async function conversation(author, reader, name, audience, title, employee, prefix) {
  const position = await post(author, name, title, audience, prefix)
  const url = author.url()
  await board(reader, name, audience)
  await enter(reader, reader.locator('#posts').getByRole('link', {name:title}))
  await reader.locator('#content').filter({hasText:'최종 일정 안내'}).waitFor()
  const field = reader.getByLabel('댓글 쓰기', {exact:true})
  await tab(reader, field)
  const article = reader.url()
  await reader.keyboard.insertText(note)
  // 실제 저장을 한 번 끊고, 같은 입력을 그대로 재시도한다.
  await reader.route('**/staff/boards/comment', route => route.abort('connectionfailed'), {times:1})
  await reader.keyboard.press('Control+Enter')
  await reader.locator('#newComment [role=alert]').filter({hasText:'다시 시도'}).waitFor()
  assert.equal(await field.inputValue(), note)
  assert.ok(await focused(field))
  await capture(reader, prefix + '-retry')
  await reader.keyboard.press('Control+Enter')
  await sent(reader, note, article)
  await cancelDelete(reader, button(row(reader, note), '삭제'), note)
  await author.reload()
  const parent = row(author, note)
  await parent.locator('.byline').filter({hasText:employee}).waitFor()
  const trigger = button(parent, '답글')
  await enter(author, trigger)
  const input = author.getByLabel(employee + '님에게 답글', {exact:true})
  await input.waitFor()
  assert.ok(await focused(input))
  await capture(author, prefix + '-target')
  await enter(author, button(parent, '취소'))
  assert.ok(await focused(trigger))
  await author.keyboard.press('Enter')
  await input.waitFor()
  await author.keyboard.insertText('오후에 시작합니다')
  await author.keyboard.press('Control+Enter')
  await sent(author, '오후에 시작합니다', url)
  await cancelDelete(author, button(row(author, '오후에 시작합니다'), '삭제'), '오후에 시작합니다')
  await edit(author, '오후에 시작합니다', reply)
  await capture(author, prefix + '-reply')
  await reader.reload()
  await row(reader, reply).waitFor()
  await edit(reader, note, '시작 시각을 알려 주세요.')
  await edit(reader, '시작 시각을 알려 주세요.', note)
  return {url, position}
}

async function run() {
  await fs.mkdir(evidence, {recursive:true})
  const browser = await chromium.launch({executablePath:process.env.CHROME_PATH})
  try {
    const admin = await browser.newPage({locale:'ko-KR', viewport:{width:1440,height:920}})
    const change = await adminBoards(admin, evidence)
    const author = await login(browser, 'AUTHOR', true)
    const peer = await login(browser, 'PEER', true)
    const sales = await login(browser, 'SALES')
    for (const page of [author, peer]) await page.setViewportSize({width:320,height:740})
    const all = await conversation(author, sales, free, '사내 전체', '함께하는 사내 소풍', '영업팀 다', 'free')
    const dev = await conversation(author, peer, team, '개발팀만', '개발팀만 확인할 다음 분기 공동 개발 일정과 첫 번째 회의 준비 사항 안내', '개발팀 나', 'team')
    assert.equal(await sales.locator('aside nav').getByText(team).count(), 0)
    await change(false, false)
    for (const page of [author, peer]) {
      await page.reload()
      await row(page, reply).waitFor()
      assert.equal(await page.locator('#readonly').innerText(), '읽기 전용')
      assert.equal(await page.locator('#commentStatus').innerText(), '댓글과 답글은 읽기만 가능합니다.')
      assert.equal(await page.locator('#modify').isVisible(), false)
      assert.equal(await page.locator('#comments button, #comments textarea').count(), 0)
    }
    await capture(author, 'team-readonly')
    await sales.reload()
    await sales.locator('#newComment').waitFor()
    await button(row(sales, note), '수정').waitFor()
    await board(author, free, '사내 전체')
    await author.locator('#compose').waitFor()
    await change(true, true)
    await cleanup(author, peer, dev.url)
    await cleanup(author, sales, all.url)
    await fs.writeFile(path.join(evidence, 'staff.json'), JSON.stringify({
      mode:'자동 브라우저 시험', browser:browser.version(), widths:[320,1366],
      free:all.position, team:dev.position,
      checks:['목록에서 Enter 한 번으로 글쓰기', '등록 전 독자 표시', '댓글 실패 후 같은 입력 재시도',
        '본문에서 댓글과 답글 등록 후 위치·초점', '답글 대상과 취소 초점', '삭제 취소와 본인 항목 관리',
        '개발팀만 읽기 전용으로 변경 후 자유게시판 권한 유지']
    }, null, 2) + '\n')
  } finally {
    await browser.close()
  }
}

run().catch(error => {
  console.error(error.message.slice(0,500), error.stack.split('\n').filter(line => line.includes('staff.cjs')))
  process.exitCode = 1
})
