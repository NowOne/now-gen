import { Catalog, ExpressCompiler } from '@a2ui/agent'
import catalog from '../../catalog/a2ui-admin.express.catalog.json' with { type: 'json' }
import { body } from '../src/schema.ts'
const compiler = new ExpressCompiler(Catalog.fromJson(catalog, '1.0'), '1.0')
export function compile(screen) {
  const ids = body(screen)
  const expr = [
    'root = Column(children=[' + ['title', 'body', ...screen.dialogs].join(', ') + '])',
    'title = Text(text=$/title)',
    'body = ' +
      (screen.direction ?? (ids.length > 1 ? 'Row' : 'Column')) +
      '(children=[' +
      ids.join(', ') +
      '])',
    ...screen.widgets.map(
      (w) => w.id + ' = ' + w.component + '(kind="' + w.kind + '", entity="' + w.entity + '")',
    ),
  ].join('\n')
  const [message] = compiler.compile(expr, screen.route)
  if (!message.createSurface || message.createSurface.components.length !== screen.widgets.length + 3)
    throw Error(screen.route)
  return message
}
