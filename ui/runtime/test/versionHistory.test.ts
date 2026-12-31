import { expect, test, vi } from 'vitest'
import { compareText, historyRows } from '../src/domain/VersionHistory'

vi.mock('../src/network/api', () => ({ t: (s: string) => s, admin: '/adm' }))

test('두 버전에서 바뀐 구간을 찾을 때 한글과 이모지를 온전하게 유지한다', () => {
  expect(compareText('봄 🌸 소식', '봄 🌹 소식')).toEqual(['봄 ', '🌸', '🌹', ' 소식'])
  expect(compareText('사내 소식', '사내 새 소식')).toEqual(['사내 ', '', '새 ', '소식'])
  expect(compareText('공지', '')).toEqual(['', '공지', '', ''])
  expect(compareText('공지', '공지')).toEqual(['공지', '', '', ''])
})

test('같은 글에 속한 사용 가능한 버전만 최신순으로 비교한다', () => {
  const rows = [
    { oid: 'one', cntOid: 'post', versionNo: 1, itemStatus: 'ENABLED' },
    { oid: 'other', cntOid: 'another', versionNo: 2, itemStatus: 'ENABLED' },
    { oid: 'two', cntOid: 'post', versionNo: 2, itemStatus: 'ENABLED' },
    { oid: 'deleted', cntOid: 'post', versionNo: 3, itemStatus: 'DELETED' },
  ]
  expect(historyRows(rows, 'post').map(row => row.oid)).toEqual(['two', 'one'])
  expect(rows[0].oid).toBe('one')
})
