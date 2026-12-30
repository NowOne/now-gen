import { resolve } from 'node:path'
import { pathToFileURL } from 'node:url'
import { createRequire } from 'node:module'
import { performance } from 'node:perf_hooks'
import { z } from 'zod'
import { propose, route } from '../src/schema.ts'
import fields from '../src/data/fields.json' with { type: 'json' }
const normalize = (s) => s.toLowerCase().replace(/[\s_-]/g, '')
export function find(screens, text) {
  const tokens = new Set(text.toLowerCase().match(/[a-z0-9]+(?:-[a-z0-9]+)*/g))
  const direct = screens.filter((s) => tokens.has(s.route))
  if (direct.length) return direct
  const query = normalize(text.replaceAll('별', ''))
  return screens
    .filter((s) => query.includes(normalize(s.title)) || query.includes(normalize(s.route)))
    .sort((a, b) => b.title.length - a.title.length)
}
export function prepare(screens, prompt) {
  const candidates = find(screens, prompt)
  if (!candidates.length) throw Error('기준 화면 이름 또는 경로가 필요합니다.')
  const create = /신규|새로운|새\s*(화면|목록)|추가해|create\b/i.test(prompt)
  const routes = prompt.match(/[a-z][a-z0-9]*(?:-[a-z0-9]+)+/g) ?? []
  const target = routes.filter((r) => !screens.some((s) => s.route === r))
  if (create && target.length !== 1) throw Error('신규 화면 경로 한 개를 지정하세요.')
  if (!create && target.length) throw Error('등록되지 않은 화면 ' + target)
  const title = prompt.match(/[“"「‘']([^”"」’']+)[”"」’']/)?.[1]
  if (create && !title) throw Error('신규 제목을 따옴표로 지정하세요.')
  const direction = /세로\s*배치|위아래/.test(prompt)
    ? 'Column'
    : /가로\s*배치|좌우/.test(prompt)
      ? 'Row'
      : undefined
  // 기준이 분명한 요청은 비싼 모델 준비 전에 표시·검색 필드를 검사한다.
  const display = candidates.length === 1 ? parseFields(prompt, candidates[0]) : undefined
  return {
    display,
    direction,
    prompt,
    candidates: candidates.slice(0, 3),
    target: create ? route.parse(target[0]) : undefined,
    title,
  }
}
function parseFields(prompt, source) {
  const grid = source.widgets.find((w) => w.kind === 'Grid')
  if (!grid) throw Error('허용되지 않은 목록')
  const patch = {}
  for (const [prop, kind, pattern] of [
    ['columns', 'header', /표시\s*열(?:은|을|로)?\s*[:=]?\s*([^.;。\n]+)/],
    ['search', 'filter', /검색\s*조건(?:은|을|으로)?\s*[:=]?\s*([^.;。\n]+)/],
  ]) {
    const labels = prompt.match(pattern)?.[1]
    if (!labels) continue
    const names = labels.split(/[,，]/).map((label) => {
      const choices = fields[grid.entity].filter(
        (f) => f[kind] && [f.name, f.label, f.en].some((k) => k && normalize(k) === normalize(label.trim())),
      )
      if (choices.length !== 1) throw Error('사용할 수 없거나 모호한 필드 ' + label)
      return choices[0].name
    })
    if (new Set(names).size !== names.length) throw Error('중복 필드')
    patch[prop] = names
  }
  return patch
}
export function interpret(request, response) {
  const { candidates, target, title, prompt } = request
  const answer = z
    .strictObject({
      source: route,
      pageSize: z.number().int().min(1).max(1000),
      direction: z.enum(['Row', 'Column']).optional(),
    })
    .parse(response)
  const source = candidates.find((s) => s.route === answer.source)
  if (!source || !source.widgets.some((w) => w.kind === 'Grid')) throw Error('허용되지 않은 목록')
  const sizes = Array.from(prompt.matchAll(/(\d+)\s*(?:건|명|행|줄)씩/g), (m) => Number(m[1]))
  if (
    sizes.length
      ? sizes.some((size) => size !== answer.pageSize)
      : !new RegExp('(^|[^0-9])' + answer.pageSize + '(?![0-9])').test(prompt)
  )
    throw Error('요청과 행 수 불일치')
  if (request.direction !== answer.direction) throw Error('요청한 배치와 모델 결과 불일치')
  const next = propose(source, {
    pageSize: answer.pageSize,
    ...(title ? { title } : {}),
    ...(answer.direction ? { direction: answer.direction } : {}),
    ...(request.display ?? parseFields(prompt, source)),
  })
  if (!target) return next
  if (source.widgets.filter((w) => w.kind === 'Grid').length !== 1)
    throw Error('대상 목록을 하나로 지정하세요.')
  const view =
    'admin/admin' +
    target
      .split('-')
      .map((x) => x[0].toUpperCase() + x.slice(1))
      .join('')
  return { ...next, origin: source.origin ?? source.route, route: target, view }
}
// 후보가 한 개일 때는 문법으로 고정되는 경로를 모델이 다시 출력할 필요가 없다.
export function modelTask(request) {
  const { candidates, direction, prompt } = request
  const single = candidates.length === 1
  // 필드 사전으로 확정한 문장만 생략한다. 배치와 행 수는 모델이 원문에서 읽는다.
  const input =
    single && request.display
      ? prompt.replace(/(?:^|(?<=[.;。\n]))\s*(?:표시\s*열|검색\s*조건)[^.;。\n]*[.;。]?/g, '').trim()
      : prompt
  const properties = {}
  if (!single) properties.source = { enum: candidates.map((s) => s.route) }
  properties.pageSize = { type: 'integer' }
  if (direction) properties.direction = { enum: ['Row', 'Column'] }
  return {
    schema: { type: 'object', properties },
    prompt:
      (single
        ? ''
        : 'Choose source from ' + candidates.map((s) => s.route + ' (' + s.title + ')').join(', ') + '. ') +
      'Extract rows per page as pageSize.' +
      (direction
        ? ' For direction use Column for 세로 배치 (vertical), Row for 가로 배치 (horizontal).'
        : '') +
      ' Return only JSON.\n' +
      input,
    decode: (answer) => (single ? { ...answer, source: candidates[0].route } : answer),
  }
}
export async function localModel() {
  const library = process.env.NOWJS_LLAMA_HOME ?? resolve('../../build/nowjs-inference')
  const { getLlama, LlamaChatSession } = await import(
    pathToFileURL(createRequire(resolve(library, 'package.json')).resolve('node-llama-cpp')).href
  )
  // Apple Silicon용 배포 바이너리는 Metal을 사용한다.
  const appleSilicon = process.platform === 'darwin' && process.arch === 'arm64'
  const llama = await getLlama({ gpu: appleSilicon ? 'auto' : false, build: 'never' })
  const modelPath = process.env.NOWJS_GGUF
  if (!modelPath) throw Error('NOWJS_GGUF에 로컬 모델 경로를 지정하세요.')
  const model = await llama.loadModel({ modelPath })
  const context = await model.createContext({ contextSize: 1536, threads: 4 })
  const sequence = context.getSequence()
  return {
    tokenMeter: sequence.tokenMeter,
    dispose: () => llama.dispose(),
    async run(request) {
      const { schema, prompt, decode } = modelTask(request)
      const grammar = await llama.createGrammarForJsonSchema(schema)
      const session = new LlamaChatSession({ contextSequence: sequence, autoDisposeSequence: false })
      try {
        const raw = await session.prompt(prompt, { grammar, temperature: 0, maxTokens: 80 })
        return decode(JSON.parse(raw))
      } finally {
        session.dispose()
        await sequence.clearHistory()
      }
    },
  }
}
export async function infer(screens, prompts, model) {
  const requests = prompts.map((prompt) => prepare(screens, prompt))
  const owned = !model
  model ??= await localModel()
  try {
    const edits = []
    for (const request of requests) {
      const { prompt } = request
      const start = performance.now()
      const before = model.tokenMeter?.getState()
      const response = await model.run(request)
      const screen = interpret(request, response)
      const tokens = model.tokenMeter?.diff(before)
      edits.push({ prompt, response, screen, tokens, modelMs: Math.round(performance.now() - start) })
    }
    return edits
  } finally {
    if (owned) await model.dispose()
  }
}
