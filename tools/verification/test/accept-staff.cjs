'use strict'

// 게시판 설정과 내용 변경은 화면 조작으로만 한다. 계정마다 별도 브라우저 문맥을 사용한다.
const {chromium} = require('playwright-core')
const {AdminPage} = require('./support.cjs')
const {login, assert} = require('./staff-support.cjs')
const fs = require('node:fs/promises')
const path = require('node:path')
const origin = process.env.A2UI_ORIGIN
const evidence = process.env.ACCEPT_EVIDENCE || path.resolve(__dirname, '../../../build/accept11/staff')
const free = '자유게시판'
const team = '개발팀 게시판'
const button = (area, name) => area.getByRole('button', {name, exact:true})
const capture = (page, name) => page.screenshot({path:path.join(evidence, name + '.png'), fullPage:true})
const row = (page, text) => page.locator('.comment').filter({has:page.getByText(text, {exact:true})})
const openBoard = async (page, title) => {
  await page.locator('aside nav').getByText(title, {exact:true}).click()
  await page.locator('h1').filter({hasText:title}).waitFor()
  await page.locator('#list').waitFor()
}

async function adminBoards(page, output = evidence, afterSave) {
  const admin = new AdminPage(page, origin)
  await admin.loginAs(process.env.A2UI_TEST_LOGIN, process.env.A2UI_TEST_PASSWORD)
  await admin.openMenu('cms-board')
  const panel = page.locator('[data-widget="Tree_CmsBoard"]')
  const dialog = page.getByRole('dialog').last()
  const scope = dialog.getByLabel('게시판 유형', {exact:true})
  const change = async (write, comment) => {
    await dialog.getByLabel('글쓰기 허용').setChecked(write)
    await dialog.getByLabel('댓글·답글 허용').setChecked(comment)
    if (write && !comment) {
      await dialog.getByText('개발팀만 읽기 · 글쓰기 가능 · 댓글과 답글 불가', {exact:true}).waitFor()
      await dialog.screenshot({path:path.join(output, 'team-settings.png')})
    }
    if (!write && !comment) {
      await dialog.getByText('개발팀만 읽기 · 글쓰기 불가 · 댓글과 답글 불가', {exact:true}).waitFor()
      await dialog.screenshot({path:path.join(output, 'team-preview.png')})
    }
    await dialog.locator('[type=submit]').click()
    await dialog.waitFor({state:'hidden'})
  }
  for (const name of [free, team]) {
    await button(panel, '등록').click()
    await dialog.locator('#edit-boardName').fill(name)
    await scope.selectOption(name === free ? 'STAFF' : 'STAFF_DEPT')
    if (name === team) await dialog.getByLabel('읽는 사람', {exact:true}).selectOption({label:'개발팀'})
    await change(true, true)
    if (afterSave) await afterSave(name)
    await button(panel, name).waitFor()
  }
  return async (write, comment) => {
    await button(button(panel, team).locator('..'), '작업').click()
    await button(dialog, '수정').click()
    await scope.waitFor()
    assert.equal(await scope.inputValue(), 'STAFF_DEPT')
    await change(write, comment)
  }
}

async function writePost(page, board, title) {
  await openBoard(page, board)
  await page.locator('#compose').press('Enter')
  await page.locator('#title').fill(title)
  await page.locator('#body').fill(title + '의 첫 원고')
  if (board === team) {
    await page.locator('#file').setInputFiles({
      name:'schedule.png', mimeType:'image/png', buffer:await page.locator('#editor').screenshot()
    })
  }
  await page.locator('#submit').click()
  await page.locator('#subject').filter({hasText:title}).waitFor()
  await page.locator('#modify').click()
  await page.locator('#body').fill(title + '의 최종 원고')
  await page.locator('#submit').click()
  await page.locator('#content').filter({hasText:'최종 원고'}).waitFor()
  await page.reload()
  await page.locator('#content').filter({hasText:'최종 원고'}).waitFor()
  assert.equal(await page.locator('#author').innerText(), '개발팀 가')
  return page.url()
}

