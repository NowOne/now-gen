'use strict'

const path = require('node:path')
const { AdminPage } = require('./support.cjs')
const { assert } = require('./staff-support.cjs')
const { adminBoards, button, free, team } = require('./accept-staff.cjs')
const { addCmsBoard } = require('../../../ui/runtime/src/data/operations.json')

const origin = process.env.A2UI_ORIGIN
const panel = page => page.locator('[data-widget="Tree_CmsBoard"]')
const expected = [
  {boardName:free, boardType:'STAFF', deptOid:null, writeYn:'Y', commentYn:'Y'},
  {boardName:team, boardType:'STAFF_DEPT', deptOid:'deptoid0003', writeYn:'Y', commentYn:'Y'}
]

async function verifyTree(page) {
  for (const name of [free, team]) {
    const board = button(panel(page), name)
    await board.waitFor()
    assert.equal(await board.count(), 1)
  }
  await button(button(panel(page), team).locator('..'), '작업').click()
  const dialog = page.getByRole('dialog').last()
  await button(dialog, '수정').click()
  assert.equal(await dialog.getByLabel('게시판 유형', {exact:true}).inputValue(), 'STAFF_DEPT')
  await dialog.getByText('개발팀만 읽기 · 글쓰기 가능 · 댓글과 답글 가능', {exact:true}).waitFor()
  assert.equal(await dialog.getByLabel('글쓰기 허용').isChecked(), true)
  assert.equal(await dialog.getByLabel('댓글·답글 허용').isChecked(), true)
}

async function verifyRegistration(browser, directory) {
  const manager = await browser.newPage({locale:'ko-KR', viewport:{width:1440,height:920}})
  manager.setDefaultTimeout(12000)
  const saved = []
  const lists = []
  // 첫 목록은 실제 서버에서 먼저 읽되 화면에는 등록이 끝난 뒤 전달한다.
  // 응답 내용은 바꾸지 않고 기존 설치에서 발생한 순서만 재현한다.
  let initial, release
  const hold = new Promise(resolve => { release = resolve })
  await manager.route('**/graphql', async route => {
    const op = route.request().postDataJSON()?.operationName
    if (op === 'listWithPageCmsBoard' && !initial) {
      initial = route.fetch()
      const snapshot = await initial
      await hold
      await route.fulfill({response:snapshot})
    } else {
      if (op === 'addCmsBoard') {
        assert.ok(initial)
        await initial
      }
      await route.continue()
    }
  })
  manager.on('response', response => {
    if (new URL(response.url()).pathname !== '/graphql') return
    const op = response.request().postDataJSON()?.operationName
    if (op === 'addCmsBoard') saved.push(response)
    if (op === 'listWithPageCmsBoard') lists.push(response)
  })
  try {
    await adminBoards(manager, directory, release)
  } finally {
    release()
  }
  const before = (await (await initial).json()).data.cmsBoard.result.list
  assert.ok(before.every(row => ![free,team].includes(row.boardName)))
  assert.equal(saved.length, 2)
  const records = []
  for (const [i,response] of saved.entries()) {
    assert.equal(response.status(), 200)
    const result = await response.json()
    assert.ok(!result.errors?.length)
    const item = result.data.cmsBoard.item
    assert.ok(item.oid)
    for (const [key,value] of Object.entries(expected[i])) assert.equal(item[key], value, key)
    records.push(item)
  }
  const refreshed = (await lists.at(-1).json()).data.cmsBoard.result.list
  for (const item of records) {
    const rows = refreshed.filter(row => row.boardName === item.boardName)
    assert.equal(rows.length, 1)
    assert.equal(rows[0].oid, item.oid)
  }
  await panel(manager).screenshot({path:path.join(directory,'registered23.png')})
  await manager.reload()
  await verifyTree(manager)
  await manager.context().close()
  const again = await browser.newPage({locale:'ko-KR', viewport:{width:1440,height:920}})
  const admin = new AdminPage(again,origin)
  await admin.loginAs(process.env.A2UI_TEST_LOGIN,process.env.A2UI_TEST_PASSWORD)
  await admin.openMenu('cms-board')
  await verifyTree(again)
  await again.getByRole('dialog').last().screenshot({path:path.join(directory,'permissions23.png')})
  await again.context().close()
  return {initialCount:before.length, saved:saved.map(r=>r.status()), matchedIds:records.length,
    names:[free,team], afterReload:1, afterLogin:1, department:'개발팀', write:true, comment:true}
}

async function denyRegistration(employee) {
  const token = await (await employee.request.get(origin+'/staff/boards/csrf')).json()
  const response = await employee.request.post(origin+'/graphql', {
    headers:{[token.headerName]:token.token}, maxRedirects:0,
    data:{operationName:'addCmsBoard',query:addCmsBoard,variables:{input:{
      boardName:'권한 없는 등록', boardType:'STAFF', defaultYn:'N', writeYn:'Y', commentYn:'Y'
    }}}
  })
  const status = response.status()
  if (status === 200) {
    const body = await response.json()
    assert.ok(!body.data?.cmsBoard?.item)
    assert.match(JSON.stringify(body.errors ?? []), /권한|접근 거부|FORBIDDEN|ACCESS_DENIED|UNAUTHORIZED/i)
  } else assert.ok([401,403].includes(status), '직원 등록 차단 HTTP '+status)
  return {status,denied:true}
}

module.exports = { verifyRegistration, denyRegistration }
