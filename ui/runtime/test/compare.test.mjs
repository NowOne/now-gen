import { applyDirect } from './direct-screen.mjs'
import { expect, test } from 'vitest'
import { pairedStats, assertEquivalent } from './compare.mjs'

test('같은 요구를 교대로 실행하고 합산 시간과 개별 배율을 구분한다', () => {
  expect(
    pairedStats([
      { direct: 8, ai: 4 },
      { ai: 2, direct: 2 },
    ]),
  ).toEqual({
    pairs: 2,
    ratio: 10 / 6,
    median: 1.5,
    min: 1,
    max: 2,
  })
  expect(() => pairedStats([{ direct: 1 }])).toThrow()
  expect(() => pairedStats([])).toThrow()
})

test('파일 키 순서는 허용하되 열 순서와 서버 뷰가 다르면 비교하지 않는다', () => {
  const first = { columns: ['name', 'status'], view: 'admin/Review' }
  assertEquivalent(first, { view: first.view, columns: first.columns })
  expect(() => assertEquivalent(first, { ...first, columns: [...first.columns].reverse() })).toThrow()
  expect(() => assertEquivalent(first, { ...first, view: 'admin/Other' })).toThrow()
})

test('직접 작성 비교는 원본에서 실행되지 않는다', async () => {
  await expect(applyDirect(process.cwd())).rejects.toThrow()
})
