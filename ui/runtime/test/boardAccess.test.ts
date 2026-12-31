import { describe, expect, it, vi } from 'vitest'
import { boardInput, accessSummary, isPublicBoard } from '../src/domain/BoardAccess'

vi.mock('../src/network/api', () => ({ t: (ko:string) => ko }))
const departments = [{ oid: 'd', name: '개발팀' }]
const staff = { boardScope:'STAFF_DEPT', deptOid:'d', writeYn:'Y', commentYn:'N' }
describe('게시판 읽기와 쓰기 범위', () => {
  it('저장할 대상과 두 권한을 각각 표시한다', () => {
    expect(accessSummary(staff, departments)).toBe('개발팀만 읽기 · 글쓰기 가능 · 댓글과 답글 불가')
    expect(accessSummary({...staff, boardScope:'STAFF', writeYn:'N', commentYn:'Y'}, [])).toBe(
      '같은 회사 재직 직원만 읽기 · 글쓰기 불가 · 댓글과 답글 가능')
  })
  it('부서를 확인하지 못하면 저장하지 않는다', () => {
    expect(() => boardInput({}, {}, staff, [])).toThrow()
    expect(() => boardInput({}, {}, {...staff, deptOid:''}, departments)).toThrow()
  })
  it('공개 설정은 보존하고 공개와 사내 사이의 전환은 막는다', () => {
    const original = { oid:'a', boardType:null, boardName:'공지' }
    expect(boardInput(original, original, { boardScope:'PUBLIC' }, [])).toEqual(original)
    expect(() => boardInput(original, original, staff, departments)).toThrow()
    expect(() => boardInput(original, {oid:'a', boardType:'STAFF'}, {boardScope:'PUBLIC'}, [])).toThrow()
    expect(() => boardInput({boardType:'staff'}, {}, {boardScope:'PUBLIC'}, [])).toThrow()
  })
  it('부서에서 자유게시판으로 바꾸면 이전 부서와 공개 설정을 보내지 않는다', () => {
    expect(boardInput({oid:'a', boardName:'소식', ownerUserOid:'x', parentOid:'p'}, {oid:'a',boardType:'STAFF_DEPT'},
      {...staff, boardScope:'STAFF'}, departments)).toEqual({
      oid:'a', boardName:'소식', boardType:'STAFF', deptOid:null, writeYn:'Y', commentYn:'N', parentOid:null, defaultYn:'N'
    })
  })
})

it('공개 글 연결과 필터에는 기존 공개 게시판만 제공한다', () => {
  const boards = [null, 'POST', 'STAFF', 'STAFF_DEPT'].map(boardType => ({ boardType }))
  expect(boards.filter(isPublicBoard)).toEqual(boards.slice(0,2))
})
