import type { QueryClient } from '@tanstack/react-query'

export async function refreshRecords(client: QueryClient, route: string) {
  const queryKey = ['records', route]
  // 첫 응답이 없으면 invalidateQueries도 진행 중인 요청을 재사용하므로 저장 전 조회만 먼저 취소한다.
  await client.cancelQueries({ queryKey, type: 'active', predicate: query => query.state.data === undefined })
  await client.invalidateQueries({ queryKey })
}
