import { z } from 'zod'
const id = z.string().regex(/^[A-Za-z][A-Za-z0-9_]*$/)
export const route = z
  .string()
  .regex(/^[a-z][a-z0-9]*(?:-[a-z0-9]+)*$/)
  .max(74)
const mapping = z.record(id, z.string().regex(/^[\w-]+$/))
export const widget = z.strictObject({
  id,
  entity: id,
  component: id,
  kind: id,
  operations: z.record(id, id),
  binding: z
    .strictObject({
      source: id,
      event: z.literal('select'),
      filter: mapping.optional(),
      edit: mapping.optional(),
      subTitle: id.optional(),
    })
    .optional(),
})
export const display = z.strictObject({
  title: z.string().trim().min(1).max(100),
  pageSize: z.number().int().min(1).max(1000),
  direction: z.enum(['Row', 'Column']).optional(),
  reverse: z.boolean().optional(),
  columns: z.array(id).min(1).optional(),
  search: z.array(id).optional(),
})
export const screenSchema = display
  .extend({
    route,
    view: z.string().regex(/^admin\/\w+$/),
    flow: route,
    origin: route.optional(),
    operation: id,
    toggle: z.enum(['filters', 'branches']).nullable(),
    primary: id,
    dialogs: z.array(id),
    widgets: z.array(widget).min(1),
    controls: z.boolean().optional(),
  })
  .strict()
  .superRefine((s, ctx) => {
    const seen = new Set<string>()
    for (const w of s.widgets) {
      if (w.id !== w.kind + '_' + w.entity || seen.has(w.id) || (w.binding && !seen.has(w.binding.source)))
        ctx.addIssue({ code: 'custom', message: '잘못된 위젯 연결 ' + w.id })
      seen.add(w.id)
    }
    if (!seen.has(s.primary) || s.dialogs.some((k) => !seen.has(k)) || s.dialogs.includes(s.primary))
      ctx.addIssue({ code: 'custom', message: '잘못된 주 위젯 또는 대화 상자' })
  })
export type Screen = z.infer<typeof screenSchema>
export type Widget = z.infer<typeof widget>
export function propose(screen: Screen, patch: unknown): Screen {
  const settings = display.partial().parse(patch)
  if (!Object.keys(settings).length) throw Error('변경이 없습니다.')
  return screenSchema.parse({ ...screen, ...settings })
}
export function body(screen: Screen) {
  const ids = screen.widgets.filter((w) => !screen.dialogs.includes(w.id)).map((w) => w.id)
  return screen.reverse ? ids.reverse() : ids
}
