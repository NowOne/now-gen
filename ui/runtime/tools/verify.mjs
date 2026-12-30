import { mappings, server } from './mappings.mjs'
import { readFileSync, writeFileSync, existsSync } from 'node:fs'
import { screenSchema } from '../src/schema.ts'
import { compile } from './compile.mjs'
import queries from '../src/data/operations.json' with { type: 'json' }
import fields from '../src/data/fields.json' with { type: 'json' }
import definitions from '../src/data/screens.json' with { type: 'json' }
import { fileURLToPath } from 'node:url'
export const root = fileURLToPath(new URL('../', import.meta.url))
export const config = root + server + 'config/'
export const mappingFiles = mappings.map((path) => root + path)
export function validate(screens, mappings) {
  const views = new Set(),
    messages = Object.create(null)
  for (const input of screens) {
    const s = screenSchema.parse(input)
    if (Object.hasOwn(messages, s.route) || views.has(s.view)) throw Error('중복 경로 또는 뷰 ' + s.route)
    if (mappings && !mappings.includes('"ttpl.admin.' + s.route + '">' + s.view + '</entry>'))
      throw Error('서버 뷰 누락 ' + s.route)
    views.add(s.view)
    for (const w of s.widgets) {
      if (!fields[w.entity]) throw Error(w.entity)
      for (const name of Object.values(w.operations)) if (!Object.hasOwn(queries, name)) throw Error(name)
    }
    const entity = s.widgets.find((w) => w.kind === 'Grid')?.entity
    for (const [keys, flag] of [[s.columns,'header'],[s.search,'filter']]) {
      if(!keys)continue
      if(new Set(keys).size!==keys.length)throw Error('중복 필드')
      for(const key of keys)if (!fields[entity]?.some((f) => f.name === key && f[flag]))
        throw Error('허용되지 않은 필드 ' + key)
    }
    if(s.origin){
      const source=screens.find(x=>x.route===s.origin)
      if(!source||source.origin||source.flow!==s.flow||source.operation!==s.operation||
        ['primary','dialogs','widgets'].some(k=>JSON.stringify(source[k])!==JSON.stringify(s[k])))
        throw Error('원본과 업무 연결 불일치 '+s.route)
    }
    messages[s.route] = compile(s)
  }
  return messages
}
export function xml(file = mappingFiles[0]) {
  return readFileSync(file, 'utf8')
}
if (import.meta.main) {
  const result = validate(definitions, mappingFiles.map(xml).join(''))
  const file = root + 'src/data/surfaces.json'
  const text = JSON.stringify(result, null, 2) + '\n'
  if (process.argv.includes('--write')) writeFileSync(file, text)
  else if (!existsSync(file) || readFileSync(file, 'utf8').replaceAll('\r\n', '\n') !== text)
    throw Error('pnpm catalog:generate 필요')
  console.log('A2UI Express', definitions.length, 'GraphQL', Object.keys(queries).length)
}
