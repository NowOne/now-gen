import { expect, test, vi } from 'vitest'
import { screens, operations } from '../src/contracts'
import { isImmutable, buildInput, search, mutation, editable } from '../src/domain/policy'
import { load } from '../src/network/api'
import { loadCachePage } from '../src/domain/cache'
vi.mock('../src/network/api', () => ({ t: (s: string) => s, load: vi.fn() }))

function grid(route: string) {
  const s = screens.find((x) => x.route === route)!
  const w = s.widgets.find((x) => x.kind === 'Grid')!
  return { s, w }
}

test('사용자 목록은 아이디와 이름만 앞부분으로 검색하고 이메일은 일치 조건을 사용한다', () => {
  const { s, w } = grid('hr-user')
  const filters = { userId: 'lee', userName: '이', userEmail: 'lee@example.invalid' }
  expect(search(s, w, undefined, filters, 0, 10, []).searchParam.columnList).toEqual([
    { column: 'userId', keyword: 'lee', opType: 'LIKE_LAST' },
    { column: 'userName', keyword: '이', opType: 'LIKE_LAST' },
    { column: 'userEmail', keyword: 'lee@example.invalid', opType: 'EQUAL' },
  ])
})

test('부서 소속의 조회와 편집은 선택된 부서를 따르고 사용자 ID를 바꾸지 않는다', () => {
  const { s, w } = grid('hr-dept-user')
  const parent = { oid: 'dept' }
  const vars = search(s, w, parent, { groupOid: 'other' }, 2, 20, [])
  expect(vars.searchParam).toMatchObject({
    page: 2,
    size: 20,
    columnList: [{ column: 'groupOid', keyword: 'dept' }],
  })
  const input = buildInput(
    s,
    w,
    { userOid: 'other', groupOid: 'other' },
    { oid: 'membership', userOid: 'user' },
    parent,
  )
  expect(input).toMatchObject({ oid: 'membership', userOid: 'user', groupOid: 'dept' })
  expect(mutation(w, 'delete', input)).toEqual({ name: 'removeHrGroupUser', vars: { oid: 'membership' } })
  expect(() => mutation(w, 'unlock', input)).toThrow()
})
test.each(['am-resource-perm', 'am-menu-perm'])(
  '%s 권한 연결과 해제는 상위 자원과 선택 권한만 전달한다',
  (route) => {
    const { s, w } = grid(route)
    const parent = { oid: 'resource' }
    expect(editable(s, w).map((f) => f.name)).toEqual(['permOid'])
    const input = buildInput(s, w, { permOid: 'permission' }, {}, parent)
    expect(mutation(w, 'create', input, parent)).toEqual({
      name: 'addPermListAmResource',
      vars: { oid: 'resource', permList: ['permission'] },
    })
    expect(mutation(w, 'delete', input, parent)).toEqual({
      name: 'removePermAmResource',
      vars: { oid: 'resource', permOid: 'permission' },
    })
  },
)
test('게시물 연결 삭제 시 복합 식별자만 전송한다', () => {
  const { w } = grid('cms-content-board')
  const input = { cntOid: 'content', boardOid: 'board' }
  expect(mutation(w, 'delete', { ...input, cntTitle: 'ignored' })).toEqual({
    name: 'deletePostCmsContentBoard',
    vars: { input },
  })
})
test.each([
  ['hr-user', 'HrUserMeta', 'userOid'],
  ['hr-dept', 'HrGroupMeta', 'groupOid'],
  ['am-perm-subject', 'AmPermSubjectCond', 'permSubjectOid'],
  ['login-user-info', 'ShareIpFilter', 'entityOid'],
  ['flm-attach', 'FlmFileItem', 'fileOid'],
  ['cms-content', 'CmsContentReview', 'cntOid'],
  ['cms-content-taxon', 'CmsContentTaxon', 'cntOid'],
])('%s 보조 창은 상위 레코드와 연결한다', async (route, entity, key) => {
  const { childPanels } = await import('../src/domain/relations')
  const s = screens.find((s) => s.route === route)!
  const source = s.widgets.find((w) => w.kind === 'Grid') ?? s.widgets[0]
  const child = childPanels(s, source).find((p) => p.widget.entity === entity)!
  const vars = search(s, child.widget, { oid: 'parent' }, { [key]: 'wrong' }, 0, 10, [])
  expect(vars.searchParam.columnList).toContainEqual({ column: key, keyword: 'parent', opType: 'EQUAL' })
  if (child.widget.operations.create)
    expect(buildInput(s, child.widget, { [key]: 'wrong' }, {}, { oid: 'parent' })).toMatchObject({
      [key]: 'parent',
    })
})
test('자원에 복수 권한을 중복 없이 연결한다', () => {
  const { w } = grid('am-resource-perm')
  const action = mutation(w, 'create', { permOid: 'one,two,one' }, { oid: 'res' })
  expect(action.vars).toEqual({ oid: 'res', permList: ['one', 'two'] })
})
test.each(['share-solidcache', 'share-dbcache'])('%s 캐시 키는 바이너리 필터 대신 응답에서 비교한다', async (route) => {
  const { s, w } = grid(route)
  const filters = { cacheKey: '키', cacheGroup: '그룹' }
  const params = search(s, w, undefined, filters, 0, 10, [])
  expect(params.cacheKey).toEqual('키')
  expect(params.searchParam.columnList).toEqual([{ column: 'cacheGroup', keyword: '그룹', opType: 'EQUAL' }])
  const mockLoad = vi.mocked(load)
  mockLoad.mockReset()
  mockLoad.mockResolvedValueOnce({ list: Array.from({ length: 100 }, (_, n) => ({ cacheKey: String(n) })), total: 101 })
  mockLoad.mockResolvedValueOnce({ list: [{ cacheKey: '키' }], total: 101 })
  const signal = new AbortController().signal
  const result = await loadCachePage(s.operation, params.searchParam, '키', signal)
  expect(result).toEqual({ list: [{ cacheKey: '키' }], total: 1 })
  expect(mockLoad).toHaveBeenCalledTimes(2)
  expect(mockLoad).toHaveBeenLastCalledWith(s.operation, {searchParam:{ ...params.searchParam, page: 1, size: 100 }}, signal)
})

