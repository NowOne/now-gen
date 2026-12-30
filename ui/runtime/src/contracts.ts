import definitions from './data/screens.json'
import forms from './data/fields.json'
import queries from './data/operations.json'
import surfaces from './data/surfaces.json'
import { screenSchema, type Screen } from './schema'
export { propose } from './schema'
export type { Screen, Widget } from './schema'
export type Row = Record<string, unknown>
export interface Field {
  name: string
  label: string
  en: string
  type?: string
  header?: boolean
  sort?: boolean
  order?: string
  filter?: boolean
  op?: string
  view?: boolean
  required?: boolean
  readonly?: boolean
  numeric?: boolean
  default?: unknown
  max?: number
  choices?: { label: string; en: string; value: string }[]
}
export const fields = forms as Record<string, Field[]>
export const operations: Record<string, string> = queries
export const screens = definitions.map((s) => screenSchema.parse(s))
export type Node = { id: string; component: string; children?: string[]; text?: { path: string } }
type Surface = {
  version: string
  createSurface: { surfaceId: string; catalogId: string; components: Node[] }
}
export function buildMessages(s: Screen): Surface[] {
  const envelope = (surfaces as Record<string, Surface>)[s.route]
  if (!envelope || envelope.createSurface.surfaceId !== s.route) throw Error(s.route)
  return [envelope]
}
