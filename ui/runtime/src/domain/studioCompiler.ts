import { Catalog, ExpressCompiler } from '@a2ui/agent'
import catalog from '../../../catalog/a2ui-admin.express.catalog.json'
import type { Row } from '../contracts'

const compiler = new ExpressCompiler(Catalog.fromJson(catalog, '1.0'), '1.0')
export function compileExpression(text: string, route: string) {
  const messages = compiler.compile(text, route)
  if (messages.length !== 1 || !('createSurface' in messages[0])) throw Error('A2UI 화면 하나만 지정하세요.')
  return messages[0] as unknown as Row
}
