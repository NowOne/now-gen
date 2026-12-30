import { type Row } from '../contracts'
import { load } from '../network/api'

// 서버에서 권한과 그룹 조건을 적용하고 문자열로 변환된 키를 비교한다.
// 각 응답의 일치 행 중 현재 페이지 범위만 보관한다.
export async function loadCachePage(
  operation: string,
  searchParam: Row & { page: number; size: number },
  key: string,
  signal: AbortSignal,
) {
  const list: Row[] = []
  const offset = searchParam.page * searchParam.size
  let total = 0
  const size = 100
  for (let page = 0; ; page++) {
    signal.throwIfAborted()
    const batch = await load(operation, { searchParam: { ...searchParam, page, size } }, signal)
    for (const row of batch.list) {
      if (row.cacheKey !== key) continue
      if (total >= offset && list.length < searchParam.size) list.push(row)
      total++
    }
    if (!batch.list.length || (page + 1) * size >= batch.total) break
  }
  return { list, total }
}
