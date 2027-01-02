import { route as routeName } from '../schema'
import { shortcuts } from './shortcuts'
import { formLayout } from './input'
import { z } from 'zod'
import { fields, type Screen } from '../contracts'

const layer = z.strictObject({
  navigation:z.strictObject({previous:routeName.optional(),next:routeName.optional(),tab:routeName.optional()}).optional(),
  shortcuts:shortcuts.optional(),
  form:formLayout.optional(),
  saveMode:z.enum(['atomic','staged']).optional(),
  title:z.string().trim().min(1).max(100).optional(),
  pageSize:z.number().int().min(1).max(1000).optional(),
  direction:z.enum(['Row','Column']).optional(),
  columns:z.array(z.string()).min(1).optional(),
})
export function displayLayer(json: string | undefined, route: string) {
  try {
    const result = layer.safeParse(JSON.parse(json || '{}')?.[route])
    return result.success ? result.data : {}
  } catch { return {} }
}
export function personalViewKey(preferenceId:string,route:string) {
  return preferenceId + '.view.' + route
}
export function composeView(screen:Screen, layers:unknown[]):Screen {
  let result = screen
  const grids = screen.widgets.filter(w=>w.kind==='Grid')
  for (const raw of layers) {
    const patch=layer.parse(raw)
    if (patch.columns) {
      const names = new Set(patch.columns)
      if (!grids.length || names.size !== patch.columns.length || patch.columns.some(name =>
        grids.some(w => !fields[w.entity].some(f => f.name===name && f.header)) ||
        (result.columns && !result.columns.includes(name)))) throw Error('표시할 수 없는 필드입니다.')
    }
    result = {...result,...patch}
  }
  return result
}
