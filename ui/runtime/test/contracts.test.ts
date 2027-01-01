import { expect, test } from 'vitest'
import { screens, fields, operations, propose, buildMessages } from '../src/contracts'
import baseline from './routes.json'
test('배포 전 57개 화면의 조회·업무 위젯·서버 연결을 유지한다', () => {
  expect(baseline.length).toBe(57)
  for (const [route, view, query, , , ...widgets] of baseline) {
    const screen = screens.find((s) => s.route === route)!
    expect(screen.view).toBe(view)
    expect(screen.operation).toBe(query)
    expect(screen.widgets.map((w) => w.id)).toEqual(widgets)
    const surface = buildMessages(screen)[0].createSurface
    expect(surface.components.map((c) => c.id)).toEqual(expect.arrayContaining(['root', ...widgets]))
    for (const w of screen.widgets) {
      expect(fields[w.entity], w.entity).toBeTruthy()
      for (const op of Object.values(w.operations)) expect(operations[op], op).toBeTruthy()
    }
  }
})
test('한 줄로 저장한 GraphQL 정의가 주석으로 잘리지 않는다', () => {
  for (const [name, query] of Object.entries(operations)) {
    expect(query, name).not.toContain('#')
    expect(query.split('{').length, name).toEqual(query.split('}').length)
    expect(query.split('{')[0], name).toContain(name)
  }
})
test('허용하지 않은 변경과 권한 확대 거부', () => {
  for (const patch of [
    { pageSize: 0 },
    { route: '../escape' },
    { adapter: 'eval' },
    { pageSize: 2001 },
    { query: 'foo' },
  ])
    expect(() => propose(screens[0], patch)).toThrow()
})