test('게시물 수정 시 원본의 콘텐츠 ID와 선택 게시판을 유지한다', () => {
  const { s, w } = grid('cms-content-board')
  const input = buildInput(s, w,
    { cntOid: 'wrong', boardOid: 'wrong', cntTitle: '제목', cntBody: '본문' },
    { oid: 'link', cntOid: 'content' },
    { oid: 'board' },
  )
  expect(mutation(w, 'update', input)).toMatchObject({
    name: 'updatePostCmsContentBoard',
    vars: { input: { cntOid: 'content', boardOid: 'board', cntTitle: '제목', cntBody: '본문' } },
  })
})

test('새 부서 사용자 화면에서도 부서 조건과 직무 편집을 유지한다', () => {
  const { s, w } = grid('hr-dept-user')
  const source = { ...s, origin: s.route, route: 'membership-review' }
  expect(editable(source, w).map(f => f.name)).toContain('jobOid')
  expect(search(source, s.widgets[0], undefined, {}, 0, 10, []).searchParam.columnList)
    .toContainEqual({ column: 'groupType', keyword: 'DEPT', opType: 'EQUAL' })
})

test('웹훅 수정은 0과 정수를 보존하고 비어 있는 시간은 전송하지 않는다', () => {
  const { s, w } = grid('cms-webhook')
  const input = buildInput(s, w, { retryCount: '0', timeoutMs: '3000', deleteTime: '' }, { oid: 'hook' })
  expect(input).toEqual({ oid: 'hook', retryCount: 0, timeoutMs: 3000 })
})

test('미리보기 경로만 고칠 때 같은 날짜의 만료 시각을 자정으로 바꾸지 않는다', () => {
  const { s, w } = grid('cms-preview-token')
  const current = { oid: 'preview', expireTime: Date.parse('2030-02-01T17:32:10.012Z') }
  const values = { cntPath: '/edited', expireTime: '2030-02-01' }
  expect(buildInput(s, w, values, current)).toMatchObject({ ...current, cntPath: '/edited' })
  expect(buildInput(s, w, { expireTime: '2030-02-02' }, current).expireTime).toBe(Date.parse('2030-02-02'))
})

test('게시물 수정 전 비교는 게시판 연결의 수정 시각 대신 편집에 사용한 콘텐츠 리비전을 조회한다', async()=>{
  const {recordSource}=await import('../src/domain/policy')
  const {w}=grid('cms-content-board')
  const link={oid:'link',cntOid:'content',draftRevOid:'revision'}
  expect(recordSource(w,link)).toEqual({lookup:'getCmsContent',oid:'content',post:true})
  expect(recordSource(grid('share-code').w,{oid:'code'})).toEqual({lookup:'getShareCode',oid:'code',post:false})
})

test('REQ-040.6 발행 이력은 직접 등록·편집·삭제할 수 없다', () => {
  const { w } = grid('cms-content-pub-event')
  expect(isImmutable(w)).toBe(true)
})

test('REQ-040.6 예약과 게시 중단은 각각 선택한 작업본과 공개본을 보낸다', () => {
  expect(operations.scheduleCmsContentPubEvent).toContain('draftRevOid: $draftRevOid')
  expect(operations.publishImmediatelyCmsContent).toContain('draftRevOid: $draftRevOid')
  expect(operations.stopPublicationCmsContent).toContain('liveRevOid: $liveRevOid')
  expect(operations.publicationCmsContent).toContain('scheduleEnabled')
})