async function contribute(page, value, parent) {
  if (parent) await button(row(page, parent), '답글').press('Enter')
  const form = page.locator(parent ? '#inlineComment' : '#newComment')
  await form.locator('textarea').fill(value)
  await button(form, '등록').click()
  await row(page, value).waitFor()
}

async function edit(page, oldText, newText) {
  const item = row(page, oldText)
  await button(item, '수정').click()
  await item.locator('textarea').fill(newText)
  await button(item, '저장').click()
  await row(page, newText).waitFor()
  await page.reload()
  await row(page, newText).waitFor()
}

async function remove(page, text) {
  await button(row(page, text), '삭제').click()
  await page.locator('#confirmDelete').click()
  await row(page, text).waitFor({state:'detached'})
  await page.reload()
  await page.locator('#newComment').waitFor()
  assert.equal(await row(page, text).count(), 0)
}

async function converse(author, reader, board, title, employee) {
  const url = await writePost(author, board, title)
  await openBoard(reader, board)
  await reader.locator('#posts').getByText(title, {exact:true}).click()
  await reader.locator('#content').filter({hasText:'최종 원고'}).waitFor()
  for (const id of ['#modify', '#remove']) assert.equal(await reader.locator(id).isVisible(), false)
  await reader.goto(url + '&edit=1')
  await reader.locator('#error').waitFor()
  assert.equal(await reader.locator('#editor').isVisible(), false)
  await reader.goto(url)
  await contribute(reader, '확인 부탁드립니다')
  await edit(reader, '확인 부탁드립니다', '언제 시작하나요?')
  await author.reload()
  const note = row(author, '언제 시작하나요?')
  await note.locator('.byline').filter({hasText:employee}).waitFor()
  assert.deepEqual(await note.getByRole('button').allTextContents(), ['답글'])
  await contribute(author, '오후에 시작합니다', '언제 시작하나요?')
  await edit(author, '오후에 시작합니다', '오후 두 시에 시작합니다.')
  await reader.reload()
  for (const page of [reader, author]) {
    const reply = row(page, '오후 두 시에 시작합니다.')
    await reply.locator('.byline').filter({hasText:'개발팀 가'}).waitFor()
    assert.equal(await button(reply, '답글').count(), 0)
    if (page === reader) assert.equal(await reply.getByRole('button').count(), 0)
  }
  await capture(reader, board === free ? 'free-sales' : 'team-peer')
  return url
}

async function restricted(sales, visitor, reader, url) {
  const file = new URL(await reader.locator('#download').getAttribute('href'), reader.url()).href
  const [download] = await Promise.all([reader.waitForEvent('download'), reader.locator('#download').click()])
  assert.equal(download.suggestedFilename(), 'schedule.png')
  assert.equal(await download.failure(), null)
  assert.equal(await sales.locator('aside nav').getByText(team).count(), 0)
  for (const page of [sales, visitor]) {
    await page.goto(url)
    await page.locator(page === sales ? '#error' : '#signin-form').waitFor()
    assert.doesNotMatch(await page.locator('body').innerText(), /최종 원고|언제 시작하나요|두 시에 시작합니다|schedule\.png/)
    if (page === sales) await capture(page, 'team-denied')
    // 동료가 전달한 첨부 주소를 직접 열어도 파일을 돌려주지 않는다.
    const tab = await page.context().newPage()
    const response = tab.waitForResponse(res => res.url() === file)
    await tab.goto(file).catch(error => {
      if (!error.message.includes('ERR_HTTP_RESPONSE_CODE_FAILURE')) throw error
    })
    assert.ok([401,403,404].includes((await response).status()))
    await tab.close()
  }
}

