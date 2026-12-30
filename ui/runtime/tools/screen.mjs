import { readFileSync, writeFileSync, renameSync, rmSync } from 'node:fs'
import { performance } from 'node:perf_hooks'
import { randomUUID } from 'node:crypto'
import { find, localModel, infer } from './ai.mjs'
import { propose, screenSchema } from '../src/schema.ts'
import { createInterface } from 'node:readline'
const [command, ...parameters] = process.argv.slice(2)
const json = (x) => JSON.stringify(x, null, 2) + '\n'
const read = (path) => readFileSync(path, 'utf8')
function publish(files) {
  const rows = [...files].map(([file, text]) => ({
    file,
    text,
    temp: file + '.' + randomUUID() + '.tmp',
    before: read(file),
  }))
  const done = []
  try {
    for (const r of rows) writeFileSync(r.temp, r.text, { flag: 'wx' })
    for (const r of rows) {
      if (read(r.file) !== r.before) throw Error('동시 변경 ' + r.file)
      renameSync(r.temp, r.file)
      done.push(r)
    }
  } catch (error) {
    for (const r of done.reverse()) writeFileSync(r.file, r.before)
    throw error
  } finally {
    for (const r of rows) rmSync(r.temp, { force: true })
  }
}
export async function main(mode, args, session) {
  const start = performance.now()
  const sourceSnapshot = read(new URL('../src/data/screens.json', import.meta.url))
  const screens = JSON.parse(sourceSnapshot).map(s => screenSchema.parse(s))
  if (mode === 'ask') return find(screens, args.join(' ')).slice(0, 3)
  const ai = ['ai', 'ai-apply'].includes(mode)
  if (!ai && !['apply', 'plan'].includes(mode))
    throw Error('screen ask|ai|ai-apply "요청" 또는 plan|apply 파일')
  const validation = import('./verify.mjs')
  let edits
  if (ai) {
    if (!args.length || args.some(p=>typeof p !== 'string'||!p.trim())) throw Error('요구사항이 필요합니다.')
    edits = await infer(screens, args, session)
  } else {
    const input = JSON.parse(read(args[0] ?? 0).replace(/^\uFEFF/, ''))
    edits = [input].flat().map(({ route, from, ...patch }) => {
      const source = screens.find((s) => s.route === (from ?? route))
      if (!source) throw Error('기준 화면 없음')
      if (!from) return { screen: propose(source, patch) }
      const { view, ...display } = patch
      if (screens.some((s) => s.route === route)) throw Error('경로 충돌')
      return { screen: screenSchema.parse({ ...propose(source, display), origin: source.origin ?? source.route, route, view }) }
    })
  }
  const { validate, xml, config, root, mappingFiles } = await validation
  const mappings = mappingFiles.map(xml)
  const next = screens.slice(),
    seen = new Set(),
    files = new Map()
  const catalog = JSON.parse(read(root + '../catalog/a2ui-admin.catalog.json'))
  const time = performance.now()
  for (const { screen: s } of edits) {
    if (seen.has(s.route)) throw Error('요청 중복')
    seen.add(s.route)
    const i = next.findIndex((old) => old.route === s.route)
    if (i < 0) {
      const source = screens.find(
        (x) =>
          (!s.origin || x.route === s.origin) &&
          x.operation === s.operation &&
          x.flow === s.flow &&
          JSON.stringify(x.widgets) === JSON.stringify(s.widgets),
      )
      if (
        !source ||
        mappings.some(
          (m) => m.includes('"ttpl.admin.' + s.route + '"') || m.includes('>' + s.view + '</entry>'),
        )
      )
        throw Error('서버 등록 충돌')
      const scope = mappings.findIndex((m) => m.includes('"ttpl.admin.' + source.route + '"'))
      mappings[scope] = mappings[scope].replace(
        '</properties>',
        '    <entry key="ttpl.admin.' + s.route + '">' + s.view + '</entry>\n</properties>',
      )
      files.set(mappingFiles[scope], mappings[scope])
      catalog.pages[s.route] = structuredClone(catalog.pages[source.route])
      next.push(s)
    } else next[i] = s
    const page = catalog.pages[s.route]
    page.title = s.title
    for (const widget of page.widgets) if (widget.kind === 'Grid') widget.pageSize = s.pageSize
  }
  const compiled = validate(next, mappings.join(''))
  files.set(root + 'src/data/screens.json', json(next))
  files.set(
    root + 'src/data/templates.json',
    json(
      Object.fromEntries(
        Object.entries(catalog.pages).map(([id, { title, layout, widgets }]) => [
          id,
          { title, layout, widgets },
        ]),
      ),
    ),
  )
  files.set(root + 'src/data/surfaces.json', json(compiled))
  for (const f of [root + '../catalog/a2ui-admin.catalog.json', config + '../a2ui/a2ui-admin.catalog.json'])
    files.set(f, json(catalog))
  if (mode.endsWith('apply')) {
    if (read(root + 'src/data/screens.json') !== sourceSnapshot)
      throw Error('추론 중 화면이 변경되었습니다. 새로 실행하세요.')
    publish(files)
  }
  return {
    edits: edits.map(({ screen, ...r }) => ({
      ...r,
      route: screen.route,
      view: screen.view,
      title: screen.title,
      pageSize: screen.pageSize,
      direction: screen.direction, columns: screen.columns, search: screen.search, origin: screen.origin,
    })),
    screens: next.length,
    files: files.size,
    written: mode.endsWith('apply'),
    verifyMs: Math.round(performance.now() - time),
    elapsedMs: Math.round(performance.now() - start),
  }
}
async function cli() {
  if(command==='session'||command==='session-apply'){
    const start=performance.now()
    const model=await localModel()
    const input=createInterface({input:process.stdin,crlfDelay:Infinity})
    try {
      console.log(JSON.stringify({readyMs:Math.round(performance.now()-start)}))
      for await (const line of input) {
        if(!line.trim())continue
        try{
          const prompts=line.trim().startsWith('[')?JSON.parse(line):[line]
          const result=await main(command==='session'?'ai':'ai-apply',prompts,model)
          console.log(JSON.stringify(result))
        }catch(error){
          console.log(JSON.stringify({error:error.message,written:false}))
          process.exitCode=1
        }
      }
    }finally{input.close();await model.dispose()}
  }else console.log(json(await main(command,parameters)))
}

if (import.meta.main) await cli().catch((error) => {
  console.error(error)
  process.exitCode = 1
})
