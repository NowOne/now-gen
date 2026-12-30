import type { Field, Row } from '../contracts'
import { admin, request } from './api'

// 조회 폼이 실제로 선언한 문자열 조건만 허용한다. 편집 값·권한·회사·동작은 전송할 수 없다.
export function allowedFilters(fields: Field[], raw: Row) {
  const conditions: Record<string, string> = {}
  for (const field of fields) {
    const value = raw?.[field.name]
    if (typeof value !== 'string' || !value) continue
    if (field.choices && !field.choices.some(option => option.value === value)) continue
    conditions[field.name] = value
  }
  return conditions
}

// AUTO 공개 값은 페이지 번호뿐이다. 페이지 크기·정렬과 임의 참조는 현재 탭의 이력에서 한 번만 읽는다.
export async function reopenSearch(
  page: string, index: number, size: number, fields: Field[], draft: Row,
  sorting: { id: string; desc: boolean }[],
) {
  const url = new URL(location.href)
  const conditions = allowedFilters(fields, draft)
  let reference: string | undefined
  if (Object.keys(conditions).length) {
    const response = await request(admin + '/api/state', {
      method: 'POST', body: JSON.stringify({ page, value: JSON.stringify(conditions) }),
    })
    reference = response?.reference
    if (!reference) throw Error('검색 상태를 저장할 수 없습니다.')
  }
  if (location.href !== url.href) return
  url.searchParams.set('nowPage', String(index + 1))
  history.replaceState({ ...history.state, nowSearch: { page, size, reference, sorting } }, '', url)
  location.reload()
}

export async function restoreSearch(page: string, fields: Field[], defaultSize: number, signal: AbortSignal) {
  const url = new URL(location.href)
  const requested = Number(url.searchParams.get('nowPage'))
  const { nowSearch, ...other } = history.state ?? {}
  url.searchParams.delete('nowPage')
  history.replaceState(other, '', url)
  const index = Number.isSafeInteger(requested) && requested > 0 && requested <= 1000000 ? requested - 1 : 0
  const local = nowSearch?.page === page ? nowSearch : undefined
  const size = [10,20,30,50,100,defaultSize].includes(local?.size) ? local.size : defaultSize
  const sorting: unknown = local?.sorting
  if (!local?.reference) return { index, size, sorting, conditions: {} }
  const response = await request(admin + '/api/state/consume', {
    method: 'POST', signal,
    body: JSON.stringify({ page, reference: local.reference }),
  })
  return { index, size, sorting, conditions: allowedFilters(fields, JSON.parse(response.value)) }
}
