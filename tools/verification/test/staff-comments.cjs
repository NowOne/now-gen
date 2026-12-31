'use strict'
const {boardUrl, change, api, login, run, assert} = require('./staff-support.cjs')

const button = (scope, name) => scope.getByRole('button', {name, exact:true})
const row = (page, id) => page.locator('.comment[data-id="' + id + '"]')
const text = (page, value) => page.locator('.comment-body').filter({hasText:value})
const idOf = async (page, value) => {
  const content = text(page, value)
  await content.waitFor()
  return content.evaluate(el => el.closest('.comment').dataset.id)
}
const success = async request => {
  const response = await request
  assert.ok(response.ok(), response.url() + ' ' + response.status())
  return response.json()
}
const denied = async request => {
  const response = await request
  assert.ok([400,401,403,404].includes(response.status()), '거부 기대 ' + response.url() + ' ' + response.status())
}
const edit = async (page, id, body) => {
  const item = row(page, id)
  await button(item, '수정').press('Enter')
  await item.locator('textarea').fill(body)
  await button(item, '저장').press('Enter')
  await item.locator('.comment-body').filter({hasText:body}).waitFor()
  assert.ok(await item.evaluate(el => el.getBoundingClientRect().bottom > 0 && el.getBoundingClientRect().top < innerHeight))
}

