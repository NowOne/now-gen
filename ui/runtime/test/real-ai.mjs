import { mappings, server } from '../tools/mappings.mjs'
import { writeFileSync, cpSync, mkdtempSync, mkdirSync, readFileSync } from 'node:fs'
import { resolve } from 'node:path'
import { pathToFileURL } from 'node:url'
import { spawn } from 'node:child_process'
import { performance } from 'node:perf_hooks'
import assert from 'node:assert/strict'
import { localModel } from '../tools/ai.mjs'

const simple = [
  '공통 코드(share-code)를 기반으로 신규 화면 "코드 검토"를 share-code-review 경로에 만들고 한 페이지에 20건씩 조회해 줘.',
  '사용자(hr-user) 목록을 한 페이지에 50명씩 표시해 줘.',
]
export const complex = [
  '부서 사용자(hr-dept-user) 기반 신규 화면 "부서별 검토"를 dept-review 경로에 만들고 부서 트리 아래 소속 목록을 세로 배치로 20건씩 표시해. 표시 열은 이름, 직무 아이디, 상태. 검색 조건은 이름, 상태.',
  '사용자(hr-user) 목록을 한 페이지에 30명씩 변경해 줘. 표시 열은 이름, 이메일, 상태. 검색 조건은 이메일, 상태.',
]

const ui = resolve(import.meta.dirname, '..')
export function isolatedCopy(source = ui) {
  mkdirSync(resolve(ui, 'build'), { recursive: true })
  const temp = mkdtempSync(resolve(ui, 'build/inference-'))
  const test = temp + '/ui/runtime'
  for (const file of [
    'src',
    'tools',
    '../catalog',
    'test',
    'package.json',
    'index.html',
    'vite.config.ts',
    'tsconfig.json',
  ])
    cpSync(resolve(source, file), test + '/' + file, { recursive: true })
  for (const file of [...mappings, server + 'a2ui/a2ui-admin.catalog.json'])
    cpSync(resolve(source, file), resolve(test, file))
  mkdirSync(test + '/build')
  console.log(test)
  return test
}

export async function run(test, env, ...args) {
  const start = performance.now()
  const child = spawn(process.execPath, args, { cwd: test, env, stdio: 'inherit' })
  const status = await new Promise((resolve, reject) => {
    child.once('error', reject)
    child.once('exit', resolve)
  })
  assert.equal(status, 0, args[0])
  console.log(args[0], Math.round(performance.now() - start), 'ms')
}

export async function waitForAll(...jobs) {
  const results = await Promise.allSettled(jobs)
  return results.map((result) => {
    if (result.status === 'rejected') throw result.reason
    return result.value
  })
}

async function generate(prompts, model) {
  const test = isolatedCopy()
  const env = {
    ...process.env,
    AI_PROOF: prompts === complex ? 'complex' : '1',
    NOWJS_LLAMA_HOME: process.env.NOWJS_LLAMA_HOME ?? resolve('../../build/nowjs-inference'),
  }
  if (model) {
    const { main } = await import(pathToFileURL(resolve(test, 'tools/screen.mjs')).href)
    const result = await main('ai-apply', prompts, model)
    console.log(JSON.stringify(result))
  } else {
    await run(test, env, 'tools/screen.mjs', 'ai-apply', ...prompts)
  }
  const screens = JSON.parse(readFileSync(test + '/src/data/screens.json', 'utf8'))
  assert.equal(screens.length, 58)
  assert.equal(screens.filter((s) => s.route === 'dept-review').length, Number(prompts === complex))
  assert.equal(screens.filter((s) => s.route === 'share-code-review').length, Number(prompts === simple))
  return { test, env }
}

function verify({ test, env }) {
  return waitForAll(run(test, env, 'tools/verify.mjs'), run(test, env, 'test/browser.mjs', 'preview'))
}

async function generateAndVerify(prompts, model) {
  const generated = await generate(prompts, model)
  await verify(generated)
  return generated.test
}

async function runBoth() {
  // 같은 모델에서 순서대로 추론하고 두 사본의 검증은 별도 프로세스에서 진행한다.
  const model = await localModel()
  try {
    const first = await generate(simple, model)
    const [, second] = await waitForAll(verify(first), generateAndVerify(complex, model))
    return second
  } finally {
    await model.dispose()
  }
}

if (import.meta.main) {
  const start = performance.now()
  const both = process.argv.includes('--both')
  const useComplex = both || process.argv.includes('--complex')
  const generated = both ? await runBoth() : await generateAndVerify(useComplex ? complex : simple)
  if (useComplex && process.env.A2UI_BUILD_RECORD)
    writeFileSync(process.env.A2UI_BUILD_RECORD, resolve(generated, 'dist'), 'utf8')
  console.log('PASS overall', Math.round(performance.now() - start), 'ms')
}
