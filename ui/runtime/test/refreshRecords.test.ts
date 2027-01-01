import { QueryClient, QueryObserver } from '@tanstack/react-query'
import { expect, it } from 'vitest'
import { refreshRecords } from '../src/network/refreshRecords'

it('등록 전의 느린 첫 조회가 새 게시판을 덮지 않고 다른 화면의 조회는 계속된다', async () => {
  const client = new QueryClient()
  let finishFirst!: (rows: string[]) => void
  let finishOther!: (rows: string[]) => void
  const first = new Promise<string[]>(resolve => { finishFirst = resolve })
  const other = new Promise<string[]>(resolve => { finishOther = resolve })
  let calls = 0
  const tree = new QueryObserver(client, {
    queryKey: ['records', 'cms-board', 'Tree_CmsBoard', {}],
    queryFn: () => ++calls === 1 ? first : Promise.resolve(['기존', '신규']),
  })
  const stop = tree.subscribe(() => {})
  const pending = client.fetchQuery({ queryKey: ['records', 'cms-content'], queryFn: () => other })
  try {
    const updated = refreshRecords(client, 'cms-board')
    finishFirst(['기존'])
    finishOther(['문서'])
    await updated
    expect(calls).toBe(2)
    expect(tree.getCurrentResult().data).toEqual(['기존', '신규'])
    expect(await pending).toEqual(['문서'])
  } finally {
    stop()
    client.clear()
  }
})