run(async browser => {
  const pc = await login(browser, 'AUTHOR')
  const mobile = await login(browser, 'PEER', true)
  const board = 'team'
  const write = (page, board, requestId) => api(page, 'save', {board, requestId, title:'회의 일정', body:'논의해 주세요.'}, true)
  const {oid, revision} = await success(write(pc, board, 'meeting'))
  const article = {board, oid}
  const url = boardUrl(board) + '&oid=' + oid
  const read = page => api(page, 'comments', article)
  const list = page => success(read(page))
  let index = 0
  const save = (page, fields) => api(page, 'comment', {...article, requestId:'note' + (++index), ...fields}, true)
  const remove = (page, id) => api(page, 'remove-comment', {...article, id}, true)
  const draft = pc.locator('#newComment textarea')
  const submit = button(pc.locator('#newComment'), '등록')

  await pc.goto(url)
  await draft.fill('   ')
  await submit.click()
  await pc.locator('#newComment [role=alert]').waitFor()
  await denied(save(pc, {body:'   '}))
  await draft.fill('회의 장소는?')
  await draft.dispatchEvent('keydown', {key:'Enter', code:'Enter', isComposing:true, ctrlKey:true})
  assert.equal(await draft.inputValue(), '회의 장소는?')
  assert.equal((await list(pc)).length, 0)
  await submit.evaluate(el => { el.click(); el.click() })
  const id = await idOf(pc, '회의 장소는?')
  assert.equal((await list(pc)).length, 1)
  await edit(pc, id, '장소가 어디인가요?')
  const another = await success(save(pc, {body:'준비 자료는?', requestId:'second'}))
  assert.equal((await success(save(pc, {body:'준비 자료는?', requestId:'second'}))).id, another.id)
  assert.equal((await list(pc)).length, 2)

  await mobile.goto(url)
  const target = row(mobile, id)
  await target.locator('.byline').filter({hasText:'AUTHOR'}).waitFor()
  await target.locator('time').waitFor()
  assert.equal(await button(target, '수정').count(), 0)
  assert.equal(await button(target, '삭제').count(), 0)
  const reply = button(target, '답글')
  await reply.press('Enter')
  await target.locator('form').filter({hasText:'AUTHOR'}).waitFor()
  await button(target, '취소').press('Enter')
  assert.ok(await reply.evaluate(el => el === document.activeElement))
  await reply.press('Enter')
  await target.locator('textarea').fill('1층에서 만나요')
  await target.locator('textarea').press('Control+Enter')
  const replyId = await idOf(mobile, '1층에서 만나요')
  const response = row(mobile, replyId)
  await response.locator('.byline').filter({hasText:'PEER'}).waitFor()
  assert.equal(await button(response, '답글').count(), 0)
  assert.deepEqual(await mobile.locator('#threads .comment').evaluateAll(items => items.map(el => el.dataset.id)), [id, replyId, another.id])
  assert.ok(await mobile.evaluate(() => document.documentElement.scrollWidth <= innerWidth))
  assert.ok(await response.evaluate(el => el === document.activeElement))
  await edit(mobile, replyId, '2층에서 만나요')
  await denied(save(mobile, {id, body:'타인 댓글 수정'}))
  await denied(remove(mobile, id))
  await denied(save(pc, {id:replyId, body:'타인 답글 수정'}))
  await denied(remove(pc, replyId))
  await denied(save(pc, {parentId:replyId, body:'두 번째 단계'}))
  for (const destination of [board, 'allstaff']) {
    const other = await success(write(pc, destination, 'other' + destination))
    await denied(save(pc, {board:destination, oid:other.oid, parentId:id, body:'부모 불일치'}))
  }
  const updated = await success(api(pc, 'save', {...article, revision, title:'일정 확정', body:'확정 내용'}, true))
  assert.deepEqual((await list(pc)).map(item => item.body).sort(), ['장소가 어디인가요?', '준비 자료는?', '2층에서 만나요'].sort())

  // 화면을 연 뒤 설정을 바꿔, 이미 열린 작성란의 재시도도 서버가 막는지 확인한다.
  await draft.fill('보존할 문안')
  await change('rights-YN')
  await submit.click()
  await pc.locator('#newComment [role=alert]').waitFor()
  assert.equal(await draft.inputValue(), '보존할 문안')
  for (const flags of ['YN', 'NN', 'NY', 'YY']) {
    await change('rights-' + flags)
    const writeAllowed = flags[0] === 'Y'
    const commentAllowed = flags[1] === 'Y'
    await pc.goto(url)
    await text(pc, '2층에서 만나요').waitFor()
    assert.equal(await pc.locator('#modify').isVisible(), writeAllowed)
    assert.equal(await draft.isVisible(), commentAllowed)
    for (const name of ['답글', '수정', '삭제']) {
      assert.equal(await button(row(pc, id), name).isVisible(), commentAllowed)
    }
    assert.equal(await button(row(pc, replyId), '수정').isVisible(), false)
    await mobile.goto(url)
    await text(mobile, '2층에서 만나요').waitFor()
    for (const name of ['수정', '삭제']) {
      assert.equal(await button(response, name).isVisible(), commentAllowed)
    }
    const post = write(pc, board, 'write' + flags)
    if (writeAllowed) await success(post)
    else await denied(post)
    if (commentAllowed) {
      const note = await success(save(pc, {body:'임시 댓글'}))
      const child = await success(save(mobile, {parentId:note.id, body:'임시 답글'}))
      await success(save(mobile, {id:child.id, body:'답글 변경'}))
      assert.ok((await remove(mobile, child.id)).ok())
      assert.ok((await remove(pc, note.id)).ok())
    } else {
      await denied(save(pc, {body:'추가 차단'}))
      await denied(save(mobile, {parentId:id, body:'답글 차단'}))
      await denied(save(pc, {id, body:'수정 차단'}))
      await denied(remove(pc, id))
      await denied(save(mobile, {id:replyId, body:'답글 수정 차단'}))
      await denied(remove(mobile, replyId))
    }
    assert.equal((await list(pc)).length, 3)
  }

  const deleteParent = button(row(pc, id), '삭제')
  await deleteParent.click()
  await pc.locator('#keep').click()
  assert.equal((await list(pc)).find(item => item.id === id).body, '장소가 어디인가요?')
  await deleteParent.click()
  await pc.locator('#confirmDelete').click()
  await pc.locator('#threads').getByText('삭제된 댓글입니다', {exact:true}).waitFor()
  assert.equal(await row(pc, id).innerText(), '삭제된 댓글입니다')
  assert.equal(await row(pc, id).locator('button').count(), 0)
  await text(pc, '2층에서 만나요').waitFor()
  const placeholder = (await list(mobile)).find(item => item.id === id)
  assert.ok(placeholder.deleted && !placeholder.author && !placeholder.body)
  await denied(save(mobile, {parentId:id, body:'삭제된 댓글에 답글'}))
  await mobile.reload()
  await button(response, '삭제').click()
  await mobile.locator('#confirmDelete').click()
  await response.waitFor({state:'detached'})
  assert.deepEqual((await list(mobile)).map(item => item.id), [another.id])

  const leaveNote = await success(save(mobile, {body:'부서 전용'}))
  await change('leave')
  const lostAccess = async (page, ownId) => {
    await denied(read(page))
    await denied(save(page, {body:'읽기 불가'}))
    await denied(save(page, {id:ownId, body:'쓰기 불가'}))
    await denied(remove(page, ownId))
    await page.goto(url)
    await page.locator('#error').waitFor()
    assert.equal(await page.locator('#threads .comment').count(), 0)
  }
  await lostAccess(pc, another.id)
  assert.equal((await list(mobile)).length, 2)
  await change('return')
  assert.ok((await api(pc, 'remove', {...article, revision:updated.revision}, true)).ok())
  await lostAccess(mobile, leaveNote.id)
})