async function rights(change, author, peer, sales, teamPage, freePage) {
  for (const [write, comment] of [[false,true],[true,false],[false,false],[true,true]]) {
    await change(write, comment)
    await author.goto(teamPage)
    await peer.goto(teamPage)
    await sales.goto(freePage)
    for (const page of [author, peer, sales]) {
      await row(page, '오후 두 시에 시작합니다.').waitFor()
      const canComment = page === sales || comment
      assert.equal(await page.locator('#newComment').isVisible(), canComment)
      assert.equal(await button(row(page, '언제 시작하나요?'), '답글').isVisible(), canComment)
      for (const action of ['수정','삭제']) {
        const own = page === author ? '오후 두 시에 시작합니다.' : '언제 시작하나요?'
        assert.equal(await button(row(page, own), action).isVisible(), canComment)
      }
    }
    assert.equal(await author.locator('#modify').isVisible(), write)
    if (!write && !comment) await capture(author, 'team-readonly')
    if (write && !comment) {
      await author.locator('#modify').click()
      await author.locator('#body').fill('댓글 없이 글만 수정')
      await author.locator('#submit').click()
      await author.locator('#content').filter({hasText:'댓글 없이 글만 수정'}).waitFor()
      await row(author, '오후 두 시에 시작합니다.').waitFor()
      assert.equal(await author.locator('#newComment').isVisible(), false)
    }
    if (!write && comment) {
      await contribute(peer, '글쓰기 없이 댓글만 작성')
      await remove(peer, '글쓰기 없이 댓글만 작성')
    }
    await author.locator('#back').click()
    await author.locator('#list').waitFor()
    assert.equal(await author.locator('#compose').isVisible(), write)
    await openBoard(author, free)
    await author.locator('#compose').waitFor()
  }
}

async function cleanup(author, reader, url) {
  await reader.goto(url)
  await remove(reader, '언제 시작하나요?')
  await reader.getByText('삭제된 댓글입니다', {exact:true}).waitFor()
  await row(reader, '오후 두 시에 시작합니다.').waitFor()
  await author.goto(url)
  await author.getByText('삭제된 댓글입니다', {exact:true}).waitFor()
  assert.equal(await button(author.locator('#threads'), '답글').count(), 0)
  await remove(author, '오후 두 시에 시작합니다.')
  assert.equal(await author.locator('#threads .comment').count(), 0)
  await author.locator('#remove').click()
  await author.locator('#confirmDelete').click()
  await author.locator('#list').waitFor()
  await reader.reload()
  await reader.locator('#error').waitFor()
  assert.equal(await reader.locator('article').isVisible(), false)
}

async function publicNotice(visitor) {
  await visitor.goto(origin + '/site')
  await visitor.getByRole('link', {name:'공지사항', exact:true}).click()
  await visitor.getByText('공개 공지', {exact:true}).first().click()
  await visitor.getByText('공개 본문').waitFor()
}

async function run() {
  const browser = await chromium.launch({executablePath:process.env.CHROME_PATH})
  try {
    await fs.mkdir(evidence, {recursive:true})
    const admin = await browser.newPage({locale:'ko-KR', viewport:{width:1440,height:920}})
    admin.setDefaultTimeout(10000)
    const change = await adminBoards(admin)
    const author = await login(browser, 'AUTHOR')
    const peer = await login(browser, 'PEER', true)
    const sales = await login(browser, 'SALES', true)
    const visitor = await (await browser.newContext({locale:'ko-KR'})).newPage()
    visitor.setDefaultTimeout(6500)
    const freePage = await converse(author, sales, free, '사내 소풍', '영업팀 다')
    const teamPage = await converse(author, peer, team, '개발 일정', '개발팀 나')
    await restricted(sales, visitor, peer, teamPage)
    await publicNotice(visitor)
    await rights(change, author, peer, sales, teamPage, freePage)
    await cleanup(author, peer, teamPage)
    await cleanup(author, sales, freePage)
    await publicNotice(visitor)
  } finally {
    await browser.close()
  }
}

module.exports = {converse, restricted, adminBoards, button, row, edit, cleanup, free, team}

if (require.main === module) run().catch(error => {
  console.error(error.message.slice(0,600), error.stack.split('\n').filter(line => line.includes('accept-staff.cjs')))
  process.exitCode = 1
})
