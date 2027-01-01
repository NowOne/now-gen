import assert from 'node:assert/strict'
import { fork } from 'node:child_process'
import { readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { pathToFileURL } from 'node:url'
import { complex, isolatedCopy, run, waitForAll } from './real-ai.mjs'
import { applyDirect } from './direct-screen.mjs'
import { localModel } from '../tools/ai.mjs'
import checkServer from './js/model-server.cjs'

const ui = resolve(import.meta.dirname, '..')
import { mappings, server } from '../tools/mappings.mjs'
const elapsed = (start) => Math.round(performance.now() - start)

// 실패한 쌍을 분모에서 빼지 않는다. 전체 쌍의 검증이 끝난 뒤에만 배율을 낸다.
export function pairedStats(pairs) {
  assert.ok(pairs.length)
  let left = 0,
    right = 0
  const ratios = pairs
    .map(({ direct, ai }) => {
      assert.ok([direct, ai].every((n) => Number.isFinite(n) && n > 0))
      left += direct
      right += ai
      return direct / ai
    })
    .sort((a, b) => a - b)
  const n = ratios.length
  return {
    pairs: n,
    ratio: left / right,
    median: (ratios[Math.floor((n - 1) / 2)] + ratios[Math.floor(n / 2)]) / 2,
    min: ratios[0],
    max: ratios.at(-1),
  }
}

function artifacts(dir) {
  const read = (path) => readFileSync(resolve(dir, path), 'utf8')
  const pages = JSON.parse(read('../catalog/a2ui-admin.catalog.json'))
  assert.deepEqual(JSON.parse(read(server + 'a2ui/a2ui-admin.catalog.json')), pages)
  return {
    screens: JSON.parse(read('src/data/screens.json')),
    templates: JSON.parse(read('src/data/templates.json')),
    surfaces: JSON.parse(read('src/data/surfaces.json')),
    pages,
    mappings: mappings.map(read),
  }
}

export function assertEquivalent(direct, ai) {
  for (const key of new Set([...Object.keys(direct), ...Object.keys(ai)]))
    assert.deepEqual(direct[key], ai[key], '경로별 결과 불일치 ' + key)
}

// Vite가 번들을 닫은 직후 H2 확인을 시작한다. 미리보기와 H2가 모두 성공해야 한다.
async function browser(test, env, page, origin, times) {
  const start = performance.now()
  const child = fork('test/browser.mjs', ['preview'], { cwd: test, env })
  let h2
  child.once('message', (message) => {
    if (message !== 'built') return
    times.build = elapsed(start)
    const at = performance.now()
    h2 = checkServer(page, origin, resolve(test, 'dist')).then(
      () => {
        times.h2 = elapsed(at)
      },
      (error) => error,
    )
  })
  const code = await new Promise((ok, fail) => {
    child.once('error', fail)
    child.once('exit', ok)
  })
  times.preview = elapsed(start)
  const error = await h2
  if (error) throw error
  assert.equal(code, 0, 'Chrome 미리보기 실패')
  assert.ok(h2, 'Vite 빌드 완료 신호 없음')
}

export async function compare(page, origin, rounds) {
  assert.ok(Number.isInteger(rounds) && rounds >= 1 && rounds <= 5)
  const env = { ...process.env, AI_PROOF: 'complex' }
  delete env.A2UI_TEST_PASSWORD
  const baseline = isolatedCopy()
  const pairs = []
  let model
  async function measure(method, round) {
    const start = performance.now()
    const test = isolatedCopy(baseline)
    const times = { round, method, copy: elapsed(start) }
    if (method === 'direct') await applyDirect(test)
    else {
      const load = performance.now()
      model ??= await localModel()
      times.load = elapsed(load)
      const { main } = await import(pathToFileURL(resolve(test, 'tools/screen.mjs')).href)
      const { edits, written } = await main('ai-apply', complex, model)
      assert.ok(written && edits.length === complex.length)
      times.inference = edits.reduce((n, e) => n + e.modelMs, 0)
      times.tokens = edits.map((e) => e.tokens)
    }
    times.development = elapsed(start)
    const snapshot = artifacts(test)
    assert.equal(snapshot.screens.length, 59)
    const verify = performance.now()
    await waitForAll(
      run(test, env, 'tools/verify.mjs').then(() => {
        times.catalog = elapsed(verify)
      }),
      run(test, env, resolve(ui, 'node_modules/typescript/bin/tsc'), '--noEmit').then(() => {
        times.types = elapsed(verify)
      }),
      browser(test, env, page, origin, times),
    )
    times.total = elapsed(start)
    console.log('SCREEN SAMPLE', JSON.stringify(times))
    return { snapshot, ms: times.total }
  }
  try {
    for (let round = 1; round <= rounds; round++) {
      const samples = {}
      for (const method of round % 2 ? ['direct', 'ai'] : ['ai', 'direct'])
        samples[method] = await measure(method, round)
      assertEquivalent(samples.direct.snapshot, samples.ai.snapshot)
      pairs.push({ direct: samples.direct.ms, ai: samples.ai.ms })
    }
  } finally {
    await model?.dispose()
  }
  console.log('SCREEN PAIRS', JSON.stringify(pairedStats(pairs)))
}
