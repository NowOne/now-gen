import { buildMessages, type Row, type Screen } from '../contracts'
import templates from '../data/templates.json'

// Express는 공식 컴파일러로만 변환한다. 화면에 포함된 코드를 실행하지 않는다.
export async function compileStudio(text: string, screen: Screen) {
  if (text.length > 65536) throw Error('Express 입력 길이 초과')
  const {compileExpression} = await import('./studioCompiler')
  return compileExpression(text, screen.route)
}

function same(a: unknown, b: unknown): boolean {
  if (a === b) return true
  if (!a || !b || typeof a !== 'object' || typeof b !== 'object' || Array.isArray(a) !== Array.isArray(b)) return false
  return Object.keys(a).length === Object.keys(b).length &&
    Object.entries(a).every(([key,value]) => Object.hasOwn(b,key) && same(value,(b as Row)[key]))
}

export function studioInput(input: Row, screen: Screen): Row {
  if (!input || typeof input !== 'object' || Array.isArray(input)) throw Error('화면 정의 형식 오류')
  const direct = Object.hasOwn(input,'createSurface')
  if (!direct && !Object.hasOwn(input,'surface')) return input
  const surface = (direct ? input : input.surface) as ReturnType<typeof buildMessages>[number]
  const expected = structuredClone(buildMessages(screen)[0])
  const body = surface.createSurface?.components?.find(item => item.id === 'body')
  const original = expected.createSurface.components.find(item => item.id === 'body')!
  if (!body || !['Row','Column'].includes(body.component) || !Array.isArray(body.children)
    || !same([...original.children!].sort(),[...body.children].sort())) throw Error('배치 오류')
  original.component = body.component
  original.children = body.children
  if (!same(surface,expected)) throw Error('허용된 A2UI 1.0 화면과 일치하지 않습니다.')
  const layout = {component:body.component, children:body.children}
  if (!direct && !same(input.body,layout)) throw Error('저장된 배치가 다릅니다.')
  return direct ? {...templates[screen.route as keyof typeof templates], body:layout, surface} : input
}
