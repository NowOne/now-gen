import { readFileSync, writeFileSync } from 'node:fs'
import assert from 'node:assert/strict'
import screens from '../src/data/screens.json' with { type: 'json' }

function suite(path) {
  const { summary, results } = JSON.parse(readFileSync(path, 'utf8'))
  assert.equal(summary.failed, 0)
  assert.equal(results.length, screens.length)
  const index = new Map(results.map((r) => [r.route, r]))
  assert.equal(index.size, screens.length)
  return { index, checks: results.reduce((n, row) => n + row.checks.length, 0), empty: summary.empty }
}
const h2 = suite('../../solutions/admin/build/a2ui-coverage.json')
const fixture = suite('build/a2ui-fixture-coverage.json')
const mutations = [...h2.index.values()].filter((row) => row.changes)
for (const row of h2.index.values())
  if (row.empty.length) assert.ok(row.changes, row.route + ' 실제 데이터 검증 누락')
const names = {
  open: '진입',
  refresh: '재조회',
  'tree-filter': '트리 검색',
  'collapse-expand': '접기와 펼치기',
  select: '선택',
  resize: '행 수',
  'load-child': '하위 조회',
  'create-form': '등록 폼',
  search: '검색',
  reset: '초기화',
  sort: '정렬',
  detail: '상세',
  'edit-form': '수정 폼',
  actions: '작업 메뉴',
}
const lines = [
  '# 관리자 화면별 동작 검사',
  '',
  '기본 탐색은 H2에서 ' +
    h2.checks +
    '회, 고정 응답에서 ' +
    fixture.checks +
    '회 실행했다. 하위 목록의 재탐색을 포함하며 폼 열기와 실제 저장은 구분한다.',
  '',
  '## 실제 데이터 변경과 재조회',
  '',
  `기본 탐색에서 빈 목록이 있던 화면은 ${h2.empty}개다. 새 H2에서 아래 ${mutations.length}개 화면을 검증했다. 권한은 연결 집합의 변화, 검토 이력은 생성과 변경 금지를 확인한다.`,
  '',
  '| 화면 | 경로 | H2에서 검증한 결과 |',
  '|---|---|---|',
  ...screens
    .filter((s) => h2.index.get(s.route)?.changes)
    .map((s) => '| ' + [s.title, s.route, h2.index.get(s.route).changes].join(' | ') + ' |'),
  '',
  '## 기본 탐색',
  '',
  '실행 방법은 [개발 안내](../../docs/now-gen/web.md)를 따른다. 두 결과가 모두 성공한 뒤 ui/runtime에서 `node test/coverage-report.mjs`를 실행하면 이 표를 갱신한다.',
  '',
  '| 화면 | 경로 | H2 | 고정 응답 | 실제 서버에서 확인한 동작 | H2 초기 빈 목록 |',
  '|---|---|---:|---:|---|---|',
]
for (const s of screens) {
  const row = h2.index.get(s.route)
  const synthetic = fixture.index.get(s.route)
  assert.ok(row && synthetic && !row.failure && !synthetic.failure)
  const actions = [...new Set(row.checks.map((c) => c.split('/').at(-1)))].map((c) => names[c] ?? c)
  lines.push(
    '| ' +
      [
        s.title,
        s.route,
        row.checks.length,
        synthetic.checks.length,
        actions.join(', '),
        row.empty.join(', ') || '없음',
      ].join(' | ') +
      ' |',
  )
}
writeFileSync('../../aiworks/records/now-js-screen-coverage.md', lines.join('\n') + '\n')
console.log(screens.length, h2.checks, fixture.checks)
