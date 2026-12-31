import test from 'node:test'
import assert from 'node:assert/strict'
import { boardFor, listUrl, changed, submitOnce, commentThreads, commentActions, saveShortcut } from '../../../components/content/starter/src/main/resources/staff/boards.js'

test('메뉴에서 지정한 게시판을 찾지 못하면 다른 게시판에 연결하지 않는다', () => {
  const menu = [{oid: 'a'}, {oid: 'b'}]
  assert.equal(boardFor(menu, null), menu[0])
  assert.equal(boardFor(menu, 'b'), menu[1])
  assert.equal(boardFor(menu, 'revoked'), undefined)
  assert.equal(boardFor(menu, ''), undefined)
  assert.equal(boardFor([], null), undefined)
})

test('상세에서 목록으로 돌아갈 때 검색어, 페이지와 선택한 항목을 보존한다', () => {
  const url = new URL(listUrl('dev', '팀 & 사내', 2, 'x'), 'https://example.org')
  assert.equal(url.pathname, '/staff/boards')
  assert.deepEqual(Object.fromEntries(url.searchParams), {board:'dev', q:'팀 & 사내', page:'2'})
  assert.equal(url.hash, '#post-x')
})

test('원복하면 이탈 보호를 해제하고 첨부 교체와 삭제는 변경으로 본다', () => {
  const post = {title:'글', body:'본문', fileOid:'f'}
  assert.equal(changed(post, post.title, post.body, false, false), false)
  assert.equal(changed(post, post.title, post.body, true, false), true)
  assert.equal(changed(post, post.title, post.body, false, true), true)
  assert.equal(changed(null, '첫 글', '', false, false), true)
})

test('저장 중 연속 호출을 막고 실패하면 다시 시도한다', async () => {
  let count = 0
  const save = submitOnce(async () => {
    count++
    if (count === 1) throw Error('conflict')
  })
  const first = save()
  await save()
  await assert.rejects(first, /conflict/)
  assert.equal(count, 1)
  await save()
  assert.equal(count, 2)
})

test('댓글 시간순과 삭제된 원댓글 자리를 유지하고 답글은 한 단계만 연결한다', () => {
  const removed = {id:'a', deleted:true}
  const other = {id:'b'}
  const first = {id:'r', parentId:'a'}
  const last = {id:'s', parentId:'a'}
  assert.deepEqual(commentThreads([removed, other, first, {id:'nested', parentId:'r'}, last, {id:'lost', parentId:'none'}]), [
    {comment:removed, replies:[first,last]}, {comment:other, replies:[]}
  ])
})

test('글쓰기와 독립적으로 댓글 허용 여부와 작성자에 따라 답글과 관리 동작을 구분한다', () => {
  const own = {mine:true}
  assert.deepEqual(commentActions({write:true, comment:false}, own), [])
  const board = {write:false, comment:true}
  assert.deepEqual(commentActions(board, own), ['답글','수정','삭제'])
  assert.deepEqual(commentActions(board, {parentId:'a', mine:true}), ['수정','삭제'])
  assert.deepEqual(commentActions(board, {deleted:true, mine:true}), [])
  assert.deepEqual(commentActions(board, {}), ['답글'])
  assert.deepEqual(commentActions(board, {parentId:'a'}), [])
})

test('조합 중인 한글과 줄바꿈은 전송하지 않고 Ctrl 또는 Command와 Enter로 등록한다', () => {
  const key = {key:'Enter', ctrlKey:true}
  assert.equal(saveShortcut({...key,isComposing:true}),false)
  assert.equal(saveShortcut({...key,keyCode:229}),false)
  assert.equal(saveShortcut({key:'Enter'}),false)
  assert.equal(saveShortcut(key),true)
  assert.equal(saveShortcut({key:'Enter', metaKey:true}),true)
})
